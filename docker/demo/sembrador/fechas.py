from datetime import datetime, time, timedelta

ESTADOS = ["EN_DEPOSITO", "ASIGNACION_REALIZADA", "LISTA_PARA_ENTREGAR", "EN_TRASLADO", "ENTREGADA"]
PARADAS_MAXIMAS = 12
MARGEN = timedelta(hours=1)


def fechas_de_ruta(cargas, rng, ahora):
    ultima = max(cargas)
    dias = rng.randint(2, 5) + (1 if ultima.time() > time(9) else 0)
    dia = ultima.date() + timedelta(days=dias)
    inicio = datetime.combine(dia, time(9))
    paso = timedelta(minutes=40)
    lista = datetime.combine(dia - timedelta(days=1), time(4))
    if inicio + paso * PARADAS_MAXIMAS < ahora - MARGEN:
        return {"dia": dia, "lista": lista, "inicio": inicio, "paso": paso}
    tramo = ahora - MARGEN - ultima
    inicio = ultima + tramo * 0.5
    return {"dia": inicio.date(), "lista": ultima + tramo * 0.3, "inicio": inicio,
            "paso": tramo * 0.4 / PARADAS_MAXIMAS}


def fechas_de_donacion(carga, ruta, orden):
    return {
        "EN_DEPOSITO": carga,
        "ASIGNACION_REALIZADA": carga + (ruta["lista"] - carga) / 2,
        "LISTA_PARA_ENTREGAR": ruta["lista"],
        "EN_TRASLADO": ruta["inicio"],
        "ENTREGADA": ruta["inicio"] + ruta["paso"] * (min(orden, PARADAS_MAXIMAS - 1) + 1),
    }
