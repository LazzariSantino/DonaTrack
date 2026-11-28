package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.CargaDonacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.DonacionRecibidaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.IncentivosBienDonadoDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.ranking.PosicionRankingResponse;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Ranking mensual del Flujo 8, de punta a punta contra la base: misiones cumplidas en el mes,
// desempate por donaciones y bienes, y regeneración del mismo período.
@SpringBootTest
@ActiveProfiles("test")
class RankingMensualTest {

    private static final YearMonth MARZO = YearMonth.of(2026, 3);

    @Autowired
    private IncentivosService incentivosService;

    // "Manos a la Obra", la primera misión del catálogo, pide una carga de más de 20 bienes.
    private void cargaQueCompletaLaPrimeraMision(long cargaId, long donanteId, String nombre, double bienes) {
        incentivosService.procesarNuevaDonacion(new CargaDonacionRegistradaEvent(
                cargaId, donanteId, nombre, null, null, "carga",
                List.of(new IncentivosBienDonadoDTO(1L, 11L, bienes, "UNIDADES")),
                LocalDateTime.of(2026, 3, 15, 10, 0)));
    }

    private List<String> nombresDelRanking(YearMonth periodo) {
        return incentivosService.rankingDe(periodo).orElseThrow().posiciones().stream()
                .map(PosicionRankingResponse::nombreDonante)
                .toList();
    }

    @Test
    void elRankingDesempataPorBienesYSePuedeVolverAGenerar() {
        cargaQueCompletaLaPrimeraMision(7001L, 7001L, "Beatriz", 30);
        cargaQueCompletaLaPrimeraMision(7002L, 7002L, "Alberto", 90);

        incentivosService.generarRankingMensual(MARZO);
        assertEquals(List.of("Alberto", "Beatriz"), nombresDelRanking(MARZO));

        cargaQueCompletaLaPrimeraMision(7003L, 7003L, "Carla", 60);
        incentivosService.generarRankingMensual(MARZO);

        assertEquals(List.of("Alberto", "Carla", "Beatriz"), nombresDelRanking(MARZO));
        assertEquals(2, incentivosService.getMetricasById(7003L).posicionEnElRankingDelMes());
        assertEquals("2026-03", incentivosService.getMetricasById(7003L).periodoDelRanking());
    }

    @Test
    void unaRecepcionReentregadaNoSeCuentaDosVeces() {
        incentivosService.registrarDonante(7101L, "Dario");
        DonacionRecibidaEvent recibida = new DonacionRecibidaEvent(
                555L, 7101L, "Dario", null, null, 42L, LocalDateTime.of(2026, 3, 20, 9, 0));

        incentivosService.procesarDonacionRecibida(recibida);
        incentivosService.procesarDonacionRecibida(recibida);

        assertEquals(1, incentivosService.historicoDe(7101L, 1200).stream()
                .filter(mes -> mes.anioYMes().equals("2026-03"))
                .findFirst().orElseThrow()
                .cantidadEntidadesAyudadas());
    }
}
