import os

CLAVE_DEMO = "demo-2026"
CABA = "Ciudad Autónoma de Buenos Aires"
BSAS = "Buenos Aires"

CATALOGO = [
    ("Mobiliario", "DURABLE", ["Sillas", "Mesas", "Camas"]),
    ("Alimentos", "PERECEDERO", ["Fideos secos", "Conservas", "Leche en polvo", "Arroz"]),
    ("Ropa", "DURABLE", ["Abrigos", "Calzado"]),
    ("Útiles escolares", "DURABLE", ["Cuadernos", "Mochilas"]),
    ("Higiene", "PERECEDERO", ["Pañales", "Jabón"]),
    ("Electrodomésticos", "DURABLE", ["Heladeras", "Estufas", "Ventiladores"]),
]

BIENES = {
    "Sillas": ["Silla de madera", "Silla plástica", "Silla de caño"],
    "Mesas": ["Mesa rectangular", "Mesa plegable", "Mesa redonda"],
    "Camas": ["Cama de una plaza", "Cucheta", "Colchón de una plaza"],
    "Fideos secos": ["Paquete de fideos secos", "Fideos tirabuzón", "Fideos mostachol"],
    "Conservas": ["Lata de arvejas", "Lata de tomate perita", "Lata de choclo"],
    "Leche en polvo": ["Leche en polvo entera", "Leche en polvo descremada"],
    "Arroz": ["Paquete de arroz largo fino", "Arroz integral"],
    "Abrigos": ["Campera de abrigo", "Buzo de frisa", "Frazada de dos plazas"],
    "Calzado": ["Zapatillas", "Botas de lluvia", "Zapatos escolares"],
    "Cuadernos": ["Cuaderno tapa dura", "Cuaderno espiralado", "Block de hojas"],
    "Mochilas": ["Mochila escolar", "Mochila con carrito"],
    "Pañales": ["Pañales talle G", "Pañales talle XG", "Pañales para adultos"],
    "Jabón": ["Jabón de tocador", "Jabón en polvo", "Jabón líquido"],
    "Heladeras": ["Heladera con freezer", "Heladera bajo mesada"],
    "Estufas": ["Estufa a gas", "Estufa eléctrica"],
    "Ventiladores": ["Ventilador de pie", "Ventilador de techo"],
}

UNIDAD = {"Fideos secos": "KILOGRAMOS", "Arroz": "KILOGRAMOS", "Leche en polvo": "KILOGRAMOS"}

