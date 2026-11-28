package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.incentivo.RankingMensualResponse;
import ar.edu.utn.frba.ddsi.front.services.DestacadosDeLaPortada;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.PerfilPublicoVista;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {
    private final IncentivosApiService incentivosApi;
    private final DestacadosDeLaPortada destacados;
    private final SesionService sesionService;

    public HomeController(IncentivosApiService incentivosApi, DestacadosDeLaPortada destacados,
                          SesionService sesionService) {
        this.incentivosApi = incentivosApi;
        this.destacados = destacados;
        this.sesionService = sesionService;
    }

    @GetMapping("/")
    public String inicio(@RequestParam(required = false) String perfil, HttpSession sesion, Model model) {
        RankingMensualResponse ranking = this.ultimoRanking();
        model.addAttribute("titulo", "DonaTrack — Trazabilidad de donaciones | UTN Solidaria");
        model.addAttribute("tarjetas", destacados.tarjetas());
        model.addAttribute("ranking", ranking);
        if (perfil != null) {
            model.addAttribute("perfilPublico", this.perfilPublico(perfil, ranking, sesion));
        }
        return "index";
    }

    private PerfilPublicoVista perfilPublico(String perfil, RankingMensualResponse ranking, HttpSession sesion) {
        Long donanteId;
        try {
            donanteId = Long.valueOf(perfil.strip());
        } catch (NumberFormatException e) {
            return PerfilPublicoVista.noDisponible();
        }
        boolean conSesion = sesionService.rolActivo(sesion) != null;
        boolean estaEnElPodio = ranking != null
                && ranking.podio().stream().anyMatch(p -> donanteId.equals(p.donanteId()));
        if (!conSesion && !estaEnElPodio) {
            return PerfilPublicoVista.noDisponible();
        }
        try {
            return PerfilPublicoVista.de(incentivosApi.perfilPublico(donanteId), conSesion);
        } catch (RuntimeException e) {
            return PerfilPublicoVista.noDisponible();
        }
    }

    private RankingMensualResponse ultimoRanking() {
        try {
            return incentivosApi.ultimoRanking();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
