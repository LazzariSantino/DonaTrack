import unittest
from pathlib import Path

from base import archivo_de_insignia


class BaseTest(unittest.TestCase):

    def test_archivo_de_insignia(self):
        self.assertEqual("sosten.jpg", archivo_de_insignia("Sostén"))
        self.assertEqual("ciclo-completo.jpg", archivo_de_insignia("Ciclo Completo"))

    def test_hay_imagen_para_cada_insignia_del_catalogo_inicial(self):
        nombres = ["Empuje", "Arranque", "Apertura", "Destino", "Constancia", "Variedad", "Volumen", "Impacto",
                   "Sostén", "Escala", "Ciclo Completo", "Alcance", "Magnitud", "Trayectoria", "Pilar"]
        carpeta = Path(__file__).resolve().parent.parent / "insignias"
        if not carpeta.exists():
            carpeta = Path("/demo/insignias")
        for nombre in nombres:
            self.assertTrue((carpeta / archivo_de_insignia(nombre)).exists(), nombre)


if __name__ == "__main__":
    unittest.main()
