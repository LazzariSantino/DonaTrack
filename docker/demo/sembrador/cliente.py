import http.cookiejar
import json
import logging
import re
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

log = logging.getLogger("sembrador")

_CSRF = re.compile(r'<input[^>]*name="_csrf"[^>]*value="([^"]*)"|<input[^>]*value="([^"]*)"[^>]*name="_csrf"')
_AVISO_DE_ERROR = re.compile(r'class="flash flash-error"[^>]*>.*?<span>([^<]*)</span>\s*</p>', re.S)


class ErrorDelSistema(Exception):
    def __init__(self, metodo, ruta, estado, cuerpo):
        super().__init__(f"{metodo} {ruta} respondió {estado}: {cuerpo[:500]}")
        self.metodo = metodo
        self.ruta = ruta
        self.estado = estado
        self.cuerpo = cuerpo


def csrf_de(html):
    encontrado = _CSRF.search(html)
    if not encontrado:
        raise ValueError("La página no tiene un formulario con _csrf")
    return encontrado.group(1) if encontrado.group(1) is not None else encontrado.group(2)


def aviso_de_error(html):
    encontrado = _AVISO_DE_ERROR.search(html)
    return encontrado.group(1).strip() if encontrado else None


def multipart(campos, archivos):
    limite = "----sembrador" + uuid.uuid4().hex
    partes = []
    for nombre, valor in campos.items():
        partes.append(f'--{limite}\r\nContent-Disposition: form-data; name="{nombre}"\r\n\r\n{valor}\r\n'
                      .encode("utf-8"))
    for nombre, archivo, contenido in archivos:
        partes.append(f'--{limite}\r\nContent-Disposition: form-data; name="{nombre}"; filename="{archivo}"\r\n'
                      f'Content-Type: image/jpeg\r\n\r\n'.encode("utf-8") + contenido + b"\r\n")
    partes.append(f"--{limite}--\r\n".encode("utf-8"))
    return b"".join(partes), "multipart/form-data; boundary=" + limite


def esperar(condicion, descripcion, maximo=90, cada=2):
    limite = time.monotonic() + maximo
    while True:
        valor = condicion()
        if valor:
            return valor
        if time.monotonic() > limite:
            raise TimeoutError(f"Pasaron {maximo} s esperando {descripcion}")
        time.sleep(cada)


def _abrir(abridor, pedido, timeout=60):
    for intento in range(8):
        try:
            with abridor.open(pedido, timeout=timeout) as respuesta:
                return respuesta.status, dict(respuesta.headers), respuesta.read()
        except urllib.error.HTTPError as error:
            cuerpo = error.read()
            if error.code == 429:
                espera = int(error.headers.get("Retry-After") or 15) + 1
                log.info("El front pide esperar %s s (límite de pedidos)", espera)
                time.sleep(espera)
                continue
            if error.code in (502, 503, 504) and intento < 7:
                time.sleep(3)
                continue
            if 300 <= error.code < 400:
                return error.code, dict(error.headers), cuerpo
            raise ErrorDelSistema(pedido.get_method(), pedido.full_url, error.code,
                                  cuerpo.decode("utf-8", "replace")) from None
    raise ErrorDelSistema(pedido.get_method(), pedido.full_url, 429, "el límite de pedidos no se liberó")


class Gateway:
    def __init__(self, url, secreto, admin_usuario=None, admin_clave=None):
        self.url = url.rstrip("/")
        self.secreto = secreto
        self.admin_usuario = admin_usuario
        self.admin_clave = admin_clave
        self.abridor = urllib.request.build_opener()
        self._tokens = {}

    def _json(self, metodo, ruta, cuerpo=None, token=None):
        datos = json.dumps(cuerpo).encode() if cuerpo is not None else None
        pedido = urllib.request.Request(self.url + ruta, data=datos, method=metodo)
        pedido.add_header("Accept", "application/json")
        if datos is not None:
            pedido.add_header("Content-Type", "application/json")
        if token:
            pedido.add_header("Authorization", "Bearer " + token)
        _, _, contenido = _abrir(self.abridor, pedido)
        return json.loads(contenido) if contenido else None

    def _token(self, quien):
        token, vence = self._tokens.get(quien, (None, 0))
        if token and time.time() < vence:
            return token
        if quien == "servicio":
            emitido = self._json("POST", "/auth-service/auth/token-de-servicio",
                                 {"servicio": "front-server", "secreto": self.secreto})
            token, vida = emitido["accessToken"], emitido.get("expiraEnSegundos", 300)
        else:
            usuario, clave = quien
            emitido = self._json("POST", "/auth-service/auth/login",
                                 {"nombreDeUsuario": usuario, "contrasenia": clave})
            token, vida = emitido["accessToken"], 240
        self._tokens[quien] = (token, time.time() + max(30, vida - 60))
        return token

    def servicio(self, metodo, ruta, cuerpo=None):
        return self._json(metodo, ruta, cuerpo, self._token("servicio"))

    def admin(self, metodo, ruta, cuerpo=None):
        return self._json(metodo, ruta, cuerpo, self._token((self.admin_usuario, self.admin_clave)))

    def como(self, usuario, clave, metodo, ruta, cuerpo=None):
        return self._json(metodo, ruta, cuerpo, self._token((usuario, clave)))


class _SinRedirecciones(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class Front:
    def __init__(self, url):
        self.url = url.rstrip("/")
        self.galletas = http.cookiejar.CookieJar()
        self.abridor = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.galletas),
                                                   _SinRedirecciones())

    def _pedir(self, metodo, ruta, datos=None, tipo=None, csrf=None):
        pedido = urllib.request.Request(self.url + ruta, data=datos, method=metodo)
        if tipo:
            pedido.add_header("Content-Type", tipo)
        if csrf:
            pedido.add_header("X-XSRF-TOKEN", csrf)
        return _abrir(self.abridor, pedido, timeout=120)

    def pagina(self, ruta):
        estado, _, contenido = self._pedir("GET", ruta)
        if estado != 200:
            raise ErrorDelSistema("GET", ruta, estado, "se esperaba la página")
        return contenido.decode("utf-8", "replace")

    def entrar(self, usuario, clave):
        token = csrf_de(self.pagina("/login"))
        cuerpo = urllib.parse.urlencode({"_csrf": token, "username": usuario, "password": clave}).encode()
        estado, cabeceras, _ = self._pedir("POST", "/login", cuerpo, "application/x-www-form-urlencoded")
        destino = cabeceras.get("Location", "")
        if estado != 302 or "/login" in destino:
            raise ErrorDelSistema("POST", "/login", estado, f"no pudo entrar {usuario} (fue a {destino})")

    def enviar(self, pantalla, accion, campos, archivos=None):
        token = csrf_de(self.pagina(pantalla))
        todos = {"_csrf": token, **campos}
        if archivos:
            cuerpo, tipo = multipart(todos, archivos)
        else:
            cuerpo, tipo = urllib.parse.urlencode(todos).encode(), "application/x-www-form-urlencoded"
        estado, cabeceras, contenido = self._pedir("POST", accion, cuerpo, tipo, token)
        if estado != 302:
            raise ErrorDelSistema("POST", accion, estado, contenido.decode("utf-8", "replace"))
        destino = cabeceras.get("Location", "")
        ruta = urllib.parse.urlsplit(destino)
        siguiente = ruta.path + ("?" + ruta.query if ruta.query else "")
        if siguiente and not siguiente.startswith("/login"):
            aviso = aviso_de_error(self.pagina(siguiente))
            if aviso:
                raise ErrorDelSistema("POST", accion, 302, aviso)
        return destino
