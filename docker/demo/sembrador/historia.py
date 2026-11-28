import logging
import unicodedata
from datetime import date, datetime, time, timedelta

import datos
from cliente import ErrorDelSistema, Front, esperar

log = logging.getLogger("sembrador")

MESES_DE_HISTORIA = 6
MOTIVOS_DE_FALLA = ["No había nadie para recibir la donación", "La dirección estaba cerrada por obras"]


def inicio_de_mes(hoy, meses_atras):
    anio, mes = hoy.year, hoy.month - meses_atras
    while mes <= 0:
        anio, mes = anio - 1, mes + 12
    return date(anio, mes, 1)


def bien_de(subcategoria, rng, cantidad, ahora):
    bien = {"descripcion": rng.choice(datos.BIENES[subcategoria]), "subcategoriaId": None,
            "cantidad": float(cantidad), "unidad": datos.UNIDAD.get(subcategoria, "UNIDADES")}
    if subcategoria in ("Fideos secos", "Conservas", "Leche en polvo", "Arroz", "Pañales", "Jabón"):
        bien["fechaVencimiento"] = (ahora + timedelta(days=rng.randint(120, 300))).date().isoformat()
    else:
        bien["estadoFisico"] = rng.choice(["NUEVO", "USADO"])
    return bien


def cantidad_para(subcategoria, rng):
    if subcategoria in ("Heladeras", "Estufas", "Ventiladores", "Camas", "Mesas"):
        return rng.randint(1, 4)
    if subcategoria in ("Fideos secos", "Arroz", "Leche en polvo"):
        return rng.choice([5, 10, 20, 25, 40])
    return rng.choice([3, 5, 8, 10, 12, 15, 20, 30])


def cargar(gw, ids, donante_id, subcategorias, fecha, rng, ahora, descripcion=None):
    bienes = []
    for subcategoria in subcategorias:
        bien = bien_de(subcategoria, rng, cantidad_para(subcategoria, rng), ahora)
        bien["subcategoriaId"] = ids.subcategorias[subcategoria]
        bienes.append(bien)
    creadas = gw.servicio("POST", "/donaciones-service/donaciones", {
        "donanteId": donante_id, "descripcion": descripcion or bienes[0]["descripcion"], "bienes": bienes,
        "fechaDeCarga": fecha.isoformat(timespec="seconds")})
    return [{"id": d["donacionId"], "subcategoria": d["subcategoria"], "cantidad": sum(b["cantidad"] for b in d["bienes"]),
             "carga": fecha} for d in creadas]


def _veces_en_el_mes(perfil, rng, mes_unico, meses_atras):
    if perfil == "constante":
        return rng.choice([1, 1, 2])
    if perfil == "esporadico":
        return 1 if rng.random() < 0.3 else 0
    return 1 if meses_atras == mes_unico else 0


def cargas_del_mes(gw, ids, rng, meses_atras, ahora):
    primero = inicio_de_mes(ahora.date(), meses_atras)
    ultimo_dia = (inicio_de_mes(ahora.date(), meses_atras - 1) - timedelta(days=1)).day
    subcategorias = list(ids.subcategorias)
    donaciones = []
    for donante in ids.donantes:
        mes_unico = donante.setdefault("mes_unico", rng.randint(1, MESES_DE_HISTORIA))
        for _ in range(_veces_en_el_mes(donante["perfil"], rng, mes_unico, meses_atras)):
            fecha = datetime.combine(primero.replace(day=rng.randint(1, ultimo_dia)),
                                     time(rng.randint(9, 18), rng.choice([0, 15, 30, 45])))
            elegidas = rng.sample(subcategorias, 2 if rng.random() < 0.2 else 1)
            donaciones += cargar(gw, ids, donante["id"], elegidas, fecha, rng, ahora)
    log.info("Mes -%d: %d donaciones cargadas", meses_atras, len(donaciones))
    return donaciones


def crear_necesidad(gw, entidad_id, subcategoria, cantidad, ids, tipo="EXTRAORDINARIA", motivo=None,
                    descripcion=None, frecuencia=None):
    cuerpo = {"descripcion": descripcion or f"{subcategoria} para la comunidad", "motivo": motivo,
              "subcategoriaId": ids.subcategorias[subcategoria], "cantidadRequerida": float(cantidad),
              "unidad": datos.UNIDAD.get(subcategoria, "UNIDADES"), "tipoNecesidad": tipo,
              "entidadBeneficiariaId": entidad_id}
    if frecuencia:
        cuerpo["frecuenciaNombre"], cuerpo["frecuenciaDias"] = frecuencia
    return gw.servicio("POST", "/donaciones-service/necesidades", cuerpo)["id"]


