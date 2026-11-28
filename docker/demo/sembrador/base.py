import logging
import random
import unicodedata
from dataclasses import dataclass, field
from pathlib import Path

import datos
from cliente import Front

log = logging.getLogger("sembrador")

CARPETA_INSIGNIAS = Path("/demo/insignias")


@dataclass
class Ids:
    subcategorias: dict = field(default_factory=dict)
    categoria_de: dict = field(default_factory=dict)
    entidades: dict = field(default_factory=dict)
    donantes: list = field(default_factory=list)
    camiones: dict = field(default_factory=dict)
    choferes: dict = field(default_factory=dict)
    actores: dict = field(default_factory=dict)


def archivo_de_insignia(nombre):
    sin_tildes = unicodedata.normalize("NFKD", nombre).encode("ascii", "ignore").decode()
    return sin_tildes.lower().replace(" ", "-") + ".jpg"


def _cuenta(gw, usuario, email, clave, rol, persona_id):
    gw.servicio("POST", "/auth-service/usuarios", {"nombreDeUsuario": usuario, "email": email,
                                                   "contrasenia": clave, "rol": rol, "personaId": persona_id})


def _alta_entidad(gw, e):
    creada = gw.servicio("POST", "/donaciones-service/entidades", {
        "tipo": e["tipo"], "razonSocial": e["razonSocial"], "calle": e["calle"], "altura": e["altura"],
        "localidad": e["localidad"], "provincia": e["provincia"], "codPostal": e["codPostal"],
        "medioDeContacto": e["email"], "tipoMedioDeContacto": "EMAIL",
        "correosPersonasRepresentantes": [e["email"]], "latitud": e["latitud"], "longitud": e["longitud"]})
    return creada["id"]


def _alta_donante_humano(gw, actor, rng):
    calle, localidad, cp = rng.choice(datos._CALLES)
    creado = gw.servicio("POST", "/donaciones-service/donantes", {
        "medioDeContacto": actor["email"], "medioPredeterminado": "EMAIL",
        "detalle": {"type": "humana", "nombre": actor["nombre"], "apellido": actor["apellido"],
                    "fechaDeNacimiento": "1992-04-18", "tipoDocumento": "DNI", "documento": actor["documento"],
                    "genero": actor["genero"], "calle": calle, "altura": rng.randint(100, 5000),
                    "localidad": localidad, "provincia": datos.CABA, "codPostal": cp}})
    return creado["id"]


def sembrar_catalogo(gw, ids):
    for categoria, condicion, subcategorias in datos.CATALOGO:
        creada = gw.admin("POST", "/donaciones-service/categorias", {"nombre": categoria, "condicion": condicion})
        for nombre in subcategorias:
            sub = gw.admin("POST", "/donaciones-service/subcategorias", {"nombre": nombre, "categoriaId": creada["id"]})
            ids.subcategorias[nombre] = sub["id"]
            ids.categoria_de[nombre] = categoria
    log.info("Catálogo: %d categorías y %d subcategorías", len(datos.CATALOGO), len(ids.subcategorias))


def sembrar_personas(gw, ids, rng):
    for e in datos.ENTIDADES:
        ids.entidades[e["razonSocial"]] = _alta_entidad(gw, e)
        _cuenta(gw, e["usuario"], e["email"], datos.CLAVE_DEMO, "ENTIDAD", ids.entidades[e["razonSocial"]])
    log.info("Entidades: %d, cada una con su cuenta", len(ids.entidades))

    for d in datos.donantes(rng):
        cuerpo = {k: v for k, v in d.items() if k != "perfil"}
        ids.donantes.append({"id": gw.servicio("POST", "/donaciones-service/donantes", cuerpo)["id"],
                             "perfil": d["perfil"], "nombre": _nombre(d)})
    log.info("Donantes sin cuenta: %d", len(ids.donantes))

    for clave, actor in datos.ACTORES.items():
        if actor["rol"] == "ENTIDAD":
            persona = _alta_entidad(gw, actor)
            ids.entidades[actor["razonSocial"]] = persona
        elif actor["rol"] == "DONANTE":
            persona = _alta_donante_humano(gw, actor, rng)
        else:
            continue
        _cuenta(gw, actor["usuario"], actor["email"], actor["clave"], actor["rol"], persona)
        ids.actores[clave] = persona
    log.info("Actores de los flujos con cuenta: %d", len(ids.actores))


def _nombre(d):
    detalle = d["detalle"]
    return detalle.get("razonSocial") or f'{detalle["nombre"]} {detalle["apellido"]}'


def sembrar_flota(gw, ids):
    for camion in datos.CAMIONES:
        ids.camiones[camion["patente"]] = gw.admin("POST", "/logistica-service/camiones", camion)["id"]
    choferes = list(datos.CHOFERES) + [dict(a, clave_actor=k) for k, a in datos.ACTORES.items() if a["rol"] == "CHOFER"]
    for chofer in choferes:
        legajo = gw.servicio("POST", "/logistica-service/choferes",
                             {"nombre": chofer["nombre"], "apellido": chofer["apellido"]})["legajo"]
        gw.admin("POST", "/auth-service/usuarios/alta-administrativa", {
            "nombreDeUsuario": chofer["usuario"], "email": chofer["email"], "contrasenia": chofer["clave"],
            "rol": "CHOFER", "personaId": legajo})
        ids.choferes[chofer["usuario"]] = legajo
        if "clave_actor" in chofer:
            ids.actores[chofer["clave_actor"]] = legajo
    log.info("Flota: %d camiones y %d choferes", len(ids.camiones), len(ids.choferes))


def asignar_camion(gw, legajo, camion_id):
    gw.servicio("PUT", f"/logistica-service/choferes/{legajo}/camion?camionId={camion_id}")


def sembrar_insignias(gw, front_url):
    admin = Front(front_url)
    admin.entrar(gw.admin_usuario, gw.admin_clave)
    cargadas = 0
    for insignia in gw.admin("GET", "/incentivos-service/catalogo/insignias"):
        archivo = CARPETA_INSIGNIAS / archivo_de_insignia(insignia["nombre"])
        if not archivo.exists():
            log.warning("No hay imagen para la insignia «%s» (%s)", insignia["nombre"], archivo.name)
            continue
        admin.enviar(f"/admin/incentivos/insignias?editar={insignia['id']}", f"/admin/incentivos/insignias/{insignia['id']}",
                     {"nombre": insignia["nombre"], "descripcion": insignia.get("descripcion") or ""},
                     [("imagen", archivo.name, archivo.read_bytes())])
        cargadas += 1
    log.info("Insignias con imagen: %d", cargadas)


def sembrar_base(gw, front_url):
    ids = Ids()
    rng = random.Random(2026)
    sembrar_catalogo(gw, ids)
    sembrar_personas(gw, ids, rng)
    sembrar_flota(gw, ids)
    sembrar_insignias(gw, front_url)
    return ids
