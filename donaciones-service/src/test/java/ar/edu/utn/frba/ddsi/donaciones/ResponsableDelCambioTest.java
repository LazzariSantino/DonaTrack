package ar.edu.utn.frba.ddsi.donaciones;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.ResponsableDelCambio;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResponsableDelCambioTest {

    private static final ResponsableDelCambio ADMIN = new ResponsableDelCambio("admin.prueba", "ADMIN");

    @Test
    void fueraDeUnContextoElResponsableEsElSistema() {
        assertEquals(ResponsableDelCambio.SISTEMA, ResponsableDelCambio.actual());
    }

    @Test
    void alCerrarElContextoVuelveElAnterior() {
        try (ResponsableDelCambio.Contexto afuera = ResponsableDelCambio.mientras(ADMIN)) {
            try (ResponsableDelCambio.Contexto adentro = ResponsableDelCambio.mientras(new ResponsableDelCambio("chofer", "CHOFER"))) {
                assertEquals("CHOFER", ResponsableDelCambio.actual().rol());
            }
            assertEquals(ADMIN, ResponsableDelCambio.actual());
        }
        assertEquals(ResponsableDelCambio.SISTEMA, ResponsableDelCambio.actual());
    }

    @Test
    void unaTareaEnOtroHiloConservaAQuienLaPidio() {
        AtomicReference<ResponsableDelCambio> enElOtroHilo = new AtomicReference<>();
        Runnable tarea;
        try (ResponsableDelCambio.Contexto ignorado = ResponsableDelCambio.mientras(ADMIN)) {
            tarea = ResponsableDelCambio.propagado(() -> enElOtroHilo.set(ResponsableDelCambio.actual()));
        }

        CompletableFuture.runAsync(tarea).join();

        assertEquals(ADMIN, enElOtroHilo.get());
    }
}
