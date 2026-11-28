package ar.edu.utn.frba.ddsi.front.controllers;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.support.RequestContextUtils;

@Controller
public class ErrorPageController implements ErrorController {

    @RequestMapping("/error")
    public String error(HttpServletRequest request, Model model) {
        Object codigo = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int estado = codigo == null ? 500 : Integer.parseInt(codigo.toString());
        Object ruta = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        if (estado == 413 && ruta != null && ruta.toString().startsWith("/admin/importar")) {
            FlashMap aviso = RequestContextUtils.getOutputFlashMap(request);
            aviso.put("mensaje", AdminPadronController.ARCHIVO_DEMASIADO_GRANDE);
            aviso.put("tipoMensaje", Avisos.Tipo.ERROR);
            return "redirect:/admin/importar";
        }

        model.addAttribute("titulo", estado == 404 ? "No encontrado — DonaTrack" : "Algo salió mal — DonaTrack");
        model.addAttribute("icono", estado == 404 ? "buscar" : "alerta");
        model.addAttribute("encabezado", estado == 404
                ? "Esta página no existe"
                : "Algo salió mal de nuestro lado");
        model.addAttribute("detalle", estado == 404
                ? "Puede que el enlace esté viejo o que la sección haya cambiado de lugar."
                : "Ya quedó registrado. Probá de nuevo en unos minutos.");
        return "aviso";
    }
}
