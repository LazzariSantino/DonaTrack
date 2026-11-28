package ar.edu.utn.frba.ddsi.logistica.schedulers;

import ar.edu.utn.frba.ddsi.logistica.services.PlanificacionRutasService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PlanificacionRutasScheduler {
    private static final Logger log = LoggerFactory.getLogger(PlanificacionRutasScheduler.class);

    private final PlanificacionRutasService planificacionRutasService;
    private final boolean pollingHabilitado;

    public PlanificacionRutasScheduler(PlanificacionRutasService planificacionRutasService,
                                       @Value("${api.rutas.polling-habilitado:true}") boolean pollingHabilitado) {
        this.planificacionRutasService = planificacionRutasService;
        this.pollingHabilitado = pollingHabilitado;
    }

    // En horarios de baja carga, como pide la consigna. Se parametriza para poder correrlo a
    // mano en la defensa: API_RUTAS_CRON y API_RUTAS_CRON_ZONA.
    @Scheduled(cron = "${api.rutas.cron-planificacion}", zone = "${api.rutas.cron-zona}")
    public void planificarRutasDelDia() {
        try {
            planificacionRutasService.planificarRutasDelDia();
        } catch (Exception e) {
            log.error("Error al planificar las rutas del día", e);
        }
    }

    @Scheduled(fixedDelayString = "${api.rutas.polling-cada-ms:60000}",
            initialDelayString = "${api.rutas.polling-cada-ms:60000}")
    public void consultarPlanificacionesPendientes() {
        if (!pollingHabilitado) {
            return;
        }
        try {
            planificacionRutasService.consultarSolicitudesAbiertas();
        } catch (Exception e) {
            log.error("Error al consultar las planificaciones pendientes", e);
        }
    }

    // Las entregas que el proveedor devolvió sin asignar no esperan a la corrida del día
    // siguiente: se replanifican en la próxima vuelta.
    @Scheduled(fixedDelayString = "${api.rutas.polling-cada-ms:60000}",
            initialDelayString = "${api.rutas.polling-cada-ms:60000}")
    public void replanificarNoAsignadas() {
        try {
            planificacionRutasService.replanificarNoAsignadas();
        } catch (Exception e) {
            log.error("Error al replanificar las entregas que quedaron sin asignar", e);
        }
    }
}