import logging
from time import monotonic
from datetime import datetime, time, timedelta

import datos
import historia
from base import asignar_camion
from cliente import Front, esperar
from correccion import a_utc

log = logging.getLogger("sembrador")

DESTACADOS = 8


def _carga(gw, ids, donante_id, bienes, fecha):
    cuerpo = []
    for subcategoria, descripcion, cantidad, extra in bienes:
        bien = {"descripcion": descripcion, "subcategoriaId": ids.subcategorias[subcategoria],
                "cantidad": float(cantidad), "unidad": datos.UNIDAD.get(subcategoria, "UNIDADES")}
        bien.update(extra)
        cuerpo.append(bien)
    creadas = gw.servicio("POST", "/donaciones-service/donaciones", {
        "donanteId": donante_id, "descripcion": bienes[0][1], "bienes": cuerpo,
        "fechaDeCarga": fecha.isoformat(timespec="seconds")})
    return [{"id": d["donacionId"], "subcategoria": d["subcategoria"], "carga": fecha} for d in creadas]


def _vence(ahora, dias=180):
    return {"fechaVencimiento": (ahora + timedelta(days=dias)).date().isoformat()}


def _hace(ahora, dias, hora=11):
    return datetime.combine(ahora.date() - timedelta(days=dias), time(hora))


def _mes_atras(ahora, meses, dia=12):
    return datetime.combine(historia.inicio_de_mes(ahora.date(), meses).replace(day=dia), time(10, 30))


def historia_de_incentivos(gw, ids, ahora, fotos, rng):
    tomas = ids.actores["flujo8_donante"]
    entidad = ids.entidades[datos.ENTIDADES[20]["razonSocial"]]
    viejas = (_carga(gw, ids, tomas, [("Abrigos", "Campera de abrigo", 15, {"estadoFisico": "USADO"}),
                                      ("Cuadernos", "Cuaderno tapa dura", 12, {"estadoFisico": "NUEVO"})],
                     _mes_atras(ahora, 2))
              + _carga(gw, ids, ids.actores["flujo8_racha"], [("Calzado", "Zapatillas", 25, {"estadoFisico": "NUEVO"})],
                       _mes_atras(ahora, 3, 5)))
    cantidades = {"Abrigos": 15, "Cuadernos": 12, "Calzado": 25}
    for donacion in viejas:
        necesidad = historia.crear_necesidad(gw, entidad, donacion["subcategoria"], cantidades[donacion["subcategoria"]],
                                             ids, motivo="Pedido del mes")
        historia.asignar(gw, donacion["id"], necesidad)
    ciclos = _recorrer(gw, viejas, fotos, rng)
    inicio = monotonic()
    esperar(lambda: monotonic() - inicio > 10, "que incentivos registre las entregas", 30, 1)
    del_mes_pasado = _carga(gw, ids, tomas, [("Conservas", "Lata de arvejas", 12, _vence(ahora)),
                                             ("Mochilas", "Mochila escolar", 4, {"estadoFisico": "NUEVO"})],
                            _mes_atras(ahora, 1, 18))
    return del_mes_pasado, ciclos


def cobertura_del_flujo7(gw, ids, ahora, fotos, rng):
    entidad = ids.actores["flujo7_entidad"]
    donante = ids.actores["flujo7_donante"]
    sillas = historia.crear_necesidad(gw, entidad, "Sillas", 30, ids, motivo="Inundación en el comedor",
                                      descripcion="Sillas para el comedor")
    mesas = historia.crear_necesidad(gw, entidad, "Mesas", 2, ids, motivo="Inundación en el comedor",
                                     descripcion="Mesas para el comedor")
    fideos = historia.crear_necesidad(gw, entidad, "Fideos secos", 100, ids, tipo="RECURRENTE",
                                      descripcion="Fideos secos para el comedor", frecuencia=("Semanal", 7))
    donaciones = (_carga(gw, ids, donante, [("Sillas", "Silla de madera", 6, {"estadoFisico": "USADO"})], _hace(ahora, 6))
                  + _carga(gw, ids, donante, [("Mesas", "Mesa rectangular", 2, {"estadoFisico": "NUEVO"})], _hace(ahora, 7))
                  + _carga(gw, ids, donante, [("Fideos secos", "Paquete de fideos secos", 100, _vence(ahora, 120))],
                           _hace(ahora, 6, 15)))
    for donacion, necesidad in zip(donaciones, (sillas, mesas, fideos)):
        historia.asignar(gw, donacion["id"], necesidad)
    ciclos = _recorrer(gw, donaciones, fotos, rng)
    inicio = datetime.combine(ahora.date() - timedelta(days=3), time(9))
    for ciclo in ciclos:
        ciclo["fechas"] = {"dia": inicio.date(), "lista": inicio - timedelta(hours=5), "inicio": inicio,
                           "paso": timedelta(minutes=40)}
    ajuste = ("UPDATE donaciones_service.necesidad SET fechaInicio=%s WHERE id=%s",
              (a_utc(ahora - timedelta(days=8)), fideos))
    log.info("Flujo 7: cobertura parcial, satisfecha y recurrente en «%s»", datos.ACTORES["flujo7_entidad"]["razonSocial"])
    return ciclos, [ajuste]


