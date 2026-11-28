package ar.edu.utn.frba.ddsi.incentivos.events;

import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeSalida;
import ar.edu.utn.frba.ddsi.incentivos.events.dto.CambioCategoriaEvent;
import ar.edu.utn.frba.ddsi.incentivos.events.dto.MisionCompletadaEvent;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mensajeria.MensajeSalienteDeIncentivos;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.MisionCompletada;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;


@Component
public class IncentivosEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(IncentivosEventPublisher.class);

    private final BandejaDeSalida<MensajeSalienteDeIncentivos> bandejaDeSalida;
    private final String routingKeyMision;
    private final String routingKeyCategoria;
    private final MeterRegistry metricas;

    public IncentivosEventPublisher(
            BandejaDeSalida<MensajeSalienteDeIncentivos> bandejaDeSalida,
            @Value("${donatrack.events.routing-keys.mision-completada}") String routingKeyMision,
            @Value("${donatrack.events.routing-keys.cambio-categoria}") String routingKeyCategoria,
            MeterRegistry metricas
    ) {
        this.bandejaDeSalida = bandejaDeSalida;
        this.routingKeyMision = routingKeyMision;
        this.routingKeyCategoria = routingKeyCategoria;
        this.metricas = metricas;
    }

    public void publicarMisionCompletada(Donante donante, MisionCompletada mc, String medio, String contacto) {
        Mision mision = mc.getMision();
        Insignia insignia = mc.getInsignia();
        metricas.counter("donatrack.incentivos.misiones-completadas").increment();
        MisionCompletadaEvent event = new MisionCompletadaEvent(
                donante.getIdExterno(),
                medio,
                contacto,
                mision.getId(),
                mision.getNombre(),
                mision.getDescripcion(),
                insignia != null ? insignia.getId() : null,
                insignia != null ? insignia.getNombre() : null,
                insignia != null ? insignia.getDescripcion() : null,
                insignia != null ? insignia.getImagen() : null,
                mc.getFechaCompletada()
        );

        bandejaDeSalida.guardar(routingKeyMision, event);
        log.info("Evento MisionCompletada guardado en la bandeja de salida: donanteId={}, misionId={}", donante.getIdExterno(), mision.getId());
    }

    public void publicarCambioCategoria(Donante donante, CategoriaDonante anterior, CategoriaDonante nueva, String medio, String contacto) {
        metricas.counter("donatrack.incentivos.cambios-de-categoria",
                "categoria", nueva != null ? nueva.getNombre() : "NINGUNA").increment();
        CambioCategoriaEvent event = new CambioCategoriaEvent(
                donante.getIdExterno(),
                medio,
                contacto,
                anterior != null ? anterior.getNombre() : "NINGUNA",
                nueva != null ? nueva.getNombre() : "NINGUNA",
                LocalDateTime.now()
        );

        bandejaDeSalida.guardar(routingKeyCategoria, event);
        log.info("Evento CategoriaCambiada guardado en la bandeja de salida: donanteId={}, de {} a {}", donante.getIdExterno(), event.nombreCategoriaAnterior(), event.nombreCategoriaNueva());
    }
}