import json
import logging
import math
import os
import time
import urllib.request
from dataclasses import dataclass
from datetime import datetime, timedelta

import pika

log = logging.getLogger("gps-simulador")

RADIO_DE_LA_TIERRA_EN_METROS = 6_371_000
MINUTOS_SIN_SENAL = 15


@dataclass(frozen=True)
class Coordenada:
    latitud: float
    longitud: float

    def metros_hasta(self, otra):
        lat1 = math.radians(self.latitud)
        lat2 = math.radians(otra.latitud)
        delta_lat = lat2 - lat1
        delta_lon = math.radians(otra.longitud - self.longitud)
        a = math.sin(delta_lat / 2) ** 2 + math.cos(lat1) * math.cos(lat2) * math.sin(delta_lon / 2) ** 2
        return 2 * RADIO_DE_LA_TIERRA_EN_METROS * math.asin(min(1, math.sqrt(a)))

    def avanzar_hacia(self, destino, metros):
        distancia = self.metros_hasta(destino)
        if distancia <= metros or distancia == 0:
            return destino
        fraccion = metros / distancia
        return Coordenada(self.latitud + (destino.latitud - self.latitud) * fraccion,
                          self.longitud + (destino.longitud - self.longitud) * fraccion)


def proxima_parada(ruta):
    for destino in ruta.get("destinosPendientes") or []:
        direccion = destino.get("direccion") or {}
        if direccion.get("latitud") is not None and direccion.get("longitud") is not None:
            return Coordenada(direccion["latitud"], direccion["longitud"])
    return None


def ultima_posicion_vigente(camion, ahora):
    ubicacion = (camion or {}).get("ubicacionActual") or {}
    if ubicacion.get("latitud") is None or ubicacion.get("longitud") is None or not ubicacion.get("timestamp"):
        return None
    momento = datetime.fromisoformat(ubicacion["timestamp"])
    if momento > ahora or ahora - momento > timedelta(minutes=MINUTOS_SIN_SENAL):
        return None
    return Coordenada(ubicacion["latitud"], ubicacion["longitud"])


class Flota:
    def __init__(self, deposito, velocidad_kmh, metros_por_reporte, ubicacion_inicial):
        self.deposito = deposito
        self.velocidad_kmh = velocidad_kmh
        self.metros_por_reporte = metros_por_reporte
        self.ubicacion_inicial = ubicacion_inicial
        self.posiciones = {}

    def reportes(self, rutas_en_curso, ahora):
        en_ruta = set()
        reportes = []
        for ruta in rutas_en_curso:
            camion_id = ruta.get("camionId")
            if not camion_id:
                continue
            en_ruta.add(camion_id)
            actual = self.posiciones.get(camion_id)
            if actual is None:
                actual = self.ubicacion_inicial(camion_id) or self.deposito
            parada = proxima_parada(ruta)
            siguiente = actual.avanzar_hacia(parada, self.metros_por_reporte) if parada else actual
            self.posiciones[camion_id] = siguiente
            reportes.append({
                "camionId": camion_id,
                "latitud": siguiente.latitud,
                "longitud": siguiente.longitud,
                "velocidad": 0.0 if siguiente == actual else self.velocidad_kmh,
                "timestamp": ahora.isoformat(timespec="seconds"),
            })
        for camion_id in list(self.posiciones):
            if camion_id not in en_ruta:
                del self.posiciones[camion_id]
        return reportes


