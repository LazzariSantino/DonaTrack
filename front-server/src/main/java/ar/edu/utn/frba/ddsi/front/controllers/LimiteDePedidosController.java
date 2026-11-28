package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.config.LimiteDePedidosFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

// Pantalla que muestra LimiteDePedidosFilter cuando alguien hace demasiados pedidos seguidos.
@Controller
public class LimiteDePedidosController {

    @RequestMapping(LimiteDePedidosFilter.VISTA)
    public String demasiadosPedidos(HttpServletRequest request, HttpServletResponse response, Model model) {
        Object segundos = request.getAttribute(LimiteDePedidosFilter.SEGUNDOS);
        if (segundos == null) {
            // Sólo se llega desde el filtro: entrar a mano no tiene sentido.
            return "redirect:/";
        }
        response.setStatus(429);
        model.addAttribute("titulo", "Demasiados intentos — DonaTrack");
        model.addAttribute("icono", "alerta");
        model.addAttribute("encabezado", "Hiciste muchos intentos seguidos");
        model.addAttribute("detalle", "Por seguridad frenamos los pedidos desde tu conexión por un momento. "
                + "Probá de nuevo en " + segundos + " segundos.");
        return "aviso";
    }
}
