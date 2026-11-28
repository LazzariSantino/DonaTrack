package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.CargaDonacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.IncentivosBienDonadoDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.insignia.InsigniaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.perfil.InsigniaPublicaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.perfil.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PerfilPublicoTest {

    private static final YearMonth ABRIL = YearMonth.of(2025, 4);

    @Autowired
    private IncentivosService incentivosService;

    private void completarLaPrimeraMisionEnAbril(long donanteId, String nombre) {
        incentivosService.procesarNuevaDonacion(new CargaDonacionRegistradaEvent(
                donanteId, donanteId, nombre, null, null, "carga",
                List.of(new IncentivosBienDonadoDTO(1L, 11L, 30.0, "UNIDADES")),
                LocalDateTime.of(2025, 4, 15, 10, 0)));
    }

    @Test
    void elPerfilDeQuienFiguroEnUnRankingTraeSusDatosYSoloLasInsigniasVisibles() {
        completarLaPrimeraMisionEnAbril(8001L, "Beatriz Gómez");
        incentivosService.generarRankingMensual(ABRIL);

        PerfilPublicoResponse perfil = incentivosService.getPerfilPublico(8001L);

        assertEquals(8001L, perfil.donanteId());
        assertEquals("Beatriz Gómez", perfil.nombre());
        assertEquals("Colaborador", perfil.categoria());
        assertEquals(1, perfil.misionesCumplidas());
        assertEquals(1, perfil.donaciones());
        assertEquals(30.0, perfil.bienes());
        assertEquals(1, perfil.mejorPuesto());
        InsigniaPublicaResponse empuje = perfil.insignias().getFirst();
        assertEquals("Empuje", empuje.nombre());
        assertNotNull(empuje.descripcion());
        assertNotNull(empuje.obtenidaEn());

        InsigniaResponse obtenida = incentivosService.getInsigniasById(8001L).getFirst();
        incentivosService.cambiarVisibilidadDeInsignia(8001L, obtenida.id(), false);

        assertTrue(incentivosService.getPerfilPublico(8001L).insignias().isEmpty());
    }

    @Test
    void quienNuncaFiguroEnUnRankingNoTienePerfilPublico() {
        incentivosService.registrarDonante(8101L, "Darío");

        assertThrows(ResourceNotFoundException.class, () -> incentivosService.getPerfilPublico(8101L));
        assertThrows(ResourceNotFoundException.class, () -> incentivosService.getPerfilPublico(999_999L));
    }
}
