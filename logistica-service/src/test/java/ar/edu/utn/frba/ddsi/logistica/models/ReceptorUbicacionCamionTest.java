package ar.edu.utn.frba.ddsi.logistica.models;

import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.ReceptorUbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ubicacion;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReceptorUbicacionCamionTest {

    private final ReceptorUbicacionCamion receptor = new ReceptorUbicacionCamion();
    private final Camion camion = new Camion("AB123CD", "Ford", "Cargo", 20.0, 3.0, 5000.0);

    @Test
    void unaPosicionValidaMueveAlCamion() {
        LocalDateTime ahora = LocalDateTime.now();
        receptor.recibirUbicacion(camion, new Ubicacion(-34.6, -58.4, 35.0, ahora));

        assertEquals(-34.6, camion.getUbicacionActual().getLatitud());
        assertEquals(ahora, camion.getUbicacionActual().getTimestamp());
    }

    @Test
    void rechazaPosicionesSinCoordenadasOSinMomento() {
        assertThrows(IllegalArgumentException.class,
                () -> receptor.recibirUbicacion(camion, new Ubicacion(null, -58.4, 10.0, LocalDateTime.now())));
        assertThrows(IllegalArgumentException.class,
                () -> receptor.recibirUbicacion(camion, new Ubicacion(-34.6, null, 10.0, LocalDateTime.now())));
        assertThrows(IllegalArgumentException.class,
                () -> receptor.recibirUbicacion(camion, new Ubicacion(-34.6, -58.4, 10.0, null)));
        assertNull(camion.getUbicacionActual());
    }

    @Test
    void rechazaCoordenadasFueraDeRangoVelocidadNegativaYMomentosFuturos() {
        assertThrows(IllegalArgumentException.class,
                () -> receptor.recibirUbicacion(camion, new Ubicacion(-91.0, -58.4, 10.0, LocalDateTime.now())));
        assertThrows(IllegalArgumentException.class,
                () -> receptor.recibirUbicacion(camion, new Ubicacion(-34.6, 181.0, 10.0, LocalDateTime.now())));
        assertThrows(IllegalArgumentException.class,
                () -> receptor.recibirUbicacion(camion, new Ubicacion(-34.6, -58.4, -1.0, LocalDateTime.now())));
        assertThrows(IllegalArgumentException.class,
                () -> receptor.recibirUbicacion(camion, new Ubicacion(-34.6, -58.4, 10.0, LocalDateTime.now().plusHours(1))));
        assertNull(camion.getUbicacionActual());
    }

    @Test
    void unaPosicionGuardadaConHoraFuturaNoTrabaElSeguimiento() {
        // Por ejemplo, se guardó cuando el servicio corría en UTC y ahora corre en hora argentina.
        camion.actualizarUbicacion(new Ubicacion(-34.7, -58.5, 0.0, LocalDateTime.now().plusHours(3)));

        LocalDateTime ahora = LocalDateTime.now();
        receptor.recibirUbicacion(camion, new Ubicacion(-34.6, -58.4, 35.0, ahora));

        assertEquals(ahora, camion.getUbicacionActual().getTimestamp());
    }

    @Test
    void unaPosicionAtrasadaNoPisaALaMasNueva() {
        LocalDateTime ahora = LocalDateTime.now();
        receptor.recibirUbicacion(camion, new Ubicacion(-34.6, -58.4, 35.0, ahora));
        receptor.recibirUbicacion(camion, new Ubicacion(-34.7, -58.5, 35.0, ahora.minusSeconds(10)));

        assertEquals(-34.6, camion.getUbicacionActual().getLatitud());
    }
}
