package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.config.IngresoConGoogle;
import ar.edu.utn.frba.ddsi.front.services.CuentaDeGoogleService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CuentaDeGoogleController {
    private final CuentaDeGoogleService cuentaDeGoogle;
    private final SesionService sesionService;

    public CuentaDeGoogleController(CuentaDeGoogleService cuentaDeGoogle, SesionService sesionService) {
        this.cuentaDeGoogle = cuentaDeGoogle;
        this.sesionService = sesionService;
    }

    @PostMapping("/cuenta/google/vincular")
    public String vincular(HttpSession sesion, RedirectAttributes redireccion) {
        if (!cuentaDeGoogle.habilitado()) {
            Avisos.error(redireccion, "El ingreso con Google no está habilitado.");
            return "redirect:" + this.perfil(sesion);
        }
        cuentaDeGoogle.empezarVinculacion(sesion);
        return "redirect:/oauth2/authorization/google";
    }

    @PostMapping("/cuenta/google/desvincular")
    public String desvincular(HttpSession sesion, RedirectAttributes redireccion) {
        try {
            cuentaDeGoogle.desvincular();
            Avisos.ok(redireccion, "Desvinculamos tu cuenta de Google. Para entrar, usá tu usuario y contraseña.");
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos desvincular tu cuenta de Google. Intentá de nuevo en unos minutos.");
        }
        return "redirect:" + this.perfil(sesion);
    }

    @GetMapping(IngresoConGoogle.RESULTADO_DE_LA_VINCULACION)
    public String resultado(@RequestParam(defaultValue = "error") String estado, HttpSession sesion,
                            RedirectAttributes redireccion) {
        switch (estado) {
            case "vinculada" -> Avisos.ok(redireccion, "Vinculamos tu cuenta de Google. La próxima vez podés entrar con Google.");
            case "ocupada" -> Avisos.error(redireccion, "Esa cuenta de Google ya está vinculada a otra cuenta de DonaTrack.");
            default -> Avisos.error(redireccion, "No pudimos vincular tu cuenta de Google. Intentá de nuevo.");
        }
        return "redirect:" + this.perfil(sesion);
    }

    private String perfil(HttpSession sesion) {
        return switch (String.valueOf(sesionService.rolActivo(sesion))) {
            case "DONANTE" -> "/perfil";
            case "ENTIDAD" -> "/entidad/perfil";
            default -> "/panel";
        };
    }
}
