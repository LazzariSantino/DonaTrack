package ar.edu.utn.frba.ddsi.front.controllers;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Controller
public class LoginController {

    private final ObjectProvider<ClientRegistrationRepository> registrosOAuth;

    public LoginController(ObjectProvider<ClientRegistrationRepository> registrosOAuth) {
        this.registrosOAuth = registrosOAuth;
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("titulo", "Iniciar sesión — DonaTrack");
        model.addAttribute("conGoogle", registrosOAuth.getIfAvailable() != null);
        return "login";
    }

    @RequestMapping("/403")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accesoDenegado(Model model) {
        model.addAttribute("titulo", "Sin permiso — DonaTrack");
        model.addAttribute("icono", "candado");
        model.addAttribute("encabezado", "No tenés permiso para ver esta página");
        model.addAttribute("detalle", "El perfil con el que estás trabajando no habilita esta sección. "
                + "Si tenés otro perfil, podés cambiarlo desde el menú de arriba.");
        return "aviso";
    }
}
