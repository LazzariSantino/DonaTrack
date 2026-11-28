package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.AnaliticaMensualResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MetricaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.RutaResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.ResumenDeNecesidades;
import ar.edu.utn.frba.ddsi.front.services.ConsultaDeDonaciones;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.GraficoDeDonaciones;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

// Los paneles muestran conteos y las últimas donaciones: los conteos los calcula
// donaciones-service y de las donaciones se pide sólo la primera página.
@Controller
public class PanelController {
    private static final List<String> ABIERTAS = List.of("ABIERTA", "PARCIALMENTE_CUBIERTA");
    private static final int NECESIDADES_EN_EL_PANEL = 5;

    private final SesionService sesionService;
    private final DonacionesApiService donacionesApi;
    private final LogisticaApiService logisticaApi;
    private final IncentivosApiService incentivosApi;

    public PanelController(SesionService sesionService,
                           DonacionesApiService donacionesApi,
                           LogisticaApiService logisticaApi,
                           IncentivosApiService incentivosApi) {
        this.sesionService = sesionService;
        this.donacionesApi = donacionesApi;
        this.logisticaApi = logisticaApi;
        this.incentivosApi = incentivosApi;
    }

    @GetMapping("/panel")
    public String panel(HttpSession sesion, Model model) {
        Long personaId = sesionService.personaIdActiva(sesion);
        return switch (sesionService.rolActivo(sesion)) {
            case "ENTIDAD" -> this.panelDeLaEntidad(personaId, model);
            case "ADMIN" -> this.panelDeAdministracion(model);
            case "CHOFER" -> "redirect:/chofer";
            default -> this.panelDelDonante(personaId, model);
        };
    }

    private String panelDelDonante(Long donanteId, Model model) {
        ResumenDeDonaciones resumen = donacionesApi.resumenDe(donanteId);
        model.addAttribute("titulo", "Mi cuenta");
        model.addAttribute("ultimas", donacionesApi.donacionesDe(donanteId, ConsultaDeDonaciones.ultimas(3)).contenido());
        model.addAttribute("total", resumen.cargas());
        model.addAttribute("entregadas", resumen.en("ENTREGADA"));
        model.addAttribute("enCamino", resumen.en("EN_TRASLADO"));
        model.addAttribute("bienes", Math.round(resumen.cantidadDeBienes()));
        model.addAttribute("metricas", this.metricasONada(donanteId));
        model.addAttribute("grafico", GraficoDeDonaciones.ultimosDoceMeses(this.historicoONada(donanteId)));
        return "panel";
    }

    private MetricaResponse metricasONada(Long donanteId) {
        try {
            return incentivosApi.metricas(donanteId);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private List<AnaliticaMensualResponse> historicoONada(Long donanteId) {
        try {
            return incentivosApi.historico(donanteId, 12);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private String panelDeLaEntidad(Long entidadId, Model model) {
        ResumenDeDonaciones resumen = donacionesApi.resumenDeLaEntidad(entidadId);
        ResumenDeNecesidades necesidades = donacionesApi.resumenDeNecesidadesDe(entidadId);
        model.addAttribute("titulo", "Panel de la entidad");
        model.addAttribute("asignadas", resumen.total());
        model.addAttribute("ultimas", donacionesApi.donacionesRecibidasPor(entidadId, ConsultaDeDonaciones.ultimas(4)).contenido());
        model.addAttribute("necesidadesPublicadas", necesidades.total());
        model.addAttribute("necesidadesAbiertas", necesidades.abiertas());
        model.addAttribute("necesidades", donacionesApi.necesidadesDe(entidadId, null, ABIERTAS, 0, NECESIDADES_EN_EL_PANEL)
                .contenido());
        model.addAttribute("enCamino", resumen.en("EN_TRASLADO"));
        model.addAttribute("esperanConfirmacion", resumen.en("LISTA_PARA_ENTREGAR", "EN_TRASLADO"));
        model.addAttribute("recibidasConfirmadas", resumen.en("ENTREGADA"));
        return "entidad";
    }

    private String panelDeAdministracion(Model model) {
        ResumenDeDonaciones resumen = donacionesApi.resumen();
        List<CamionResponse> camiones = this.camionesONada();
        List<RutaResponse> rutas = this.rutasONada();
        model.addAttribute("titulo", "Panel de administración");
        model.addAttribute("ultimas", donacionesApi.donaciones(ConsultaDeDonaciones.ultimas(5)).contenido());
        model.addAttribute("enDeposito", resumen.en("EN_DEPOSITO"));
        model.addAttribute("sinAsignar", resumen.sinAsignar());
        model.addAttribute("enTraslado", resumen.en("EN_TRASLADO"));
        model.addAttribute("entregadas", resumen.en("ENTREGADA"));
        model.addAttribute("camionesEnRuta", camiones.stream().filter(CamionResponse::estaEnRuta).count());
        model.addAttribute("camionesDisponibles", camiones.stream().filter(c -> !c.estaEnRuta()).count());
        model.addAttribute("porVencer", resumen.porVencer());
        model.addAttribute("camiones", camiones);
        model.addAttribute("rutas", rutas);
        model.addAttribute("necesidadesAbiertas", donacionesApi.resumenDeNecesidades().abiertas());
        return "admin";
    }

    private List<CamionResponse> camionesONada() {
        try {
            return logisticaApi.camiones();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private List<RutaResponse> rutasONada() {
        try {
            return logisticaApi.rutas();
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}
