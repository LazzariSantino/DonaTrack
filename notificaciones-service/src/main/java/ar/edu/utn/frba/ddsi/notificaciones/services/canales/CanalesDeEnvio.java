package ar.edu.utn.frba.ddsi.notificaciones.services.canales;

import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.CanalNoDisponibleException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.DestinatarioInvalidoException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores.Notificador;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;

@Component
public class CanalesDeEnvio {
    private final CircuitBreakerRegistry circuitos;

    public CanalesDeEnvio(@Value("${donatrack.notificaciones.circuito.porcentaje-de-fallas}") float porcentajeDeFallas,
                          @Value("${donatrack.notificaciones.circuito.ventana}") int ventana,
                          @Value("${donatrack.notificaciones.circuito.minimo-de-envios}") int minimoDeEnvios,
                          @Value("${donatrack.notificaciones.circuito.abierto-durante}") Duration abiertoDurante,
                          @Value("${donatrack.notificaciones.circuito.envios-de-prueba}") int enviosDePrueba,
                          MeterRegistry metricas) {
        this.circuitos = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .failureRateThreshold(porcentajeDeFallas)
                .slidingWindowSize(ventana)
                .minimumNumberOfCalls(minimoDeEnvios)
                .waitDurationInOpenState(abiertoDurante)
                .permittedNumberOfCallsInHalfOpenState(enviosDePrueba)
                .recordExceptions(CanalNoDisponibleException.class)
                .ignoreExceptions(DestinatarioInvalidoException.class)
                .build());
        TaggedCircuitBreakerMetrics.ofCircuitBreakerRegistry(circuitos).bindTo(metricas);
    }

    public void enviar(Notificador notificador, Notificacion notificacion, MedioDeContacto destinatario) {
        try {
            this.circuito(notificador.medio()).executeRunnable(() -> {
                try {
                    notificador.notificar(notificacion, destinatario);
                } catch (RuntimeException e) {
                    if (notificador.esFallaDelDestinatario(e)) {
                        throw new DestinatarioInvalidoException(e.getMessage(), e);
                    }
                    throw new CanalNoDisponibleException(e.getMessage(), e, false);
                }
            });
        } catch (CallNotPermittedException e) {
            throw new CanalNoDisponibleException("El envío por " + notificador.medio() + " está en pausa porque viene fallando", e, true);
        }
    }

    public void alCambiarDeEstado(String medio, BiConsumer<String, CircuitBreaker.StateTransition> aviso) {
        this.circuito(medio).getEventPublisher()
                .onStateTransition(evento -> aviso.accept(medio, evento.getStateTransition()));
    }

    public Map<String, String> estados() {
        Map<String, String> estados = new TreeMap<>();
        circuitos.getAllCircuitBreakers().forEach(circuito -> estados.put(circuito.getName(), circuito.getState().name()));
        return estados;
    }

    public void reiniciar() {
        circuitos.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    private CircuitBreaker circuito(String medio) {
        return circuitos.circuitBreaker(medio.trim().toUpperCase());
    }
}
