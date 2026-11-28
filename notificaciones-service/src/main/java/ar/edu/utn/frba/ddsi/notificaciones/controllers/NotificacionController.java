package ar.edu.utn.frba.ddsi.notificaciones.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ConteoNotificacionesResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionCreateRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ResumenNotificacionesResponse;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notificaciones-service/notificaciones")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class NotificacionController {

    private final NotificacionService service;

    public NotificacionController(NotificacionService service) {
        this.service = service;
    }

    // Paginado (?page=0&size=20), de la más nueva a la más vieja. Sin tipoPersona ni
    // personaId, las de todas las bandejas.
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosNotificaciones.esSuBandeja(#tipoPersona, #personaId)")
    public Pagina<NotificacionResponse> buscar(@RequestParam(required = false) String tipoPersona,
                                               @RequestParam(required = false) Long personaId,
                                               @RequestParam(required = false) List<String> motivo,
                                               @PageableDefault(size = 20) Pageable pagina) {
        Pageable masNuevasPrimero = PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(),
                Sort.by(Sort.Direction.DESC, "id"));
        return service.buscar(tipoPersona, personaId, motivo, masNuevasPrimero);
    }

    @GetMapping("/conteos")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosNotificaciones.esSuBandeja(#tipoPersona, #personaId)")
    public ConteoNotificacionesResponse conteos(@RequestParam(required = false) String tipoPersona,
                                                @RequestParam(required = false) Long personaId) {
        return service.contar(tipoPersona, personaId);
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosNotificaciones.esSuBandeja(#tipoPersona, #personaId)")
    public ResumenNotificacionesResponse resumen(@RequestParam String tipoPersona,
                                                 @RequestParam Long personaId,
                                                 @RequestParam(defaultValue = "5") int ultimas) {
        return service.resumenDe(tipoPersona, personaId, ultimas);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosNotificaciones.esDestinatario(#id)")
    public NotificacionResponse getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificacionResponse create(@RequestBody NotificacionCreateRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/leida")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosNotificaciones.esDestinatario(#id)")
    public NotificacionResponse marcarComoLeida(@PathVariable Long id) {
        return service.marcarComoLeida(id);
    }

    @PostMapping("/leidas")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosNotificaciones.esSuBandeja(#tipoPersona, #personaId)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarTodasComoLeidas(@RequestParam String tipoPersona, @RequestParam Long personaId) {
        service.marcarTodasComoLeidas(tipoPersona, personaId);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteById(id);
    }
}