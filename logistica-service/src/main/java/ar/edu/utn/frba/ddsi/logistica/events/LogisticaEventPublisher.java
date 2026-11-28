package ar.edu.utn.frba.ddsi.logistica.events;

import ar.edu.utn.frba.ddsi.common.seguridad.UsuarioAutenticado;
import ar.edu.utn.frba.ddsi.common.mensajeria.MensajeDeEvento;
import ar.edu.utn.frba.ddsi.logistica.events.dto.EntregaCanceladaEvent;
import ar.edu.utn.frba.ddsi.logistica.events.dto.EntregaDevueltaEvent;
import ar.edu.utn.frba.ddsi.logistica.events.dto.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.logistica.events.dto.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.logistica.events.dto.EntregaPlanificadaEvent;
import ar.edu.utn.frba.ddsi.logistica.events.dto.RutaIniciadaEvent;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria.ConMensajesPendientes;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria.MensajePendiente;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class LogisticaEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LogisticaEventPublisher.class);

    private final MessageConverter conversor;
    private final String rutaIniciadaRoutingKey;
    private final String entregaExitosaRoutingKey;
    private final String entregaFallidaRoutingKey;
    private final String entregaPlanificadaRoutingKey;
    private final String entregaDevueltaRoutingKey;
    private final String entregaCanceladaRoutingKey;

    public LogisticaEventPublisher(
            MessageConverter conversor,
            @Value("${donatrack.events.routing-keys.ruta-iniciada}") String rutaIniciadaRoutingKey,
            @Value("${donatrack.events.routing-keys.entrega-exitosa}") String entregaExitosaRoutingKey,
            @Value("${donatrack.events.routing-keys.entrega-fallida}") String entregaFallidaRoutingKey,
            @Value("${donatrack.events.routing-keys.entrega-planificada}") String entregaPlanificadaRoutingKey,
            @Value("${donatrack.events.routing-keys.entrega-devuelta}") String entregaDevueltaRoutingKey,
            @Value("${donatrack.events.routing-keys.entrega-cancelada:entrega.cancelada}") String entregaCanceladaRoutingKey
    ) {
        this.conversor = conversor;
        this.rutaIniciadaRoutingKey = rutaIniciadaRoutingKey;
        this.entregaExitosaRoutingKey = entregaExitosaRoutingKey;
        this.entregaFallidaRoutingKey = entregaFallidaRoutingKey;
        this.entregaPlanificadaRoutingKey = entregaPlanificadaRoutingKey;
        this.entregaDevueltaRoutingKey = entregaDevueltaRoutingKey;
        this.entregaCanceladaRoutingKey = entregaCanceladaRoutingKey;
    }

    public void encolarEntregaPlanificada(Entrega entrega) {
        this.encolar(entrega, entregaPlanificadaRoutingKey, new EntregaPlanificadaEvent(
                entrega.getId().toHexString(),
                entrega.getEntidadBeneficiariaId(),
                List.copyOf(entrega.getDonacionIds()),
                usuarioActual(),
                rolActual()));
        log.info("Evento EntregaPlanificada encolado: entregaId={}", entrega.getId());
    }

    public void encolarRutaIniciada(Ruta ruta, List<Entrega> entregas) {
        RutaIniciadaEvent event = toEvent(ruta, entregas);
        this.encolar(ruta, rutaIniciadaRoutingKey, event);
        log.info("Evento RutaIniciada encolado: rutaId={} camionId={}", event.idRuta(), event.camionId());
    }

    public void encolarEntregaExitosa(Entrega entrega, Camion camion) {
        this.encolar(entrega, entregaExitosaRoutingKey, new EntregaExitosaEvent(
                entrega.getId().toHexString(),
                entrega.getEntidadBeneficiariaId(),
                entrega.getDonacionIds(),
                camion != null ? camion.getIdCamion().toHexString() : null,
                camion != null ? camion.getPatente() : null,
                LocalDateTime.now(),
                usuarioActual(),
                rolActual()));
        log.info("Evento EntregaExitosa encolado: entregaId={}", entrega.getId());
    }

    public void encolarEntregaFallida(Entrega entrega) {
        this.encolar(entrega, entregaFallidaRoutingKey, new EntregaFallidaEvent(
                entrega.getId().toHexString(),
                entrega.getEntidadBeneficiariaId(),
                entrega.getDonacionIds(),
                entrega.getMotivoFallo(),
                LocalDateTime.now(),
                usuarioActual(),
                rolActual()));
        log.info("Evento EntregaFallida encolado: entregaId={}", entrega.getId());
    }

    public void encolarEntregaDevuelta(Entrega entrega) {
        this.encolar(entrega, entregaDevueltaRoutingKey, new EntregaDevueltaEvent(
                entrega.getId().toHexString(),
                entrega.getDonacionIds(),
                entrega.getMotivoFallo(),
                LocalDateTime.now(),
                usuarioActual(),
                rolActual()));
        log.info("Evento EntregaDevuelta encolado: entregaId={}", entrega.getId());
    }

    public void encolarEntregaCancelada(Entrega entrega) {
        this.encolar(entrega, entregaCanceladaRoutingKey, new EntregaCanceladaEvent(
                entrega.getId().toHexString(),
                List.copyOf(entrega.getDonacionIds()),
                LocalDateTime.now(),
                usuarioActual(),
                rolActual()));
        log.info("Evento EntregaCancelada encolado: entregaId={}", entrega.getId());
    }

    private static String usuarioActual() {
        return UsuarioAutenticado.actual().map(UsuarioAutenticado::nombre).orElse(null);
    }

    private static String rolActual() {
        return UsuarioAutenticado.actual().map(UsuarioAutenticado::rol).orElse(null);
    }

    private void encolar(ConMensajesPendientes documento, String routingKey, Object evento) {
        documento.encolar(new MensajePendiente(MensajeDeEvento.de(routingKey, evento, conversor), LocalDateTime.now()));
    }

    private RutaIniciadaEvent toEvent(Ruta ruta, List<Entrega> entregas) {
        List<Long> entidadesIds = new ArrayList<>();
        List<Long> donacionesIds = new ArrayList<>();
        List<RutaIniciadaEvent.EntregaEnCamino> enCamino = new ArrayList<>();

        for (Entrega entrega : entregas) {
            entidadesIds.add(entrega.getEntidadBeneficiariaId());
            if (entrega.getDonacionIds() != null) {
                donacionesIds.addAll(entrega.getDonacionIds());
            }
            enCamino.add(new RutaIniciadaEvent.EntregaEnCamino(entrega.getEntidadBeneficiariaId(),
                    entrega.getDonacionIds(), entrega.getTokenDeSeguimiento()));
        }

        return new RutaIniciadaEvent(
                ruta.getId().toHexString(),
                ruta.getCamionId() != null ? ruta.getCamionId().toHexString() : null,
                entidadesIds,
                donacionesIds,
                enCamino,
                usuarioActual(),
                rolActual()
        );
    }
}
