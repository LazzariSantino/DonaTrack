import random
import unittest

import datos


def cuit_valido(cuit):
    pesos = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2]
    resto = 11 - sum(int(c) * p for c, p in zip(cuit[:10], pesos)) % 11
    verificador = 0 if resto == 11 else 9 if resto == 10 else resto
    return len(cuit) == 11 and verificador == int(cuit[10])


class DatosTest(unittest.TestCase):

    def test_catalogo(self):
        self.assertEqual(6, len(datos.CATALOGO))
        subcategorias = [s for _, _, subs in datos.CATALOGO for s in subs]
        self.assertGreaterEqual(len(subcategorias), 16)
        self.assertEqual(len(subcategorias), len(set(subcategorias)))
        for _, condicion, _ in datos.CATALOGO:
            self.assertIn(condicion, ("PERECEDERO", "DURABLE"))
        for subcategoria in subcategorias:
            self.assertTrue(datos.BIENES[subcategoria], subcategoria)
        for nombre in ("Sillas", "Mesas", "Fideos secos", "Conservas"):
            self.assertIn(nombre, subcategorias)

    def test_entidades_geolocalizadas_y_unicas(self):
        self.assertEqual(40, len(datos.ENTIDADES))
        self.assertEqual(40, len({e["razonSocial"] for e in datos.ENTIDADES}))
        self.assertEqual(40, len({e["usuario"] for e in datos.ENTIDADES}))
        for e in datos.ENTIDADES:
            self.assertTrue(-35 < e["latitud"] < -34.3, e["razonSocial"])
            self.assertTrue(-59 < e["longitud"] < -58.2, e["razonSocial"])
            self.assertIn(e["tipo"], ("COMEDOR_COMUNITARIO", "HOSPITAL_PUBLICO", "ESCUELA", "MERENDERO"))

    def test_donantes(self):
        donantes = datos.donantes(random.Random(2026))
        self.assertEqual(150, len(donantes))
        self.assertEqual(120, sum(1 for d in donantes if d["detalle"]["type"] == "humana"))
        self.assertEqual(150, len({d["medioDeContacto"] for d in donantes}))
        for d in donantes:
            self.assertTrue(d["medioDeContacto"].endswith("@example.org"))
            self.assertIn(d["perfil"], ("constante", "esporadico", "unico"))
            if d["detalle"]["type"] == "juridica":
                self.assertTrue(cuit_valido(d["detalle"]["cuit"]), d["detalle"]["cuit"])
            else:
                self.assertTrue(7 <= len(d["detalle"]["documento"]) <= 8)

    def test_donantes_con_la_misma_semilla(self):
        self.assertEqual(datos.donantes(random.Random(2026)), datos.donantes(random.Random(2026)))

    def test_actores(self):
        self.assertEqual("tmuller@frba.utn.edu.ar", datos.ACTORES["flujo8_donante"]["email"])
        for clave, actor in datos.ACTORES.items():
            if clave != "flujo8_donante":
                self.assertTrue(actor["email"].endswith("@example.org"), clave)
            self.assertRegex(actor["usuario"], r"^[a-z0-9._-]{4,30}$")
            self.assertGreaterEqual(len(actor["clave"]), 8)
        razones = {e["razonSocial"] for e in datos.ENTIDADES}
        for clave, actor in datos.ACTORES.items():
            if actor["rol"] == "ENTIDAD":
                self.assertNotIn(actor["razonSocial"], razones, clave)
                self.assertTrue(-35 < actor["latitud"] < -34.3, clave)

    def test_correo_de_actor_con_alias(self):
        self.assertEqual("ana+flujo4.donante@gmail.com", datos.correo_de_actor("flujo4.donante", "Ana@gmail.com"))
        self.assertEqual("flujo4.donante@example.org", datos.correo_de_actor("flujo4.donante", ""))

    def test_flota(self):
        self.assertEqual(5, len(datos.CAMIONES))
        self.assertEqual(5, len({c["patente"] for c in datos.CAMIONES}))
        choferes_actores = [a for a in datos.ACTORES.values() if a["rol"] == "CHOFER"]
        self.assertEqual(4, len(datos.CHOFERES) + len(choferes_actores))
        for flujo in ("flujo5_chofer", "flujo6_chofer", "error3_chofer"):
            self.assertEqual("CHOFER", datos.ACTORES[flujo]["rol"], flujo)


if __name__ == "__main__":
    unittest.main()
