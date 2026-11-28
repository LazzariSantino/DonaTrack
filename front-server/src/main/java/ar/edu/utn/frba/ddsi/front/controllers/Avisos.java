package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

final class Avisos {
    static final String EN_SEGUNDO_PLANO = "Los avisos a las personas involucradas y los puntos de incentivos se "
            + "procesan en segundo plano: si algún servicio está demorado, se completan solos cuando vuelva.";
    static final String NO_DISPONIBLE = "Esta acción no se puede realizar en este momento. Intentá de nuevo en unos minutos.";

    private Avisos() {
    }

    enum Tipo {
        OK("flash-ok", "status", false),
        ERROR("flash-error", "alert", true),
        NO_DISPONIBLE("flash-no-disponible", "alert", true);

        private final String clase;
        private final String rol;
        private final boolean esError;

        Tipo(String clase, String rol, boolean esError) {
            this.clase = clase;
            this.rol = rol;
            this.esError = esError;
        }

        public String clase() {
            return clase;
        }

        public String rol() {
            return rol;
        }

        public boolean esError() {
            return esError;
        }

        public boolean sePuedeReintentar() {
            return this == NO_DISPONIBLE;
        }
    }

    static void ok(RedirectAttributes redireccion, String mensaje) {
        redireccion.addFlashAttribute("mensaje", mensaje);
        redireccion.addFlashAttribute("tipoMensaje", Tipo.OK);
    }

    static void error(RedirectAttributes redireccion, String mensaje) {
        if (ServicioNoDisponibleException.ocurrioEnEstePedido()) {
            noDisponible(redireccion);
            return;
        }
        redireccion.addFlashAttribute("mensaje", mensaje);
        redireccion.addFlashAttribute("tipoMensaje", Tipo.ERROR);
    }

    static void noDisponible(RedirectAttributes redireccion) {
        redireccion.addFlashAttribute("mensaje", NO_DISPONIBLE);
        redireccion.addFlashAttribute("tipoMensaje", Tipo.NO_DISPONIBLE);
    }
}
