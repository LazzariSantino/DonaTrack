import unittest
from pathlib import Path

import datos
from historia import nombre_de_foto

CARPETA = next(c for c in (Path("/demo/fotos"), Path(__file__).resolve().parent.parent / "fotos") if c.is_dir())


class FotosDeLaDemoTest(unittest.TestCase):
    def test_cada_subcategoria_del_catalogo_tiene_su_foto(self):
        faltan = [sub for _, _, subcategorias in datos.CATALOGO for sub in subcategorias
                  if not (CARPETA / nombre_de_foto(sub)).is_file()]
        self.assertEqual([], faltan)

    def test_el_nombre_no_lleva_tildes_ni_espacios(self):
        self.assertEqual("panales.jpg", nombre_de_foto("Pañales"))
        self.assertEqual("fideos-secos.jpg", nombre_de_foto("Fideos secos"))
        self.assertEqual("leche-en-polvo.jpg", nombre_de_foto("Leche en polvo"))
        self.assertEqual("jabon.jpg", nombre_de_foto("Jabón"))


if __name__ == "__main__":
    unittest.main()
