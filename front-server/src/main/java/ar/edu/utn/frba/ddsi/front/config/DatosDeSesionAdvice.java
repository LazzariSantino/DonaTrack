package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.front.dto.notificacion.ResumenNotificacionesResponse;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.PerfilesService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.PerfilDeSesion;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class DatosDeSesionAdvice {
    private static final int NOVEDADES_EN_EL_DESPLEGABLE = 3;

    private final SesionService sesionService;
    private final PerfilesService perfilesService;
    private final NotificacionesApiService notificacionesApi;

    public DatosDeSesionAdvice(SesionService sesionService,
                               PerfilesService perfilesService,
                               NotificacionesApiService notificacionesApi) {
        this.sesionService = sesionService;
        this.perfilesService = perfilesService;
        this.notificacionesApi = notificacionesApi;
    }

    @ModelAttribute
    public void datosDeSesion(HttpSession sesion, Model model) {
        String rol = sesionService.rolActivo(sesion);
        if (rol == null) {
            return;
        }

        List<PerfilDeSesion> perfiles = sesionService.perfilesDescriptos(sesion);
        if (perfiles.isEmpty()) {
            perfiles = perfilesService.describir(sesionService.perfiles(sesion));
            sesionService.guardarPerfilesDescriptos(sesion, perfiles);
        }
        model.addAttribute("perfilesDeLaCuenta", perfiles);
        model.addAttribute("tieneVariosPerfiles", perfiles.size() > 1);
        model.addAttribute("puedeSumarPerfil", !sesionService.rolesParaSumar(sesion).isEmpty());
        model.addAttribute("rolActivo", rol);
        model.addAttribute("personaIdActiva", sesionService.personaIdActiva(sesion));
        sesionService.perfilActivo(sesion).ifPresent(p -> model.addAttribute("perfilActivo", p));

        ResumenNotificacionesResponse resumen = this.resumenDeNotificaciones(rol,
                notificacionesApi.personaDeLaBandeja(rol, sesionService.personaIdActiva(sesion)));
        model.addAttribute("novedades", resumen.ultimas());
        model.addAttribute("notificacionesSinLeer", resumen.noLeidas());
    }

    private ResumenNotificacionesResponse resumenDeNotificaciones(String rol, Long personaId) {
        if (personaId == null || !notificacionesApi.tieneBandeja(rol)) {
            return ResumenNotificacionesResponse.VACIO;
        }
        try {
            return notificacionesApi.resumenDe(rol, personaId, NOVEDADES_EN_EL_DESPLEGABLE);
        } catch (RuntimeException e) {
            return ResumenNotificacionesResponse.VACIO;
        }
    }
}
