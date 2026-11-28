package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.services.ConsultaDeDonaciones;
import ar.edu.utn.frba.ddsi.front.views.Paginador;
import ar.edu.utn.frba.ddsi.front.dto.matchmaking.ParametrosDelMatchmaking;
import ar.edu.utn.frba.ddsi.front.dto.matchmaking.RankingResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.views.RankingDeAsignacion;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/asignaciones")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAsignacionesController {
    private static final int CON_SUGERENCIA = 30;

    private final DonacionesApiService donacionesApi;

    public AdminAsignacionesController(DonacionesApiService donacionesApi) {
        this.donacionesApi = donacionesApi;
    }

    @GetMapping
    public String asignaciones(@RequestParam(defaultValue = "1") int pagina, Model model) {
        model.addAttribute("titulo", "Asignaciones — DonaTrack");
        this.listaDeAsignaciones(pagina, model);
        return "admin-asignaciones";
    }

    @GetMapping("/{donacionId}")
    public String rankingDeLaDonacion(@PathVariable Long donacionId,
                                      @RequestParam(defaultValue = "1") int pagina,
                                      Model model, RedirectAttributes redireccion) {
        RankingResponse ranking;
        try {
            ranking = this.rankingCalculadoSiFalta(donacionId);
        } catch (RecursoNoEncontradoException | RechazoDelServicioException e) {
            Avisos.error(redireccion, "No pudimos calcular el ranking de esa donación. Revisá que siga en el depósito.");
            return "redirect:/admin/asignaciones";
        }
        model.addAttribute("titulo", "Asignaciones — DonaTrack");
        model.addAttribute("donacion", donacionesApi.donacion(donacionId));
        model.addAttribute("ranking", ranking);
        model.addAttribute("asignacion", RankingDeAsignacion.de(ranking));
        this.listaDeAsignaciones(pagina, model);
        return "admin-asignaciones";
    }

    private void listaDeAsignaciones(int pagina, Model model) {
        Pagina<DonacionResponse> pedida = this.pendientesDeAsignacion(pagina);
        List<DonacionResponse> pendientes = pedida.contenido();
        model.addAttribute("sinAsignar", pendientes);
        model.addAttribute("cuantasSinAsignar", pedida.totalElementos());
        model.addAttribute("paginador", Paginador.de(pedida));
        Map<Long, RankingDeAsignacion> sugerencias = new HashMap<>();
        boolean pedido = Boolean.TRUE.equals(model.getAttribute("calculando"));
        model.addAttribute("calculando", this.agregarSugerencias(pendientes, sugerencias) || pedido);
        model.addAttribute("sugerencias", sugerencias);
        model.addAttribute("parametros", this.parametrosONada());
    }

    // Las que todavía no tienen ranking no se calculan acá, una por una: se lanza el
    // matchmaking en segundo plano y la página avisa que se están calculando.
    private boolean agregarSugerencias(List<DonacionResponse> pendientes, Map<Long, RankingDeAsignacion> sugerencias) {
        try {
            List<Long> ids = pendientes.stream().map(DonacionResponse::donacionId).limit(CON_SUGERENCIA).toList();
            if (this.agregarRankings(ids, sugerencias).isEmpty()) {
                return false;
            }
            donacionesApi.calcularRankings();
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private ParametrosDelMatchmaking parametrosONada() {
        try {
            return donacionesApi.parametrosDelMatchmaking();
        } catch (RuntimeException e) {
            return null;
        }
    }

    @PostMapping("/parametros")
    public String actualizarParametros(@RequestParam(required = false) Integer pesoTextual,
                                       @RequestParam(required = false) Integer pesoVolumen,
                                       @RequestParam(required = false) Integer pesoTipo,
                                       @RequestParam(required = false) Double factorSuavizado,
                                       RedirectAttributes redireccion) {
        try {
            donacionesApi.actualizarParametrosDelMatchmaking(
                    ParametrosDelMatchmaking.dePorcentajes(pesoTextual, pesoVolumen, pesoTipo, factorSuavizado));
            Avisos.ok(redireccion, "Guardamos los parámetros. Se usan desde la próxima ejecución del matchmaking.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos guardar los parámetros. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/asignaciones#parametros";
    }

    private List<Long> agregarRankings(List<Long> donacionIds, Map<Long, RankingDeAsignacion> sugerencias) {
        Map<Long, RankingResponse> encontrados = donacionesApi.rankingsDe(donacionIds);
        List<Long> sinRanking = new ArrayList<>();
        for (Long id : donacionIds) {
            if (encontrados.containsKey(id)) {
                sugerencias.put(id, RankingDeAsignacion.de(encontrados.get(id)));
            } else {
                sinRanking.add(id);
            }
        }
        return sinRanking;
    }

    private RankingResponse rankingCalculadoSiFalta(Long donacionId) {
        try {
            return donacionesApi.rankingDe(donacionId);
        } catch (RecursoNoEncontradoException e) {
            return donacionesApi.calcularRankingDe(donacionId);
        }
    }

    @GetMapping("/matchmaking/estado")
    @ResponseBody
    public Map<String, Boolean> estadoDelMatchmaking() {
        try {
            return Map.of("enCurso", donacionesApi.matchmakingEnCurso());
        } catch (RuntimeException e) {
            return Map.of("enCurso", false);
        }
    }

    @PostMapping("/matchmaking")
    public String ejecutarMatchmaking(RedirectAttributes redireccion) {
        try {
            boolean lanzado = donacionesApi.calcularRankings();
            Avisos.ok(redireccion, lanzado
                    ? "El matchmaking empezó a correr en segundo plano. La página se actualiza sola cuando termine."
                    : "Ya hay un matchmaking en curso. La página se actualiza sola cuando termine.");
            redireccion.addFlashAttribute("calculando", true);
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos lanzar el matchmaking. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/asignaciones";
    }

    @PostMapping("/{donacionId}")
    public String asignar(@PathVariable Long donacionId, @RequestParam Long necesidadId,
                          RedirectAttributes redireccion) {
        try {
            donacionesApi.asignarDonacion(donacionId, necesidadId);
            Avisos.ok(redireccion, "La donación quedó asignada. " + Avisos.EN_SEGUNDO_PLANO);
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos asignar la donación. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/asignaciones";
    }

    // Las que siguen en el depósito sin entidad, de la más vieja a la más nueva.
    private Pagina<DonacionResponse> pendientesDeAsignacion(int pagina) {
        return donacionesApi.donaciones(ConsultaDeDonaciones.todas()
                .enEstado("EN_DEPOSITO").asignadas(false).ordenadasPor("id,asc")
                .enLaPagina(Paginador.indiceDe(pagina), ConsultaDeDonaciones.TAMANIO));
    }
}
