package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.logistica.UbicacionResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EstadoEnVivoTest {

    @Test
    void cadaCamionAportaSusTextosYLaClaseDeSuMarcha() {
        LocalDateTime hace10Segundos = LocalDateTime.now().minusSeconds(10);
        EstadoEnVivo estado = EstadoEnVivo.nuevo()
                .camion("7", new UbicacionResponse(-34.6, -58.4, 40.0, hace10Segundos))
                .listo();

        assertEquals("En movimiento", estado.textos().get("marcha-7"));
        assertEquals("p-ok", estado.clases().get("marcha-7"));
        assertTrue(estado.textos().get("reporte-7").startsWith("Reportó el "));
        assertTrue(estado.textos().containsKey("actualizado"));
    }

    @Test
    void unCamionQueNuncaReportoFiguraSinSenal() {
        EstadoEnVivo estado = EstadoEnVivo.nuevo().camion("7", null).listo();

        assertEquals("Sin señal", estado.textos().get("marcha-7"));
        assertEquals("p-mute", estado.clases().get("marcha-7"));
        assertEquals("Todavía no reportó su posición", estado.textos().get("reporte-7"));
    }

    @Test
    void laHuellaCambiaSiCambiaLoQueHayEnPantallaPeroNoPorMoverseElCamion() {
        PuntoDelMapa aca = new PuntoDelMapa("camion-1", PuntoDelMapa.CAMION, -34.6, -58.4, "AB123CD", null, null);
        PuntoDelMapa masAlla = new PuntoDelMapa("camion-1", PuntoDelMapa.CAMION, -34.61, -58.41, "AB123CD", null, null);

        String antes = EstadoEnVivo.nuevo().puntos(List.of(aca)).huella("e1:EN_TRASLADO").listo().huella();
        String despuesDeMoverse = EstadoEnVivo.nuevo().puntos(List.of(masAlla)).huella("e1:EN_TRASLADO").listo().huella();
        String despuesDeEntregar = EstadoEnVivo.nuevo().huella("e1:ENTREGADA").listo().huella();

        assertEquals(antes, despuesDeMoverse);
        assertNotEquals(antes, despuesDeEntregar);
    }
}