_ENTIDADES = [
    ("Comedor Comunitario Los Piletones", "COMEDOR_COMUNITARIO", "Pergamino", 3651, "Villa Soldati", CABA, "1437", -34.6681, -58.4466),
    ("Merendero Sonrisas de Barracas", "MERENDERO", "Av. Montes de Oca", 1120, "Barracas", CABA, "1270", -34.6424, -58.3786),
    ("Escuela Primaria N° 7 D.E. 5", "ESCUELA", "Av. Caseros", 2320, "Parque Patricios", CABA, "1264", -34.6355, -58.4001),
    ("Hospital General de Agudos Dr. Cosme Argerich", "HOSPITAL_PUBLICO", "Pi y Margall", 750, "La Boca", CABA, "1155", -34.6300, -58.3634),
    ("Comedor Padre Mugica", "COMEDOR_COMUNITARIO", "Av. Antártida Argentina", 1400, "Retiro", CABA, "1104", -34.5852, -58.3772),
    ("Merendero Pancitas Felices", "MERENDERO", "Av. Eva Perón", 4100, "Parque Avellaneda", CABA, "1407", -34.6431, -58.4789),
    ("Escuela Técnica N° 9 Ing. Luis Huergo", "ESCUELA", "Perú", 802, "San Telmo", CABA, "1068", -34.6178, -58.3742),
    ("Comedor La Casita de Flores", "COMEDOR_COMUNITARIO", "Av. Avellaneda", 2650, "Flores", CABA, "1406", -34.6249, -58.4672),
    ("Hospital de Niños Ricardo Gutiérrez", "HOSPITAL_PUBLICO", "Gallo", 1330, "Recoleta", CABA, "1425", -34.5952, -58.4119),
    ("Merendero Manos Unidas Lugano", "MERENDERO", "Av. Larrazábal", 3800, "Villa Lugano", CABA, "1439", -34.6713, -58.4730),
    ("Escuela N° 20 D.E. 13 Bartolomé Mitre", "ESCUELA", "Av. Juan B. Alberdi", 5200, "Mataderos", CABA, "1440", -34.6460, -58.5040),
    ("Comedor San Cayetano de Liniers", "COMEDOR_COMUNITARIO", "Cuzco", 150, "Liniers", CABA, "1408", -34.6400, -58.5228),
    ("Merendero Corazones de Almagro", "MERENDERO", "Av. Medrano", 600, "Almagro", CABA, "1179", -34.6033, -58.4206),
    ("Hospital Pirovano", "HOSPITAL_PUBLICO", "Av. Monroe", 3555, "Coghlan", CABA, "1430", -34.5616, -58.4735),
    ("Escuela N° 3 D.E. 15 Granaderos de San Martín", "ESCUELA", "Av. Triunvirato", 4400, "Villa Urquiza", CABA, "1431", -34.5735, -58.4875),
    ("Comedor Los Chicos de Pompeya", "COMEDOR_COMUNITARIO", "Av. Sáenz", 1100, "Nueva Pompeya", CABA, "1437", -34.6503, -58.4170),
    ("Merendero Rayito de Sol", "MERENDERO", "Av. Cruz", 3200, "Villa Soldati", CABA, "1437", -34.6640, -58.4380),
    ("Escuela N° 11 D.E. 8 Juan B. Justo", "ESCUELA", "Av. Directorio", 1800, "Caballito", CABA, "1406", -34.6315, -58.4489),
    ("Comedor Comunitario El Ceibo", "COMEDOR_COMUNITARIO", "Av. Juan de Garay", 3000, "San Cristóbal", CABA, "1256", -34.6290, -58.4060),
    ("Merendero La Esperanza de Constitución", "MERENDERO", "Lima", 1500, "Constitución", CABA, "1138", -34.6255, -58.3818),
    ("Hospital Santojanni", "HOSPITAL_PUBLICO", "Pilar", 950, "Liniers", CABA, "1408", -34.6470, -58.5150),
    ("Escuela N° 6 D.E. 10 French y Beruti", "ESCUELA", "Av. Cabildo", 2900, "Núñez", CABA, "1428", -34.5560, -58.4640),
    ("Comedor Todos Juntos de Palermo", "COMEDOR_COMUNITARIO", "Av. Córdoba", 4900, "Palermo", CABA, "1414", -34.5925, -58.4310),
    ("Merendero Pequeños Gigantes", "MERENDERO", "Av. San Martín", 2600, "La Paternal", CABA, "1416", -34.6000, -58.4710),
    ("Comedor Nuestra Señora de Luján", "COMEDOR_COMUNITARIO", "Av. Mitre", 2100, "Avellaneda", BSAS, "1870", -34.6750, -58.3500),
    ("Merendero Los Gurises de Lanús", "MERENDERO", "Av. Hipólito Yrigoyen", 4200, "Lanús", BSAS, "1824", -34.7000, -58.3920),
    ("Escuela Secundaria N° 4 de Quilmes", "ESCUELA", "Av. Calchaquí", 1200, "Quilmes", BSAS, "1878", -34.7320, -58.2800),
    ("Hospital Evita de Lanús", "HOSPITAL_PUBLICO", "Río de Janeiro", 1910, "Lanús Oeste", BSAS, "1824", -34.7010, -58.4050),
    ("Comedor Villa Fiorito Solidaria", "COMEDOR_COMUNITARIO", "Av. Caaguazú", 800, "Villa Fiorito", BSAS, "1831", -34.7080, -58.4500),
    ("Merendero Estrellitas de Lomas", "MERENDERO", "Av. Meeks", 300, "Lomas de Zamora", BSAS, "1832", -34.7600, -58.3990),
    ("Escuela Primaria N° 15 de San Justo", "ESCUELA", "Av. Juan Manuel de Rosas", 3200, "San Justo", BSAS, "1754", -34.6820, -58.5600),
    ("Comedor La Matanza Unida", "COMEDOR_COMUNITARIO", "Av. Crovara", 2200, "La Tablada", BSAS, "1766", -34.6950, -58.5300),
    ("Hospital Paroissien", "HOSPITAL_PUBLICO", "Av. Juan Manuel de Rosas", 5975, "Isidro Casanova", BSAS, "1765", -34.7080, -58.5750),
    ("Merendero Caritas Dulces de Morón", "MERENDERO", "Av. Rivadavia", 17800, "Morón", BSAS, "1708", -34.6530, -58.6150),
    ("Comedor San Martín de Porres", "COMEDOR_COMUNITARIO", "Av. Perón", 3400, "San Martín", BSAS, "1650", -34.5770, -58.5400),
    ("Escuela N° 22 de Caseros", "ESCUELA", "Av. San Martín", 2800, "Caseros", BSAS, "1678", -34.6050, -58.5640),
    ("Merendero Brotecitos de Vicente López", "MERENDERO", "Av. Maipú", 1500, "Vicente López", BSAS, "1638", -34.5270, -58.4790),
    ("Comedor El Abrazo de Tigre", "COMEDOR_COMUNITARIO", "Av. Cazón", 1200, "Tigre", BSAS, "1648", -34.4250, -58.5800),
    ("Hospital Materno Infantil de San Isidro", "HOSPITAL_PUBLICO", "Diego Palma", 505, "San Isidro", BSAS, "1642", -34.4720, -58.5130),
    ("Merendero Semillitas de Berazategui", "MERENDERO", "Av. 14", 4300, "Berazategui", BSAS, "1884", -34.7640, -58.2120),
]


