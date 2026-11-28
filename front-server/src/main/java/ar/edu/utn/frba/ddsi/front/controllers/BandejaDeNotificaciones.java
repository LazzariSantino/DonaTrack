package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.ConteoDeNotificaciones;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.views.ChipDeBandeja;
import ar.edu.utn.frba.ddsi.front.views.Paginador;
import org.springframework.ui.Model;

final class BandejaDeNotificaciones {

    private BandejaDeNotificaciones() {
    }

    // La bandeja de una persona, página por página. Si notificaciones-service no responde,
    // la bandeja se muestra vacía en lugar de cortar la página.
    static void ponerLaDe(Model model, NotificacionesApiService api, String tipoPersona, Long personaId,
                          String tipo, int paginaDeLaUrl) {
        Pagina<NotificacionResponse> pagina;
        ConteoDeNotificaciones conteo;
        try {
            pagina = api.de(tipoPersona, personaId, NotificacionResponse.motivosDelTipo(tipo),
                    Paginador.indiceDe(paginaDeLaUrl));
            conteo = api.conteoDe(tipoPersona, personaId);
        } catch (RuntimeException e) {
            pagina = Pagina.vacia(NotificacionesApiService.POR_PAGINA);
            conteo = ConteoDeNotificaciones.VACIO;
        }
        poner(model, pagina, conteo, tipoPersona, tipo);
    }

    // La página de notificaciones ya viene filtrada por tipo desde el servicio; los chips y
    // los totales salen de los conteos, que abarcan toda la bandeja.
    static void poner(Model model, Pagina<NotificacionResponse> pagina, ConteoDeNotificaciones conteo,
                      String tipoPersona, String tipo) {
        model.addAttribute("notificaciones", pagina.contenido());
        model.addAttribute("paginador", Paginador.de(pagina));
        model.addAttribute("chips", ChipDeBandeja.de(conteo.porMotivo(), tipoPersona));
        model.addAttribute("tipoElegido", tipo);
        model.addAttribute("total", conteo.total());
        model.addAttribute("sinLeer", conteo.sinLeer());
    }
}
