package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.incentivos.dto.perfil.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.insignia.InsigniaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.metricas.AnaliticaMensualResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.metricas.MetricaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.ranking.PosicionRankingResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.ranking.RankingMensualResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.MisionResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.ProgresoCategoriaResponse;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/incentivos-service")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class IncentivosController {

    private final IncentivosService incentivosService;

    public IncentivosController(IncentivosService incentivosService) {
        this.incentivosService = incentivosService;
    }

    @GetMapping("/metricas-actividad/{donanteId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#donanteId)")
    public MetricaResponse getMetricasById(@PathVariable Long donanteId) {
        return incentivosService.getMetricasById(donanteId);
    }

    @GetMapping("/misiones-completadas/{donanteId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#donanteId)")
    public List<MisionResponse> getMisionesCompletadasById(@PathVariable Long donanteId) {
        return incentivosService.getMisionesCompletadasById(donanteId);
    }

    @GetMapping("/misiones/{donanteId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#donanteId)")
    public ProgresoCategoriaResponse getMisionesById(@PathVariable Long donanteId) {
        return incentivosService.getMisionesById(donanteId);
    }

    @GetMapping("/insignias/{donanteId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#donanteId)")
    public List<InsigniaResponse> getInsigniasById(@PathVariable Long donanteId) {
        return incentivosService.getInsigniasById(donanteId);
    }

    @GetMapping("/donantes/{donanteId}/perfil-publico")
    public PerfilPublicoResponse getPerfilPublico(@PathVariable Long donanteId) {
        return incentivosService.getPerfilPublico(donanteId);
    }

    @GetMapping("/ranking-mensual")
    public ResponseEntity<RankingMensualResponse> ultimoRanking() {
        return incentivosService.ultimoRanking()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/ranking-mensual/periodos")
    public List<String> periodos() {
        return incentivosService.periodosConRanking();
    }

    @GetMapping("/ranking-mensual/{periodo}")
    public ResponseEntity<RankingMensualResponse> rankingHistorico(@PathVariable String periodo) {
        return incentivosService.rankingDe(YearMonth.parse(periodo))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/ranking-mensual/generar")
    public List<PosicionRankingResponse> generar(@RequestParam String periodo) {
        YearMonth mes = YearMonth.parse(periodo);
        incentivosService.generarRankingMensual(mes);
        return incentivosService.rankingDe(mes).map(RankingMensualResponse::posiciones).orElse(List.of());
    }

    @GetMapping("/analiticas/{donanteId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#donanteId)")
    public List<AnaliticaMensualResponse> historico(@PathVariable Long donanteId,
                                                    @RequestParam(defaultValue = "12") int meses) {
        return incentivosService.historicoDe(donanteId, meses);
    }

    @PostMapping("/insignias/{donanteId}/{insigniaId}/visibilidad")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#donanteId)")
    public InsigniaResponse cambiarVisibilidad(@PathVariable Long donanteId,
                                               @PathVariable Long insigniaId,
                                               @RequestParam boolean visible) {
        return incentivosService.cambiarVisibilidadDeInsignia(donanteId, insigniaId, visible);
    }

    // Dispara a mano la evaluación de rachas que el scheduler corre el primer día de cada mes.
    // Devuelve cuántos donantes perdieron el progreso de su racha.
    @PostMapping("/rachas/evaluar")
    public Map<String, Integer> evaluarRachas() {
        return Map.of("rachasReiniciadas", incentivosService.evaluarRachaPorPasoDelTiempo());
    }

    // Dispara a mano la sincronización que el scheduler corre cada 3 horas.
    @PostMapping("/sincronizar-donantes")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void sincronizarDonantes() {
        incentivosService.sincronizarDonantesNuevos();
    }
}