def asignar(gw, donacion_id, necesidad_id):
    ranking = gw.servicio("POST", f"/donaciones-service/necesidades/ranking/{donacion_id}")
    propuestas = [c["idNecesidad"] for c in (ranking or {}).get("coincidencias") or []]
    elegida = necesidad_id if necesidad_id in propuestas or not propuestas else propuestas[0]
    gw.servicio("POST", "/donaciones-service/necesidades/asignar-donacion",
                {"idNecesidad": elegida, "idDonacion": donacion_id})


def asignar_todas(gw, ids, donaciones, rng, entidades):
    por_subcategoria = {}
    for d in donaciones:
        por_subcategoria.setdefault(d["subcategoria"], []).append(d)
    for subcategoria, grupo in por_subcategoria.items():
        rng.shuffle(grupo)
        partes = max(1, min(3, len(grupo) // 2))
        for i in range(partes):
            tramo = grupo[i::partes]
            entidad = rng.choice(entidades)
            motivo = rng.choice(["Aumentó la cantidad de chicos que vienen", "Se acerca el invierno",
                                 "Se rompió lo que teníamos", "Abrimos un turno nuevo"])
            necesidad = crear_necesidad(gw, ids.entidades[entidad], subcategoria,
                                        sum(d["cantidad"] for d in tramo), ids, motivo=motivo)
            for d in tramo:
                asignar(gw, d["id"], necesidad)


def estado(gw, donacion_id):
    return gw.servicio("GET", f"/donaciones-service/donaciones/{donacion_id}")["estadoDonacion"]


def planificar(gw, donaciones, exigir=True):
    pendientes = [d["id"] for d in donaciones]
    for _ in range(3):
        gw.servicio("POST", "/logistica-service/rutas/planificar-ahora")
        try:
            esperar(lambda: all(estado(gw, i) != "ASIGNACION_REALIZADA" for i in pendientes),
                    f"que se planifiquen {len(pendientes)} donaciones", maximo=45, cada=3)
            return []
        except TimeoutError:
            pendientes = [i for i in pendientes if estado(gw, i) == "ASIGNACION_REALIZADA"]
            log.info("Quedan %d donaciones sin ruta", len(pendientes))
    if exigir:
        raise RuntimeError(f"No se pudieron planificar {len(pendientes)} donaciones")
    return pendientes


def rutas_planificadas(gw):
    return [r for r in gw.servicio("GET", "/logistica-service/rutas") if r["estado"] == "PLANIFICADA"]


def iniciar_rutas(gw, rutas):
    for ruta in rutas:
        gw.servicio("POST", f"/logistica-service/rutas/{ruta['id']}/iniciar")


def nombre_de_foto(subcategoria):
    sin_tildes = unicodedata.normalize("NFKD", subcategoria or "").encode("ascii", "ignore").decode()
    return "-".join(sin_tildes.lower().split()) + ".jpg"


class Fotos:
    def __init__(self, front_url, ids, carpeta):
        self.front_url = front_url
        self.usuarios = {ids.entidades[e["razonSocial"]]: e["usuario"] for e in datos.ENTIDADES}
        self.usuarios.update({ids.entidades[a["razonSocial"]]: a["usuario"]
                              for a in datos.ACTORES.values() if a["rol"] == "ENTIDAD"})
        self.archivos = {archivo.name: archivo for archivo in sorted(carpeta.glob("*.jpg"))}
        self.urls = {}
        self.sesiones = {}

    def confirmar_por_el_front(self, gw, entrega, entidad_id, archivo):
        usuario = self.usuarios[entidad_id]
        if usuario not in self.sesiones:
            front = Front(self.front_url)
            front.entrar(usuario, datos.CLAVE_DEMO)
            self.sesiones[usuario] = front
        self.sesiones[usuario].enviar("/entidad/seguimiento", f"/entidad/entregas/{entrega}/confirmar", {},
                                      [("fotos", archivo.name, archivo.read_bytes())])
        fotos = gw.servicio("GET", f"/logistica-service/entregas/{entrega}")["fotos"]
        self.urls[archivo.name] = fotos[0]["url"]

    # La foto muestra lo que llevó la entrega: la de la subcategoría de su primera donación. La primera
    # vez que aparece cada una la sube la entidad por el front; las siguientes reusan esa foto.
    def confirmar(self, gw, entrega, entidad_id, donacion_ids, rng):
        subcategoria = gw.servicio("GET", f"/donaciones-service/donaciones/{donacion_ids[0]}")["subcategoria"]
        nombre = nombre_de_foto(subcategoria)
        if nombre not in self.archivos:
            nombre = rng.choice(sorted(self.archivos))
        if nombre in self.urls:
            gw.servicio("POST", f"/logistica-service/entregas/{entrega}/confirmar", {"fotos": [self.urls[nombre]]})
        else:
            self.confirmar_por_el_front(gw, entrega, entidad_id, self.archivos[nombre])


def recorrer_rutas(gw, rutas, fotos, rng, fallar=0):
    ciclos = []
    fallidas = 0
    for ruta in rutas:
        entregas = []
        for orden, destino in enumerate(ruta["destinosPendientes"]):
            entrega = destino["entrega"]
            if fallidas < fallar and rng.random() < 0.3:
                gw.servicio("POST", f"/logistica-service/entregas/{entrega['id']}/no-recibida",
                            {"motivo": rng.choice(MOTIVOS_DE_FALLA)})
                fallidas += 1
            else:
                fotos.confirmar(gw, entrega["id"], entrega["entidadBeneficiariaId"], entrega["donacionIds"], rng)
            entregas.append({"id": entrega["id"], "orden": orden, "donaciones": entrega["donacionIds"]})
        ciclos.append({"ruta": ruta["id"], "entregas": entregas})
    return ciclos


def sembrar_mes(gw, front_url, ids, rng, meses_atras, ahora, fotos):
    donaciones = cargas_del_mes(gw, ids, rng, meses_atras, ahora)
    asignar_todas(gw, ids, donaciones, rng, [e["razonSocial"] for e in datos.ENTIDADES])
    cargas = {d["id"]: d["carga"] for d in donaciones}
    pendientes = donaciones
    ciclos = []
    for ronda in range(6):
        restantes = set(planificar(gw, pendientes, exigir=False))
        enviadas = [d for d in pendientes if d["id"] not in restantes]
        rutas = rutas_planificadas(gw)
        iniciar_rutas(gw, rutas)
        esperar(lambda: all(estado(gw, d["id"]) == "EN_TRASLADO" for d in enviadas),
                "que las donaciones del mes salgan en traslado", maximo=120, cada=3)
        rutas = [gw.servicio("GET", f"/logistica-service/rutas/{r['id']}") for r in rutas]
        nuevos = recorrer_rutas(gw, rutas, fotos, rng, fallar=2 if meses_atras == 1 and ronda == 0 else 0)
        for ciclo in nuevos:
            ciclo["cargas"] = {i: cargas[i] for e in ciclo["entregas"] for i in e["donaciones"] if i in cargas}
        ciclos += nuevos
        esperar(lambda: all(estado(gw, d["id"]) != "EN_TRASLADO" for d in enviadas),
                "que las entidades registren las recepciones del mes", maximo=180, cada=3)
        pendientes = [d for d in pendientes if d["id"] in restantes]
        if not pendientes:
            break
    log.info("Mes -%d: %d rutas recorridas", meses_atras, len(ciclos))
    return ciclos


def sembrar_historia(gw, front_url, ids, rng, carpeta_fotos):
    ahora = datetime.now()
    fotos = Fotos(front_url, ids, carpeta_fotos)
    ciclos = []
    for meses_atras in range(MESES_DE_HISTORIA, 0, -1):
        try:
            ciclos += sembrar_mes(gw, front_url, ids, rng, meses_atras, ahora, fotos)
        except ErrorDelSistema:
            log.exception("Falló la siembra del mes -%d", meses_atras)
            raise
    ids.fotos = fotos
    return ciclos


def generar_rankings(gw):
    hoy = date.today()
    for meses_atras in range(MESES_DE_HISTORIA - 1, 0, -1):
        periodo = inicio_de_mes(hoy, meses_atras).strftime("%Y-%m")
        gw.admin("POST", f"/incentivos-service/ranking-mensual/generar?periodo={periodo}")
    log.info("Rankings de los %d meses anteriores generados", MESES_DE_HISTORIA - 1)