def _usuario(nombre):
    simple = nombre.lower()
    for a, b in (("á", "a"), ("é", "e"), ("í", "i"), ("ó", "o"), ("ú", "u"), ("ñ", "n"), ("°", ""), (".", "")):
        simple = simple.replace(a, b)
    palabras = [p for p in simple.split() if p not in ("de", "la", "los", "las", "el", "n", "del", "y")]
    return ".".join(palabras)[:30].strip(".")


ENTIDADES = [
    {"razonSocial": r, "tipo": t, "calle": c, "altura": a, "localidad": l, "provincia": p, "codPostal": cp,
     "latitud": lat, "longitud": lon, "usuario": _usuario(r), "email": f"{_usuario(r)}@example.org"}
    for r, t, c, a, l, p, cp, lat, lon in _ENTIDADES
]

_NOMBRES_F = ["María", "Lucía", "Sofía", "Valentina", "Camila", "Martina", "Julieta", "Florencia", "Agustina",
              "Paula", "Carolina", "Laura", "Natalia", "Romina", "Silvia", "Graciela", "Ana", "Belén", "Micaela", "Rocío"]
_NOMBRES_M = ["Juan", "Martín", "Lucas", "Mateo", "Santiago", "Nicolás", "Diego", "Pablo", "Federico", "Gustavo",
              "Hernán", "Javier", "Marcelo", "Sergio", "Andrés", "Tomás", "Joaquín", "Facundo", "Ezequiel", "Ramiro"]
_APELLIDOS = ["González", "Rodríguez", "Gómez", "Fernández", "López", "Díaz", "Martínez", "Pérez", "García", "Sánchez",
              "Romero", "Sosa", "Torres", "Álvarez", "Ruiz", "Ramírez", "Flores", "Benítez", "Acosta", "Medina",
              "Herrera", "Suárez", "Aguirre", "Pereyra", "Gutiérrez", "Giménez", "Molina", "Silva", "Castro", "Rojas"]
_CALLES = [("Av. Rivadavia", "Caballito", "1424"), ("Av. Corrientes", "Almagro", "1194"), ("Av. Santa Fe", "Palermo", "1425"),
           ("Av. Cabildo", "Belgrano", "1426"), ("Av. San Juan", "Boedo", "1232"), ("Av. Entre Ríos", "Balvanera", "1080"),
           ("Av. Directorio", "Flores", "1406"), ("Av. Scalabrini Ortiz", "Villa Crespo", "1414"),
           ("Av. Belgrano", "Monserrat", "1092"), ("Av. Gaona", "Floresta", "1407")]
