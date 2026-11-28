package ar.edu.utn.frba.ddsi.front.views;

import org.springframework.stereotype.Component;

@Component("menuLateral")
public class MenuLateral {

    public String actual(String activo, String seccion) {
        return seccion.equals(activo) ? "page" : null;
    }
}
