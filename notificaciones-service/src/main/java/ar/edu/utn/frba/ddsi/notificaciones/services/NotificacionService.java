package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionCreateRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ResumenNotificacionesResponse;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.RutaIniciadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CambioCategoriaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CargaRegistradaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonacionAsignadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteImportadoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteInactivoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.MisionCompletadaEvent;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ConteoNotificacionesResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NotificacionService {

    // tipoPersona y personaId en null: las notificaciones de todas las bandejas.
    Pagina<NotificacionResponse> buscar(String tipoPersona, Long personaId, List<String> motivos, Pageable pagina);

    ConteoNotificacionesResponse contar(String tipoPersona, Long personaId);

    ResumenNotificacionesResponse resumenDe(String tipoPersona, Long personaId, int ultimas);

    NotificacionResponse findById(Long id);

    NotificacionResponse create(NotificacionCreateRequest request);

    NotificacionResponse marcarComoLeida(Long id);

    void marcarTodasComoLeidas(String tipoPersona, Long personaId);

    void deleteById(Long id);

    void procesarDonanteInactivo(DonanteInactivoEvent evento);

    int reintentarPendientes();

    void procesarDonanteImportado(DonanteImportadoEvent evento);

    void procesarLoteRecibido(CargaRegistradaEvent evento);

    void procesarDonacionAsignada(DonacionAsignadaEvent evento, boolean esParaEntidad);

    void procesarMisionCompletada(MisionCompletadaEvent evento);

    void procesarCambioCategoria(CambioCategoriaEvent evento);

    void procesarRutaIniciada(RutaIniciadaEvent event);

    void procesarEntregaExitosa(EntregaExitosaEvent event);

    void procesarEntregaFallida(EntregaFallidaEvent event);
}
