import unittest
from datetime import datetime, timedelta

from gps_simulador import Coordenada, Flota, ultima_posicion_vigente

DEPOSITO = Coordenada(-34.5986, -58.4201)
ENTIDAD = Coordenada(-34.6200, -58.4000)
OTRA_ENTIDAD = Coordenada(-34.6300, -58.3900)
METROS_POR_REPORTE = 40 / 3.6 * 3
AHORA = datetime(2026, 11, 23, 15, 0, 0)


def ruta(camion_id, *paradas):
    return {"camionId": camion_id, "estado": "EN_CURSO", "destinosPendientes": [
        {"direccion": {"latitud": p.latitud, "longitud": p.longitud}} for p in paradas]}


def flota(ubicacion_inicial=lambda camion_id: None):
    return Flota(DEPOSITO, 40, METROS_POR_REPORTE, ubicacion_inicial)


class CoordenadaTest(unittest.TestCase):

    def test_avanza_lo_pedido_en_linea_recta(self):
        siguiente = DEPOSITO.avanzar_hacia(ENTIDAD, 100)
        self.assertAlmostEqual(DEPOSITO.metros_hasta(siguiente), 100, delta=0.5)
        self.assertAlmostEqual(DEPOSITO.metros_hasta(ENTIDAD),
                               DEPOSITO.metros_hasta(siguiente) + siguiente.metros_hasta(ENTIDAD), delta=0.5)

    def test_no_se_pasa_del_destino(self):
        self.assertEqual(DEPOSITO.avanzar_hacia(ENTIDAD, 1_000_000), ENTIDAD)


class FlotaTest(unittest.TestCase):

    def test_el_camion_sale_del_deposito_hacia_la_primera_parada(self):
        [reporte] = flota().reportes([ruta("c1", ENTIDAD, OTRA_ENTIDAD)], AHORA)
        posicion = Coordenada(reporte["latitud"], reporte["longitud"])
        self.assertAlmostEqual(DEPOSITO.metros_hasta(posicion), METROS_POR_REPORTE, delta=0.5)
        self.assertLess(posicion.metros_hasta(ENTIDAD), DEPOSITO.metros_hasta(ENTIDAD))
        self.assertEqual(reporte["velocidad"], 40)
        self.assertEqual(reporte["camionId"], "c1")
        self.assertEqual(reporte["timestamp"], "2026-11-23T15:00:00")

    def test_cada_reporte_sigue_desde_el_anterior(self):
        f = flota()
        primero = f.reportes([ruta("c1", ENTIDAD)], AHORA)[0]
        segundo = f.reportes([ruta("c1", ENTIDAD)], AHORA)[0]
        uno = Coordenada(primero["latitud"], primero["longitud"])
        dos = Coordenada(segundo["latitud"], segundo["longitud"])
        self.assertAlmostEqual(uno.metros_hasta(dos), METROS_POR_REPORTE, delta=0.5)

    def test_en_la_parada_se_queda_quieto_hasta_que_la_confirmen(self):
        f = Flota(DEPOSITO, 40, 1_000_000, lambda camion_id: None)
        llegada = f.reportes([ruta("c1", ENTIDAD, OTRA_ENTIDAD)], AHORA)[0]
        quieto = f.reportes([ruta("c1", ENTIDAD, OTRA_ENTIDAD)], AHORA)[0]
        self.assertEqual((llegada["latitud"], llegada["longitud"]), (ENTIDAD.latitud, ENTIDAD.longitud))
        self.assertEqual((quieto["latitud"], quieto["longitud"]), (ENTIDAD.latitud, ENTIDAD.longitud))
        self.assertEqual(quieto["velocidad"], 0.0)

        sigue = f.reportes([ruta("c1", OTRA_ENTIDAD)], AHORA)[0]
        self.assertEqual((sigue["latitud"], sigue["longitud"]), (OTRA_ENTIDAD.latitud, OTRA_ENTIDAD.longitud))
        self.assertEqual(sigue["velocidad"], 40)

    def test_retoma_desde_la_ultima_posicion_que_tiene_logistica(self):
        retomada = Coordenada(-34.6100, -58.4100)
        [reporte] = flota(lambda camion_id: retomada).reportes([ruta("c1", ENTIDAD)], AHORA)
        posicion = Coordenada(reporte["latitud"], reporte["longitud"])
        self.assertAlmostEqual(retomada.metros_hasta(posicion), METROS_POR_REPORTE, delta=0.5)

    def test_salta_las_paradas_sin_coordenadas(self):
        r = ruta("c1", ENTIDAD)
        r["destinosPendientes"].insert(0, {"direccion": {"latitud": None, "longitud": None}})
        f = Flota(DEPOSITO, 40, 1_000_000, lambda camion_id: None)
        [reporte] = f.reportes([r], AHORA)
        self.assertEqual((reporte["latitud"], reporte["longitud"]), (ENTIDAD.latitud, ENTIDAD.longitud))

    def test_sin_paradas_pendientes_reporta_donde_esta_sin_moverse(self):
        [reporte] = flota().reportes([ruta("c1")], AHORA)
        self.assertEqual((reporte["latitud"], reporte["longitud"]), (DEPOSITO.latitud, DEPOSITO.longitud))
        self.assertEqual(reporte["velocidad"], 0.0)

    def test_cuando_termina_la_ruta_deja_de_reportar_y_la_proxima_sale_del_deposito(self):
        f = flota()
        f.reportes([ruta("c1", ENTIDAD)], AHORA)
        self.assertEqual(f.reportes([], AHORA), [])
        [reporte] = f.reportes([ruta("c1", ENTIDAD)], AHORA)
        posicion = Coordenada(reporte["latitud"], reporte["longitud"])
        self.assertAlmostEqual(DEPOSITO.metros_hasta(posicion), METROS_POR_REPORTE, delta=0.5)


class UltimaPosicionTest(unittest.TestCase):

    def camion(self, momento):
        return {"ubicacionActual": {"latitud": -34.61, "longitud": -58.41, "timestamp": momento.isoformat()}}

    def test_usa_una_posicion_reciente(self):
        self.assertEqual(ultima_posicion_vigente(self.camion(AHORA - timedelta(minutes=2)), AHORA),
                         Coordenada(-34.61, -58.41))

    def test_descarta_una_posicion_vieja_o_del_futuro(self):
        self.assertIsNone(ultima_posicion_vigente(self.camion(AHORA - timedelta(minutes=16)), AHORA))
        self.assertIsNone(ultima_posicion_vigente(self.camion(AHORA + timedelta(minutes=1)), AHORA))

    def test_sin_posicion_no_hay_nada_que_retomar(self):
        self.assertIsNone(ultima_posicion_vigente({"ubicacionActual": None}, AHORA))
        self.assertIsNone(ultima_posicion_vigente(None, AHORA))


if __name__ == "__main__":
    unittest.main()
