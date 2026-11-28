package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.portada.DestacadoResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TarjetaDeDonacionTest {

    private static final EntidadResponse COMEDOR = new EntidadResponse(9L, "COMEDOR", "Comedor Los Girasoles", "Mitre",
            100, null, null, "Barracas", "CABA", "1000", null, List.of(), -34.6, -58.4, null);

    @Test
    void laPortadaMuestraTodasLasDestacadasDeLaUltimaQueSeDestacoALaPrimera() {
        DestacadoResponse primera = destacado(1L, LocalDateTime.now().minusMonths(3), "/subidas/portada/a.jpg");
        DestacadoResponse ultima = destacado(2L, LocalDateTime.now().minusDays(1), "/subidas/portada/b.jpg");

        List<TarjetaDeDonacion> tarjetas = TarjetaDeDonacion.paraLaPortada(List.of(primera, ultima));

        assertEquals(List.of("/subidas/portada/b.jpg", "/subidas/portada/a.jpg"),
                tarjetas.stream().map(TarjetaDeDonacion::imagen).toList());
        assertTrue(tarjetas.stream().allMatch(t -> "Entregado".equals(t.insignia())));
    }

    @Test
    void sinDestacadasQuedanLasTarjetasDeEjemploYSeVenComoEjemplo() {
        List<TarjetaDeDonacion> tarjetas = TarjetaDeDonacion.paraLaPortada(List.of());

        assertEquals(TarjetaDeDonacion.DEL_CARRUSEL, tarjetas);
        assertTrue(tarjetas.stream().allMatch(t -> "Ejemplo".equals(t.insignia())));
    }

    @Test
    void elTextoDeUnaEntregaSaleDeLaDonacionYLaEntidad() {
        TarjetaDeDonacion tarjeta = TarjetaDeDonacion.deUnaEntrega(entregada(2L), COMEDOR, "/subidas/entregas/b.jpg");

        assertEquals("Arroz", tarjeta.titulo());
        assertEquals("Se entregaron 5 kilogramos a Comedor Los Girasoles.", tarjeta.descripcion());
        assertEquals("Barracas", tarjeta.lugar());
    }

    private static DestacadoResponse destacado(Long donacionId, LocalDateTime destacadaEl, String foto) {
        return new DestacadoResponse(donacionId * 10, donacionId, "Arroz", "Se entregaron 5 kilogramos.", "Barracas",
                foto, destacadaEl.minusDays(1), destacadaEl);
    }

    private static DonacionResponse entregada(Long id) {
        LocalDateTime cuando = LocalDateTime.now();
        return new DonacionResponse(id, 1L, "Ana", 3L, "Arroz", "Alimentos", null,
                List.of(new BienDonadoResponse(5.0, "KILOGRAMOS", "Arroz largo fino", null)), null, null,
                "ENTREGADA", cuando.minusDays(3), cuando, 9L, "Comedor Los Girasoles");
    }
}
