package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.TokenResponse;
import ar.edu.utn.frba.ddsi.front.services.AuthApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class PerfilController {
    private final AuthApiService authApiService;
    private final SesionService sesionService;

    public PerfilController(AuthApiService authApiService, SesionService sesionService) {
        this.authApiService = authApiService;
        this.sesionService = sesionService;
    }

    @GetMapping("/seleccionar-perfil")
    public String seleccionar(HttpSession sesion, Model model) {
        model.addAttribute("perfiles", sesionService.perfiles(sesion));
        model.addAttribute("rolActivo", sesionService.rolActivo(sesion));
        return "seleccionar-perfil";
    }

    @PostMapping("/cambiar-perfil")
    public String cambiar(@RequestParam String rol, HttpSession sesion, Principal principal,
                          RedirectAttributes redireccion) {
        try {
            TokenResponse tokens = authApiService.cambiarPerfil(sesionService.refreshToken(sesion), rol);
            sesionService.actualizarCuenta(sesion, principal.getName(), tokens);
        } catch (WebClientResponseException.BadRequest e) {
            Avisos.error(redireccion, "Tu cuenta no tiene ese perfil.");
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos cambiar de perfil en este momento. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/panel";
    }
}
