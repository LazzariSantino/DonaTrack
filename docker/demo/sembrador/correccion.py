import logging
import os
import random
from datetime import datetime, time, timezone

from fechas import fechas_de_donacion, fechas_de_ruta

log = logging.getLogger("sembrador")


def a_utc(local):
    return local.astimezone(timezone.utc).replace(tzinfo=None)


def dia_en_mongo(dia):
    return datetime.combine(dia, time(0))


class Correccion:
    def __init__(self, mysql, mongo):
        self.mysql = mysql
        self.mongo = mongo

    @classmethod
    def desde_entorno(cls):
        import pymongo
        import pymysql
        mysql = pymysql.connect(host=os.environ.get("MYSQL_HOST", "mysql"), user="username",
                                password=os.environ["MYSQL_PASSWORD"], autocommit=False, charset="utf8mb4")
        mongo = pymongo.MongoClient(os.environ["MONGODB_URI"])["logistica"]
        return cls(mysql, mongo)

    def corregir(self, ciclos, ajustes=(), rng=None, ahora=None):
        rng = rng or random.Random(11)
        ahora = ahora or datetime.now()
        with self.mysql.cursor() as cursor:
            for ciclo in ciclos:
                if not ciclo["cargas"]:
                    continue
                ruta = ciclo.get("fechas") or fechas_de_ruta(list(ciclo["cargas"].values()), rng, ahora)
                self._ruta_en_mongo(ciclo["ruta"], ruta)
                for entrega in ciclo["entregas"]:
                    fechas_entrega = None
                    for donacion in entrega["donaciones"]:
                        carga = ciclo["cargas"].get(donacion)
                        if carga is None:
                            continue
                        fechas_entrega = fechas_de_donacion(carga, ruta, entrega["orden"])
                        self._donacion_en_mysql(cursor, donacion, fechas_entrega)
                    if fechas_entrega:
                        self._entrega_en_mongo(entrega["id"], fechas_entrega)
            cursor.execute("""
                UPDATE donaciones_service.estadoDonacion e
                  JOIN (SELECT MIN(e2.id) AS id, MAX(c.fechaDeCarga) AS carga
                          FROM donaciones_service.estadoDonacion e2
                          JOIN donaciones_service.bienDonado b ON b.donacion_id = e2.donacion_id
                          JOIN donaciones_service.cargaDonacion c ON c.id = b.cargaDonacion_id
                         WHERE e2.estado = 'EN_DEPOSITO'
                         GROUP BY e2.donacion_id) primero ON primero.id = e.id
                   SET e.fecha = primero.carga
                 WHERE e.fecha > primero.carga""")
            for consulta, parametros in ajustes:
                cursor.execute(consulta, parametros)
            self._solicitudes_en_mongo(ahora)
            self._incentivos(cursor)
        self.mysql.commit()
        log.info("Fechas corregidas en %d rutas", len(ciclos))

    def _donacion_en_mysql(self, cursor, donacion, fechas):
        cursor.execute("SELECT id, estado FROM donaciones_service.estadoDonacion WHERE donacion_id=%s ORDER BY id",
                       (donacion,))
        for fila_id, estado in cursor.fetchall():
            fecha = fechas.get(estado, fechas["ENTREGADA"])
            cursor.execute("UPDATE donaciones_service.estadoDonacion SET fecha=%s WHERE id=%s", (a_utc(fecha), fila_id))
        cursor.execute("UPDATE donaciones_service.asignacion SET fechaDeAsignacion=%s WHERE donacion_id=%s",
                       (a_utc(fechas["ASIGNACION_REALIZADA"]), donacion))

    def _ruta_en_mongo(self, ruta_id, ruta):
        from bson import ObjectId
        self.mongo.rutas.update_one({"_id": ObjectId(ruta_id)},
                                    {"$set": {"fecha": dia_en_mongo(ruta["dia"]), "fechaInicio": ruta["inicio"]}})

    def _entrega_en_mongo(self, entrega_id, fechas):
        from bson import ObjectId
        entrega = self.mongo.entregas.find_one({"_id": ObjectId(entrega_id)})
        if not entrega:
            return
        por_estado = {"PENDIENTE": fechas["LISTA_PARA_ENTREGAR"], "PLANIFICADA": fechas["LISTA_PARA_ENTREGAR"],
                      "EN_TRASLADO": fechas["EN_TRASLADO"]}
        historial = [dict(r, timestamp=por_estado.get(r.get("estado"), fechas["ENTREGADA"]))
                     for r in entrega.get("historialEstados", [])]
        fotos = [dict(f, fechaSubida=fechas["ENTREGADA"]) for f in entrega.get("fotos", [])]
        self.mongo.entregas.update_one({"_id": entrega["_id"]},
                                       {"$set": {"historialEstados": historial, "fotos": fotos}})

    def _solicitudes_en_mongo(self, ahora):
        self.mongo.rutas.update_many({"$or": [{"estado": {"$in": ["EN_CURSO", "PLANIFICADA"]}},
                                              {"fecha": {"$gt": dia_en_mongo(ahora.date())}}]},
                                     {"$set": {"fecha": dia_en_mongo(ahora.date())}})
        self.mongo.solicitudes_planificacion.update_many(
            {}, {"$set": {"fechaPlanificada": dia_en_mongo(ahora.date().replace(day=1))}})

    def _incentivos(self, cursor):
        cursor.execute("""
            SELECT mc.id, mc.donante_id, mc.insignia_id
              FROM incentivos_service.misionCompletada mc ORDER BY mc.donante_id, mc.id""")
        misiones = cursor.fetchall()
        cursor.execute("""
            SELECT a.donante_id, a.anioYMes, a.misionesCompletadas, MAX(c.fechaCarga)
              FROM incentivos_service.analiticaMensual a
              LEFT JOIN incentivos_service.cargaDonacion c ON c.analiticaMensual_id = a.id
             WHERE a.misionesCompletadas > 0
             GROUP BY a.id, a.donante_id, a.anioYMes, a.misionesCompletadas
             ORDER BY a.donante_id, a.anioYMes""")
        fechas = {}
        for donante, _, cantidad, ultima in cursor.fetchall():
            fechas.setdefault(donante, []).extend([ultima] * cantidad)
        for donante_id, filas in _agrupar(misiones).items():
            disponibles = fechas.get(donante_id, [])
            for (mision_id, insignia_id), fecha in zip(filas, disponibles):
                if fecha is None:
                    continue
                cursor.execute("UPDATE incentivos_service.misionCompletada SET fechaCompletada=%s WHERE id=%s",
                               (fecha, mision_id))
                if insignia_id:
                    cursor.execute("UPDATE incentivos_service.donanteInsignia SET obtenidaEn=%s "
                                   "WHERE donante_id=%s AND insignia_id=%s", (fecha, donante_id, insignia_id))


def _agrupar(misiones):
    grupos = {}
    for mision_id, donante_id, insignia_id in misiones:
        grupos.setdefault(donante_id, []).append((mision_id, insignia_id))
    return grupos