def _recorrer(gw, donaciones, fotos, rng):
    historia.planificar(gw, donaciones)
    rutas = historia.rutas_planificadas(gw)
    historia.iniciar_rutas(gw, rutas)
    esperar(lambda: all(historia.estado(gw, d["id"]) == "EN_TRASLADO" for d in donaciones), "el traslado", 120, 3)
    rutas = [gw.servicio("GET", f"/logistica-service/rutas/{r['id']}") for r in rutas]
    ciclos = historia.recorrer_rutas(gw, rutas, fotos, rng)
    cargas = {d["id"]: d["carga"] for d in donaciones}
    for ciclo in ciclos:
        ciclo["cargas"] = {i: cargas[i] for e in ciclo["entregas"] for i in e["donaciones"] if i in cargas}
    esperar(lambda: all(historia.estado(gw, d["id"]) == "ENTREGADA" for d in donaciones), "las recepciones", 180, 3)
    return ciclos


def _planificar_una(gw, ids, entidad_id, donante_id, bien, ahora, motivo="Pedido de esta semana"):
    subcategoria, descripcion, cantidad, extra = bien
    necesidad = historia.crear_necesidad(gw, entidad_id, subcategoria, cantidad, ids, motivo=motivo)
    donacion = _carga(gw, ids, donante_id, [(subcategoria, descripcion, cantidad, extra)], _hace(ahora, 2))[0]
    return _planificar_donacion(gw, donacion, necesidad)


def _planificar_donacion(gw, donacion, necesidad):
    return _planificar_donaciones(gw, [(donacion, necesidad)])


def _planificar_donaciones(gw, pares):
    antes = {r["id"] for r in historia.rutas_planificadas(gw)}
    for donacion, necesidad in pares:
        historia.asignar(gw, donacion["id"], necesidad)
    historia.planificar(gw, [d for d, _ in pares])
    return next(r for r in historia.rutas_planificadas(gw) if r["id"] not in antes)


def rutas_en_vivo(gw, ids, ahora, fotos, rng, donaciones_de_tomas):
    destino_de_tomas = datos.ENTIDADES[12]["razonSocial"]
    ruta_flujo6 = _planificar_una(gw, ids, ids.actores["flujo6_entidad"], ids.actores["flujo6_donante"],
                                  ("Abrigos", "Frazada de dos plazas", 8, {"estadoFisico": "NUEVO"}), ahora)
    ruta_error3 = _planificar_una(gw, ids, ids.actores["error3_entidad"], ids.donantes[7]["id"],
                                  ("Leche en polvo", "Leche en polvo entera", 15, _vence(ahora)), ahora)
    cantidades = {"Conservas": 12, "Mochilas": 4}
    ruta_tomas = _planificar_donaciones(gw, [
        (d, historia.crear_necesidad(gw, ids.entidades[destino_de_tomas], d["subcategoria"], cantidades[d["subcategoria"]],
                                     ids, motivo="Pedido de esta semana")) for d in donaciones_de_tomas])

    asignar_camion(gw, ids.actores["flujo6_chofer"], ruta_flujo6["camionId"])
    asignar_camion(gw, ids.actores["error3_chofer"], ruta_error3["camionId"])
    asignar_camion(gw, ids.choferes["chofer.paz"], ruta_tomas["camionId"])
    ocupados = {ruta_flujo6["camionId"], ruta_error3["camionId"], ruta_tomas["camionId"]}
    libre = next(c for c in ids.camiones.values() if c not in ocupados)
    asignar_camion(gw, ids.actores["flujo5_chofer"], libre)

    historia.iniciar_rutas(gw, [ruta_error3, ruta_tomas])
    en_curso = [r for r in gw.servicio("GET", "/logistica-service/rutas") if r["estado"] == "EN_CURSO"]
    log.info("Rutas en curso para el GPS: %d. La del Flujo 6 queda planificada: la inicia flujo6.chofer en la demo",
             len(en_curso))
    return en_curso


def flujo4(gw, ids, ahora):
    donante = ids.actores["flujo4_donante"]
    historia.crear_necesidad(gw, ids.actores["flujo4_entidad_a"], "Sillas", 20, ids, motivo="Inundación en el comedor",
                             descripcion="Sillas de madera para el comedor")
    historia.crear_necesidad(gw, ids.actores["flujo4_entidad_b"], "Sillas", 40, ids, motivo="Se abre un aula más",
                             descripcion="Sillas para el aula nueva")
    _carga(gw, ids, donante, [("Sillas", "Silla de madera", 10, {"estadoFisico": "USADO"})], _hace(ahora, 1, 10))
    _carga(gw, ids, donante, [("Sillas", "Silla plástica", 6, {"estadoFisico": "NUEVO"})], _hace(ahora, 1, 12))


