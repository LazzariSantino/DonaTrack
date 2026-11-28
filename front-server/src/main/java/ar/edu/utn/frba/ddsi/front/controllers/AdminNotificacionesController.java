package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.ConteoDeNotificaciones;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.views.Paginador;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/notificaciones")
@PreAuthorize("hasRole('ADMIN')")
public class AdminNotificacionesController {
    private static final String VISTA_TODAS = "todas";
    private static final String ADMIN = "ADMIN";

    private final NotificacionesApiService notificacionesApi;
    private final DonacionesApiService donacionesApi;

    public AdminNotificacionesController(NotificacionesApiService notificacionesApi,
                                         DonacionesApiService donacionesApi) {
        this.notificacionesApi = notificacionesApi;
        this.donacionesApi = donacionesApi;
    }

    @GetMapping
    public String notificaciones(@RequestParam(required = false) String tipo,
                                 @RequestParam(required = false) String vista,
                                 @RequestParam(defaultValue = "1") int pagina, Model model) {
        boolean todas = VISTA_TODAS.equals(vista);
        List<String> motivos = NotificacionResponse.motivosDelTipo(tipo);
        ConteoDeNotificaciones propias = this.conteoONada(false);
        ConteoDeNotificaciones deTodos = this.conteoONada(true);
        Pagina<NotificacionResponse> pedida = this.paginaONada(todas, motivos, Paginador.indiceDe(pagina));

        model.addAttribute("titulo", "Notificaciones — DonaTrack");
        model.addAttribute("vistaTodas", todas);
        model.addAttribute("cuantasPropias", propias.total());
        model.addAttribute("cuantasEnTotal", deTodos.total());
        BandejaDeNotificaciones.poner(model, pedida, todas ? deTodos : propias, ADMIN, tipo);
        model.addAttribute("destinatarios", todas ? this.destinatariosDe(pedida.contenido()) : null);
        return "admin-notificaciones";
    }

    // Avisa ya a los donantes con más de 20 días sin donar, sin esperar al cron de la madrugada.
    @PostMapping("/inactividad")
    public String avisarDonantesInactivos(RedirectAttributes redireccion) {
        try {
            Avisos.ok(redireccion, donacionesApi.avisarDonantesInactivos().mensaje());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos revisar la inactividad de los donantes. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/notificaciones";
    }

    // Sólo los nombres de quienes aparecen en la página, no los de todos los donantes y entidades.
    private Map<String, String> destinatariosDe(List<NotificacionResponse> notificaciones) {
        Map<String, String> nombres = new HashMap<>();
        nombres.put("ADMIN:" + NotificacionesApiService.ADMINISTRACION, "Administración");
        for (NotificacionResponse noti : notificaciones) {
            if (noti.personaId() == null || nombres.containsKey(noti.claveDelDestinatario())) {
                continue;
            }
            try {
                if ("DONANTE".equalsIgnoreCase(noti.tipoPersona())) {
                    nombres.put(noti.claveDelDestinatario(), donacionesApi.donante(noti.personaId()).nombreVisible());
                } else if ("ENTIDAD".equalsIgnoreCase(noti.tipoPersona())) {
                    nombres.put(noti.claveDelDestinatario(), donacionesApi.entidad(noti.personaId()).razonSocial());
                }
            } catch (RuntimeException e) {
            }
        }
        return nombres;
    }

    private ConteoDeNotificaciones conteoONada(boolean deTodos) {
        try {
            return deTodos ? notificacionesApi.conteoDeTodas()
                    : notificacionesApi.conteoDe(ADMIN, NotificacionesApiService.ADMINISTRACION);
        } catch (RuntimeException e) {
            return ConteoDeNotificaciones.VACIO;
        }
    }

    private Pagina<NotificacionResponse> paginaONada(boolean deTodos, List<String> motivos, int pagina) {
        try {
            return deTodos ? notificacionesApi.todas(motivos, pagina)
                    : notificacionesApi.de(ADMIN, NotificacionesApiService.ADMINISTRACION, motivos, pagina);
        } catch (RuntimeException e) {
            return Pagina.vacia(NotificacionesApiService.POR_PAGINA);
        }
    }
}
