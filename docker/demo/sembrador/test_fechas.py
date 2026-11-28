import random
import unittest
from datetime import datetime, timedelta

from fechas import ESTADOS, fechas_de_donacion, fechas_de_ruta

AHORA = datetime(2026, 11, 25, 12, 0)


class FechasTest(unittest.TestCase):

    def test_la_ruta_sale_despues_de_la_ultima_carga(self):
        cargas = [datetime(2026, 6, 3, 10), datetime(2026, 6, 20, 17, 30)]
        ruta = fechas_de_ruta(cargas, random.Random(1), AHORA)
        self.assertGreaterEqual(ruta["inicio"] - max(cargas), timedelta(days=2))
        self.assertLessEqual(ruta["inicio"] - max(cargas), timedelta(days=6))
        self.assertEqual(9, ruta["inicio"].hour)
        self.assertEqual(ruta["inicio"].date(), ruta["dia"])
        self.assertEqual(ruta["inicio"].date() - timedelta(days=1), ruta["lista"].date())

    def test_estados_en_orden_estricto(self):
        rng = random.Random(7)
        for _ in range(200):
            carga = AHORA - timedelta(days=rng.randint(3, 180), hours=rng.randint(0, 20))
            ruta = fechas_de_ruta([carga], rng, AHORA)
            fechas = fechas_de_donacion(carga, ruta, rng.randint(0, 9))
            self.assertEqual(carga, fechas["EN_DEPOSITO"])
            valores = [fechas[e] for e in ESTADOS]
            self.assertEqual(sorted(valores), valores)
            self.assertEqual(len(set(valores)), len(valores))
            self.assertLess(fechas["ENTREGADA"], AHORA - timedelta(hours=1))

    def test_carga_reciente_se_comprime_antes_de_ahora(self):
        carga = AHORA - timedelta(days=1, hours=2)
        ruta = fechas_de_ruta([carga], random.Random(3), AHORA)
        fechas = fechas_de_donacion(carga, ruta, 9)
        self.assertLess(fechas["ENTREGADA"], AHORA - timedelta(hours=1))
        self.assertGreater(fechas["ASIGNACION_REALIZADA"], carga)

    def test_paradas_mas_tarde_se_entregan_despues(self):
        carga = datetime(2026, 7, 1, 11)
        ruta = fechas_de_ruta([carga], random.Random(5), AHORA)
        primera = fechas_de_donacion(carga, ruta, 0)["ENTREGADA"]
        tercera = fechas_de_donacion(carga, ruta, 2)["ENTREGADA"]
        self.assertLess(primera, tercera)


if __name__ == "__main__":
    unittest.main()