class Logistica:
    def __init__(self, gateway, secreto):
        self.gateway = gateway.rstrip("/")
        self.secreto = secreto
        self.token = None
        self.vence = 0.0

    def _pedir(self, metodo, ruta, cuerpo=None, con_token=True):
        datos = json.dumps(cuerpo).encode() if cuerpo is not None else None
        pedido = urllib.request.Request(self.gateway + ruta, data=datos, method=metodo)
        pedido.add_header("Accept", "application/json")
        if datos is not None:
            pedido.add_header("Content-Type", "application/json")
        if con_token:
            pedido.add_header("Authorization", "Bearer " + self._token())
        with urllib.request.urlopen(pedido, timeout=10) as respuesta:
            return json.loads(respuesta.read() or b"null")

    def _token(self):
        if self.token is None or time.time() > self.vence:
            emitido = self._pedir("POST", "/auth-service/auth/token-de-servicio",
                                  {"servicio": "gps-simulador", "secreto": self.secreto}, con_token=False)
            self.token = emitido["accessToken"]
            self.vence = time.time() + max(30, emitido.get("expiraEnSegundos", 300) - 30)
        return self.token

    def rutas_en_curso(self):
        return [r for r in self._pedir("GET", "/logistica-service/rutas") or [] if r.get("estado") == "EN_CURSO"]

    def camion(self, camion_id):
        return self._pedir("GET", "/logistica-service/camiones/" + camion_id)


class Broker:
    def __init__(self, parametros, exchange, routing_key):
        self.parametros = parametros
        self.exchange = exchange
        self.routing_key = routing_key
        self.conexion = None
        self.canal = None

    def publicar(self, mensaje):
        if self.canal is None or self.canal.is_closed:
            self.conexion = pika.BlockingConnection(self.parametros)
            self.canal = self.conexion.channel()
        self.canal.basic_publish(self.exchange, self.routing_key, json.dumps(mensaje).encode(),
                                 pika.BasicProperties(content_type="application/json", delivery_mode=2))

    def cerrar(self):
        if self.conexion is not None and self.conexion.is_open:
            self.conexion.close()
        self.conexion = None
        self.canal = None


def main():
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s %(message)s")
    logging.getLogger("pika").setLevel(logging.WARNING)
    intervalo = int(os.environ.get("GPS_INTERVALO_MS", "3000")) / 1000
    velocidad = float(os.environ.get("GPS_VELOCIDAD_KMH", "40"))
    factor = float(os.environ.get("GPS_FACTOR_TIEMPO", "5"))
    deposito = Coordenada(float(os.environ.get("GPS_DEPOSITO_LATITUD", "-34.5986")),
                          float(os.environ.get("GPS_DEPOSITO_LONGITUD", "-58.4201")))

    logistica = Logistica(os.environ.get("GATEWAY_URL", "http://api-gateway:8086"), os.environ["JWT_SECRET"])
    broker = Broker(pika.ConnectionParameters(
        host=os.environ.get("RABBITMQ_HOST", "rabbitmq"),
        port=int(os.environ.get("RABBITMQ_PORT", "5672")),
        credentials=pika.PlainCredentials(os.environ["RABBITMQ_USER"], os.environ["RABBITMQ_PASSWORD"]),
        heartbeat=60),
        os.environ.get("GPS_EXCHANGE", "donatrack.events"),
        os.environ.get("GPS_ROUTING_KEY", "camion.ubicacion"))

    def ubicacion_inicial(camion_id):
        try:
            return ultima_posicion_vigente(logistica.camion(camion_id), datetime.now())
        except Exception as e:
            log.warning("No se pudo leer la última posición del camión %s: %s", camion_id, e)
            return None

    flota = Flota(deposito, velocidad, velocidad / 3.6 * intervalo * factor, ubicacion_inicial)
    log.info("GPS simulado: reporta cada %.1f s a %s/%s", intervalo, broker.exchange, broker.routing_key)

    while True:
        inicio = time.monotonic()
        try:
            for reporte in flota.reportes(logistica.rutas_en_curso(), datetime.now()):
                broker.publicar(reporte)
        except Exception as e:
            log.warning("No se pudieron reportar las posiciones: %s", e)
            broker.cerrar()
        time.sleep(max(0.0, intervalo - (time.monotonic() - inicio)))


if __name__ == "__main__":
    main()