def flujo5(gw, ids, ahora):
    necesidad = historia.crear_necesidad(gw, ids.actores["flujo5_entidad"], "Abrigos", 10, ids,
                                         motivo="Ola de frío", descripcion="Frazadas para el invierno")
    donacion = _carga(gw, ids, ids.actores["flujo5_donante"],
                      [("Abrigos", "Frazada de dos plazas", 10, {"estadoFisico": "NUEVO"})], _hace(ahora, 1, 16))[0]
    historia.asignar(gw, donacion["id"], necesidad)


def base_viva(gw, ids, ahora, rng):
    entidades = [e["razonSocial"] for e in datos.ENTIDADES]
    for i, subcategoria in enumerate(["Fideos secos", "Leche en polvo", "Pañales", "Jabón", "Arroz", "Conservas"]):
        historia.crear_necesidad(gw, ids.entidades[entidades[(i * 7) % 40]], subcategoria, rng.choice([50, 80, 120]), ids,
                                 tipo="RECURRENTE", descripcion=f"{subcategoria} para todo el mes",
                                 frecuencia=("Mensual", 30))
    for i, subcategoria in enumerate(["Abrigos", "Calzado", "Cuadernos", "Mochilas", "Camas", "Estufas", "Heladeras"]):
        historia.crear_necesidad(gw, ids.entidades[entidades[(i * 5 + 3) % 40]], subcategoria,
                                 historia.cantidad_para(subcategoria, rng) * 2, ids,
                                 motivo=rng.choice(["Se acerca el invierno", "Abrimos un turno nuevo"]))
    for i in range(12):
        donante = ids.donantes[(i * 11) % len(ids.donantes)]["id"]
        subcategoria = rng.choice(["Abrigos", "Calzado", "Cuadernos", "Fideos secos", "Jabón", "Ventiladores"])
        historia.cargar(gw, ids, donante, [subcategoria], ahora - timedelta(hours=rng.randint(2, 140)), rng, ahora)
    log.info("Base viva: necesidades abiertas y 12 donaciones en el depósito")


def portada(gw, front_url, ciclos):
    admin = Front(front_url)
    admin.entrar(gw.admin_usuario, gw.admin_clave)
    vistas = set()
    subcategorias = set()
    destacadas = 0
    for ciclo in reversed(ciclos):
        for entrega in ciclo["entregas"]:
            detalle = gw.servicio("GET", f"/logistica-service/entregas/{entrega['id']}")
            if detalle["estado"] != "ENTREGADA" or not detalle["fotos"] or detalle["entidadBeneficiariaId"] in vistas:
                continue
            donacion = detalle["donacionIds"][0]
            subcategoria = gw.servicio("GET", f"/donaciones-service/donaciones/{donacion}")["subcategoria"]
            if subcategoria in subcategorias:
                continue
            admin.enviar("/admin/portada", "/admin/portada/destacar",
                         {"donacionId": str(donacion), "foto": detalle["fotos"][0]["url"]})
            vistas.add(detalle["entidadBeneficiariaId"])
            subcategorias.add(subcategoria)
            destacadas += 1
            if destacadas == DESTACADOS:
                log.info("Portada: %d entregas destacadas", destacadas)
                return
    log.info("Portada: %d entregas destacadas", destacadas)


def sembrar_flujos(gw, front_url, ids, rng, ciclos_de_la_historia):
    ahora = datetime.now()
    donaciones_de_tomas, ciclos_de_incentivos = historia_de_incentivos(gw, ids, ahora, ids.fotos, rng)
    ciclos, ajustes = cobertura_del_flujo7(gw, ids, ahora, ids.fotos, rng)
    ciclos += ciclos_de_incentivos
    rutas_en_vivo(gw, ids, ahora, ids.fotos, rng, donaciones_de_tomas)
    flujo4(gw, ids, ahora)
    flujo5(gw, ids, ahora)
    base_viva(gw, ids, ahora, rng)
    portada(gw, front_url, ciclos_de_la_historia)
    return ciclos, ajustes


def imprimir_resumen(ids):
    filas = [("Admin", "(ADMIN_USERNAME del .env)", "(ADMIN_PASSWORD del .env)")]
    for clave, actor in datos.ACTORES.items():
        filas.append((clave, actor["usuario"], actor["clave"]))
    filas += [(f"Chofer {c['nombre']} {c['apellido']}", c["usuario"], c["clave"]) for c in datos.CHOFERES]
    filas.append(("Entidad que recibe la donación del Flujo 8", datos.ENTIDADES[12]["usuario"], datos.CLAVE_DEMO))
    filas.append(("Cualquier entidad del mapa", "(su usuario, p. ej. " + datos.ENTIDADES[0]["usuario"] + ")",
                  datos.CLAVE_DEMO))
    ancho = max(len(f[0]) for f in filas)
    print("\nUsuarios de demo:")
    for rol, usuario, clave in filas:
        print(f"  {rol.ljust(ancho)}  {usuario}  /  {clave}")