_EMPRESAS = [("Panificados del Sur", "Alimentación"), ("Distribuidora Río de la Plata", "Distribución"),
             ("Textil Avellaneda", "Textil"), ("Muebles San Telmo", "Mueblería"), ("Librería El Ateneo Escolar", "Librería"),
             ("Farmacias Unidas", "Farmacia"), ("Supermercados La Económica", "Supermercado"),
             ("Electro Hogar Once", "Electrodomésticos"), ("Calzados Patricios", "Calzado"), ("Lácteos La Pampa", "Lácteos"),
             ("Fundación Manos Abiertas", "Solidaridad"), ("Cooperativa Trabajo y Futuro", "Cooperativa"),
             ("Club Atlético Barracas Juniors", "Deportes"), ("Constructora Pilar", "Construcción"),
             ("Transportes Del Oeste", "Logística"), ("Molinos Chivilcoy", "Alimentación"), ("Papelera Lanús", "Papelera"),
             ("Fundación Pequeños Pasos", "Infancia"), ("Hotel Plaza Congreso", "Hotelería"), ("Banco Solidario Cooperativo", "Finanzas"),
             ("Agroindustrias Pergamino", "Agro"), ("Ferretería Industrial Morón", "Ferretería"),
             ("Colegio de Escribanos Solidario", "Profesional"), ("Laboratorio Andino", "Farmacéutica"),
             ("Juguetería El Trencito", "Juguetería"), ("Imprenta Gráfica Norte", "Gráfica"),
             ("Asociación Vecinal Parque Chas", "Vecinal"), ("Rotary Club Caballito", "Solidaridad"),
             ("Mercado Central Puesto 14", "Frutihortícola"), ("Tienda Deportiva Liniers", "Deportes")]
_TIPOS_ORG = ["EMPRESA", "ONG", "INSTITUCION", "EMPRESA", "EMPRESA"]


def cuit(prefijo, numero):
    base = f"{prefijo}{numero:08d}"
    pesos = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2]
    resto = 11 - sum(int(c) * p for c, p in zip(base, pesos)) % 11
    return base + str(0 if resto == 11 else 9 if resto == 10 else resto)


def _perfil(rng):
    sorteo = rng.random()
    return "constante" if sorteo < 0.25 else "esporadico" if sorteo < 0.8 else "unico"


def donantes(rng):
    resultado = []
    for i in range(120):
        femenino = i % 2 == 0
        nombre = rng.choice(_NOMBRES_F if femenino else _NOMBRES_M)
        apellido = rng.choice(_APELLIDOS)
        calle, localidad, cp = rng.choice(_CALLES)
        usuario = _usuario(f"{nombre} {apellido}") + f".{i + 1}"
        resultado.append({
            "medioDeContacto": f"{usuario}@example.org",
            "medioPredeterminado": "EMAIL",
            "detalle": {"type": "humana", "nombre": nombre, "apellido": apellido,
                        "fechaDeNacimiento": f"{rng.randint(1955, 2003)}-{rng.randint(1, 12):02d}-{rng.randint(1, 28):02d}",
                        "tipoDocumento": "DNI", "documento": str(rng.randint(14_000_000, 44_999_999)),
                        "genero": "FEMENINO" if femenino else "MASCULINO",
                        "calle": calle, "altura": rng.randint(100, 7000), "localidad": localidad,
                        "provincia": CABA, "codPostal": cp},
            "perfil": _perfil(rng),
        })
    for i, (razon, rubro) in enumerate(_EMPRESAS):
        usuario = _usuario(razon)
        resultado.append({
            "medioDeContacto": f"{usuario}@example.org",
            "medioPredeterminado": "EMAIL",
            "detalle": {"type": "juridica", "razonSocial": razon, "tipo": _TIPOS_ORG[i % len(_TIPOS_ORG)],
                        "rubro": rubro, "cuit": cuit(30, 50_000_000 + rng.randint(0, 9_999_999)),
                        "representantes": []},
            "perfil": _perfil(rng),
        })
    return resultado


def correo_de_actor(usuario, base):
    base = (base or "").strip().lower()
    if "@" not in base:
        return f"{usuario}@example.org"
    local, dominio = base.split("@", 1)
    return f"{local}+{usuario}@{dominio}"


CORREO_ACTORES = os.environ.get("SEMBRADOR_CORREO_ACTORES", "")


def _entidad(clave, usuario, razon, tipo, calle, altura, localidad, cp, lat, lon):
    return clave, {"rol": "ENTIDAD", "usuario": usuario, "clave": CLAVE_DEMO,
                   "email": correo_de_actor(usuario, CORREO_ACTORES),
                   "razonSocial": razon, "tipo": tipo, "calle": calle, "altura": altura, "localidad": localidad,
                   "provincia": CABA, "codPostal": cp, "latitud": lat, "longitud": lon}


def _donante(clave, usuario, nombre, apellido, documento, genero, email=None):
    return clave, {"rol": "DONANTE", "usuario": usuario, "clave": CLAVE_DEMO,
                   "email": email or correo_de_actor(usuario, CORREO_ACTORES), "nombre": nombre, "apellido": apellido,
                   "documento": documento, "genero": genero}


