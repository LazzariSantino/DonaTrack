package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.PerfilDeSesion;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@PreAuthorize("hasAnyRole('DONANTE', 'ENTIDAD', 'ADMIN')")
public class NotificacionesController {
    private final SesionService sesionService;
    private final NotificacionesApiService notificacionesApi;

    public NotificacionesController(SesionService sesionService, NotificacionesApiService notificacionesApi) {
        this.sesionService = sesionService;
        this.notificacionesApi = notificacionesApi;
    }

    @PostMapping("/notificaciones/leidas")
    public String marcarTodasComoLeidas(HttpSession sesion, RedirectAttributes redireccion) {
        try {
            String rol = sesionService.rolActivo(sesion);
            notificacionesApi.marcarTodasComoLeidas(rol, notificacionesApi.personaDeLaBandeja(rol, sesionService.personaIdActiva(sesion)));
            Avisos.ok(redireccion, "Marcamos todas como leídas.");
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos marcarlas como leídas. Intentá de nuevo en unos minutos.");
        }
        return "redirect:" + sesionService.perfilActivo(sesion).map(PerfilDeSesion::notificaciones).orElse("/panel");
    }

    @PostMapping("/notificaciones/{id}/leida")
    public ResponseEntity<Void> marcarComoLeida(@PathVariable Long id, HttpSession sesion) {
        NotificacionResponse notificacion = notificacionesApi.notificacion(id);
        String rol = sesionService.rolActivo(sesion);
        if (!notificacion.esDe(rol, notificacionesApi.personaDeLaBandeja(rol, sesionService.personaIdActiva(sesion)))) {
            return ResponseEntity.notFound().build();
        }
        notificacionesApi.marcarComoLeida(id);
        return ResponseEntity.noContent().build();
    }
}
