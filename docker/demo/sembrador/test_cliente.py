import unittest

from cliente import ErrorDelSistema, aviso_de_error, csrf_de, esperar, multipart


class ClienteTest(unittest.TestCase):

    def test_csrf_de(self):
        html = '<form><input type="hidden" name="_csrf" value="abc-123"/></form>' \
               '<form><input name="_csrf" value="otro"></form>'
        self.assertEqual("abc-123", csrf_de(html))

    def test_csrf_de_sin_formulario(self):
        with self.assertRaises(ValueError):
            csrf_de("<html></html>")

    def test_multipart_incluye_campos_y_archivo(self):
        cuerpo, tipo = multipart({"_csrf": "x", "nombre": "Empuje"}, [("fotos", "a.jpg", b"\xff\xd8datos")])
        self.assertTrue(tipo.startswith("multipart/form-data; boundary="))
        texto = cuerpo.decode("latin-1")
        self.assertIn('name="nombre"\r\n\r\nEmpuje\r\n', texto)
        self.assertIn('name="fotos"; filename="a.jpg"', texto)
        self.assertIn("Content-Type: image/jpeg", texto)
        self.assertIn("\xff\xd8datos", texto)

    def test_aviso_de_error(self):
        html = '<p class="flash flash-error" role="alert"><span class="flash-ic"><svg></svg></span>' \
               '<span>Esa foto no es de la entrega de esa donación.</span></p>'
        self.assertEqual("Esa foto no es de la entrega de esa donación.", aviso_de_error(html))

    def test_aviso_de_error_con_aviso_ok(self):
        html = '<p class="flash flash-ok" role="status"><span>Quedó destacada.</span></p>'
        self.assertIsNone(aviso_de_error(html))

    def test_esperar_devuelve_el_valor(self):
        valores = iter([None, None, 7])
        self.assertEqual(7, esperar(lambda: next(valores), "el siete", maximo=5, cada=0.01))

    def test_esperar_falla_con_descripcion(self):
        with self.assertRaises(TimeoutError) as error:
            esperar(lambda: None, "que la donación 5 quede LISTA_PARA_ENTREGAR", maximo=0.1, cada=0.02)
        self.assertIn("que la donación 5 quede LISTA_PARA_ENTREGAR", str(error.exception))

    def test_error_del_sistema_muestra_estado_y_cuerpo(self):
        error = ErrorDelSistema("POST", "/entidad/entregas/1/confirmar", 400, "foto rechazada")
        self.assertIn("POST /entidad/entregas/1/confirmar", str(error))
        self.assertIn("400", str(error))
        self.assertIn("foto rechazada", str(error))


if __name__ == "__main__":
    unittest.main()
