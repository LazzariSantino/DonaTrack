import logging
import os
import random
import sys
import urllib.request
from pathlib import Path

from cliente import Gateway, esperar
from datos import ACTORES

log = logging.getLogger("sembrador")

CARPETA_FOTOS = Path("/demo/fotos")
ENTIDAD_TESTIGO = ACTORES["flujo2_entidad"]["razonSocial"]


def n8n_responde(url):
    try:
        urllib.request.urlopen(url.rstrip("/") + "/healthz", timeout=3)
        return True
    except Exception:
        return False


def base_con_datos(gw):
    pagina = gw.servicio("GET", "/donaciones-service/entidades?buscar=" + ENTIDAD_TESTIGO.replace(" ", "%20"))
    return any(e.get("razonSocial") == ENTIDAD_TESTIGO for e in (pagina or {}).get("contenido", []))


def sistema_listo(gw):
    try:
        gw.servicio("GET", "/donaciones-service/entidades?size=1")
        gw.servicio("GET", "/logistica-service/camiones")
        gw.admin("GET", "/incentivos-service/catalogo/insignias")
        return True
    except Exception as e:
        log.info("Esperando a que respondan los servicios: %s", e)
        return False


def main():
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(message)s", datefmt="%H:%M:%S")
    if n8n_responde(os.environ.get("N8N_URL", "http://n8n:5678")):
        sys.exit("n8n está levantado: las insignias que se ganen se publicarían en Instagram. "
                 "Usá docker/demo/sembrar.sh, que lo para mientras se siembra.")

    gw = Gateway(os.environ.get("GATEWAY_URL", "http://api-gateway:8086"), os.environ["JWT_SECRET"],
                 os.environ.get("ADMIN_USERNAME", "admin"), os.environ["ADMIN_PASSWORD"])
    front_url = os.environ.get("FRONT_URL", "http://front-server:8085")
    esperar(lambda: sistema_listo(gw), "que respondan los servicios", maximo=300, cada=5)
    if base_con_datos(gw):
        sys.exit(f"La base ya tiene datos de demo (existe «{ENTIDAD_TESTIGO}»). Para sembrar de nuevo "
                 "hay que empezar de 0: docker compose down -v y volver a levantar.")

    import base
    import flujos
    import historia
    from correccion import Correccion

    rng = random.Random(2026)
    ids = base.sembrar_base(gw, front_url)
    ciclos = historia.sembrar_historia(gw, front_url, ids, rng, CARPETA_FOTOS)
    historia.generar_rankings(gw)
    ciclos_de_flujos, ajustes = flujos.sembrar_flujos(gw, front_url, ids, rng, ciclos)
    Correccion.desde_entorno().corregir(ciclos + ciclos_de_flujos, ajustes)
    flujos.imprimir_resumen(ids)


if __name__ == "__main__":
    main()
