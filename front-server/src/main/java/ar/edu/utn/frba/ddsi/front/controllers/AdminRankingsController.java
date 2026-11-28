package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.PosicionRankingResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.RankingMensualResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import ar.edu.utn.frba.ddsi.front.views.Opcion;
import ar.edu.utn.frba.ddsi.front.views.Paginador;
import ar.edu.utn.frba.ddsi.front.views.PerfilPublicoVista;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.YearMonth;
import java.util.List;

@Controller
@RequestMapping("/admin/rankings")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRankingsController {
    private static final int POR_PAGINA = 10;

    private final IncentivosApiService incentivosApi;

    public AdminRankingsController(IncentivosApiService incentivosApi) {
        this.incentivosApi = incentivosApi;
    }

    @GetMapping
    public String rankings(@RequestParam(required = false) String periodo,
                           @RequestParam(name = Paginador.PARAMETRO, required = false) Integer paginaPedida,
                           @RequestParam(required = false) Long perfil,
                           Model model) {
        int pagina = paginaPedida == null ? 1 : paginaPedida;
        UriComponentsBuilder volver = UriComponentsBuilder.fromPath("/admin/rankings");
        if (periodo != null) {
            volver.queryParam("periodo", periodo);
        }
        if (paginaPedida != null) {
            volver.queryParam(Paginador.PARAMETRO, paginaPedida);
        }
        String cerrarA = volver.encode().build().toUriString();
        model.addAttribute("enlaceAlPerfil", volver.cloneBuilder().queryParam("perfil", "").encode().build().toUriString());
        if (perfil != null) {
            model.addAttribute("cerrarPerfilA", cerrarA);
            model.addAttribute("perfilPublico", this.perfilPublico(perfil));
        }
        List<String> periodos = this.periodosONada();
        RankingMensualResponse ultimo = periodos.isEmpty() ? null : this.rankingONada(periodos.get(0));
        String elegido = periodo != null && periodos.contains(periodo) ? periodo
                : periodos.size() > 1 ? periodos.get(1) : periodos.isEmpty() ? null : periodos.get(0);

        model.addAttribute("titulo", "Rankings — DonaTrack");
        model.addAttribute("ranking", ultimo);
        model.addAttribute("primerosDelUltimo", ultimo == null ? List.of() : ultimo.posiciones().stream().limit(POR_PAGINA).toList());
        model.addAttribute("periodos", periodos.stream()
                .map(p -> new Opcion(p, RankingMensualResponse.mesYAnioDe(p))).toList());
        model.addAttribute("periodoElegido", elegido);
        RankingMensualResponse historico = elegido == null ? null : this.rankingONada(elegido);
        model.addAttribute("historico", historico);
        if (historico != null) {
            Pagina<PosicionRankingResponse> paginaDelHistorico = this.paginar(historico.posiciones(), Paginador.indiceDe(pagina));
            model.addAttribute("posicionesDelHistorico", paginaDelHistorico.contenido());
            model.addAttribute("paginador", Paginador.de(paginaDelHistorico));
        }
        String esteMes = YearMonth.now().toString();
        model.addAttribute("periodoActual", esteMes);
        model.addAttribute("rankingDeEsteMesGenerado", periodos.contains(esteMes));
        return "admin-rankings";
    }

    private PerfilPublicoVista perfilPublico(Long donanteId) {
        try {
            return PerfilPublicoVista.de(incentivosApi.perfilPublico(donanteId), true);
        } catch (RuntimeException e) {
            return PerfilPublicoVista.noDisponible();
        }
    }

    @PostMapping("/generar")
    public String generarRanking(@RequestParam String periodo, RedirectAttributes redireccion) {
        try {
            incentivosApi.generarRanking(periodo);
            Avisos.ok(redireccion, "Generamos el ranking de " + RankingMensualResponse.mesYAnioDe(periodo).toLowerCase()
                    + " con lo registrado hasta ahora.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos generar el ranking. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/rankings";
    }

    // Lo mismo que corre solo el primer día de cada mes: quien estuvo un mes completo sin donar pierde su racha.
    @PostMapping("/rachas")
    public String evaluarRachas(RedirectAttributes redireccion) {
        try {
            int reiniciadas = incentivosApi.evaluarRachas();
            Avisos.ok(redireccion, reiniciadas == 0
                    ? "Evaluamos las rachas: nadie perdió su progreso."
                    : "Evaluamos las rachas: " + reiniciadas + (reiniciadas == 1 ? " donante perdió" : " donantes perdieron")
                      + " el progreso por pasar un mes completo sin donar.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos evaluar las rachas. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/rankings";
    }

    @GetMapping(value = "/{periodo}.csv", produces = "text/csv")
    @ResponseBody
    public ResponseEntity<String> exportarRanking(@PathVariable String periodo) {
        RankingMensualResponse ranking = this.rankingONada(periodo);
        if (ranking == null) {
            return ResponseEntity.notFound().build();
        }
        StringBuilder csv = new StringBuilder("Puesto,Donante,Categoría,Misiones cumplidas,Donaciones,Bienes aportados\n");
        ranking.posiciones().forEach(p -> csv.append(p.puesto()).append(',')
                .append('"').append(p.nombreDonante().replace("\"", "\"\"")).append("\",")
                .append(p.categoriaDonante() == null ? "" : p.categoriaDonante()).append(',')
                .append(p.misionesCompletadas()).append(',')
                .append(p.donaciones()).append(',')
                .append(Math.round(p.bienesAportados())).append('\n'));
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"ranking-" + periodo + ".csv\"")
                .body(csv.toString());
    }

    private Pagina<PosicionRankingResponse> paginar(List<PosicionRankingResponse> posiciones, int indice) {
        int totalPaginas = Math.max(1, (posiciones.size() + POR_PAGINA - 1) / POR_PAGINA);
        int pagina = Math.min(indice, totalPaginas - 1);
        int desde = pagina * POR_PAGINA;
        return Pagina.de(posiciones.subList(desde, Math.min(desde + POR_PAGINA, posiciones.size())),
                pagina, POR_PAGINA, posiciones.size());
    }

    private List<String> periodosONada() {
        try {
            return incentivosApi.periodosConRanking();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private RankingMensualResponse rankingONada(String periodo) {
        try {
            return incentivosApi.rankingDe(periodo);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