def _chofer(clave, usuario, nombre, apellido):
    return clave, {"rol": "CHOFER", "usuario": usuario, "clave": CLAVE_DEMO,
                   "email": correo_de_actor(usuario, CORREO_ACTORES),
                   "nombre": nombre, "apellido": apellido}


ACTORES = dict([
    _entidad("flujo2_entidad", "flujo2.entidad", "Comedor Los Pibes de Boedo", "COMEDOR_COMUNITARIO",
             "Av. Boedo", 1250, "Boedo", "1218", -34.6290, -58.4165),
    _donante("flujo3_donante", "flujo3.donante", "Lucía", "Fernández", "35111222", "FEMENINO"),
    _entidad("flujo4_entidad_a", "flujo4.entidad.a", "Comedor Esperanza de Parque Chacabuco", "COMEDOR_COMUNITARIO",
             "Av. Asamblea", 1100, "Parque Chacabuco", "1406", -34.6340, -58.4400),
    _entidad("flujo4_entidad_b", "flujo4.entidad.b", "Escuela N° 12 D.E. 6 Florentino Ameghino", "ESCUELA",
             "Av. La Plata", 1900, "Boedo", "1250", -34.6305, -58.4210),
    _donante("flujo4_donante", "flujo4.donante", "Martín", "Acosta", "29444555", "MASCULINO"),
    _chofer("flujo5_chofer", "flujo5.chofer", "Ramiro", "Gómez"),
    _entidad("flujo5_entidad", "flujo5.entidad", "Merendero Los Patitos de Mataderos", "MERENDERO",
             "Av. Lisandro de la Torre", 2100, "Mataderos", "1440", -34.6560, -58.5010),
    _donante("flujo5_donante", "flujo5.donante", "Florencia", "Sosa", "33666777", "FEMENINO"),
    _entidad("flujo6_entidad", "flujo6.entidad", "Hogar de Niños Santa Clara", "COMEDOR_COMUNITARIO",
             "Av. Independencia", 3200, "Boedo", "1225", -34.6185, -58.4130),
    _chofer("flujo6_chofer", "flujo6.chofer", "Daniel", "Quiroga"),
    _donante("flujo6_donante", "flujo6.donante", "Joaquín", "Benítez", "37888999", "MASCULINO"),
    _entidad("flujo7_entidad", "flujo7.entidad", "Comedor Copa de Leche Villa Soldati", "COMEDOR_COMUNITARIO",
             "Av. Mariano Acosta", 2500, "Villa Soldati", "1437", -34.6620, -58.4510),
    _donante("flujo7_donante", "flujo7.donante", "Graciela", "Medina", "20333444", "FEMENINO"),
    _donante("flujo8_donante", "flujo8.donante", "Tomás", "Muller", "41222333", "MASCULINO",
             email="tmuller@frba.utn.edu.ar"),
    _donante("flujo8_racha", "flujo8.racha", "Hernán", "Rojas", "31555666", "MASCULINO"),
    _chofer("error3_chofer", "error3.chofer", "Sergio", "Herrera"),
    _entidad("error3_entidad", "error3.entidad", "Merendero Abuela Rosa de Floresta", "MERENDERO",
             "Av. Gaona", 3900, "Floresta", "1407", -34.6230, -58.4800),
])

CAMIONES = [
    {"patente": "AE 214 KD", "marca": "Iveco", "modelo": "Daily 35-150", "capacidadVolumen": 12.0, "altura": 2.6,
     "capacidadDeCarga": 3500.0},
    {"patente": "AF 532 LM", "marca": "Mercedes-Benz", "modelo": "Sprinter 515", "capacidadVolumen": 14.0,
     "altura": 2.8, "capacidadDeCarga": 4000.0},
    {"patente": "AD 908 PR", "marca": "Ford", "modelo": "Cargo 1723", "capacidadVolumen": 30.0, "altura": 3.4,
     "capacidadDeCarga": 9000.0},
    {"patente": "AG 117 TS", "marca": "Renault", "modelo": "Master Furgón", "capacidadVolumen": 10.0, "altura": 2.5,
     "capacidadDeCarga": 1600.0},
    {"patente": "AE 776 BN", "marca": "Volkswagen", "modelo": "Delivery 9.170", "capacidadVolumen": 22.0,
     "altura": 3.1, "capacidadDeCarga": 6000.0},
]

CHOFERES = [
    {"usuario": "chofer.paz", "clave": CLAVE_DEMO, "email": "chofer.paz@example.org",
     "nombre": "Mariela", "apellido": "Paz"},
]
