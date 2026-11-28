package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.FotoEntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.portada.DestacadoResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DestacadosDeLaPortada;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.FotosService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.views.CandidatoALaPortada;
import ar.edu.utn.frba.ddsi.front.views.TarjetaDeDonacion;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.views.Paginador;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/portada")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPortadaController {

    private static final int DIAS_DE_CANDIDATAS = 60;
    private static final int CANDIDATAS_POR_PAGINA = 8;
    private static final String VOLVER = "redirect:/admin/portada";

    private final DonacionesApiService donacionesApi;
    private final LogisticaApiService logisticaApi;
    private final FotosService fotosService;
    private final DestacadosDeLaPortada destacadosDeLaPortada;

    public AdminPortadaController(DonacionesApiService donacionesApi, LogisticaApiService logisticaApi,
                                  FotosService fotosService, DestacadosDeLaPortada destacadosDeLaPortada) {
        this.donacionesApi = donacionesApi;
        this.logisticaApi = logisticaApi;
        this.fotosService = fotosService;
        this.destacadosDeLaPortada = destacadosDeLaPortada;
    }

    @GetMapping
    public String portada(@RequestParam(defaultValue = "1") int pagina, Model model) {
        List<DestacadoResponse> destacados = donacionesApi.destacados();
        Set<Long> yaDestacadas = destacados.stream().map(DestacadoResponse::donacionId).collect(Collectors.toSet());
        Pagina<CandidatoALaPortada> candidatas = this.candidatas(yaDestacadas, Paginador.indiceDe(pagina));
        model.addAttribute("titulo", "Portada — DonaTrack");
        model.addAttribute("destacados", destacados);
        model.addAttribute("candidatas", candidatas.contenido());
        model.addAttribute("paginador", Paginador.de(candidatas, Paginador.PARAMETRO, "candidatas"));
        return "admin-portada";
    }

    @PostMapping("/destacar")
    public String destacar(@RequestParam Long donacionId, @RequestParam String foto, RedirectAttributes redireccion) {
        EntregaResponse entrega = logisticaApi.entregaDeLaDonacion(donacionId);
        boolean esDeLaEntrega = entrega != null && entrega.fueEntregada() && entrega.fotos() != null
                && entrega.fotos().stream().map(FotoEntregaResponse::url).anyMatch(foto::equals);
        if (!esDeLaEntrega) {
            Avisos.error(redireccion, "Esa foto no es de la entrega de esa donación.");
            return VOLVER;
        }
        DonacionResponse donacion = donacionesApi.donacion(donacionId);
        TarjetaDeDonacion tarjeta = TarjetaDeDonacion.deUnaEntrega(donacion,
                this.entidadONada(entrega.entidadBeneficiariaId()), null);
        String copia = fotosService.copiar(foto, "portada");
        try {
            donacionesApi.destacar(donacionId, tarjeta, copia);
        } catch (RechazoDelServicioException e) {
            fotosService.borrar(List.of(copia));
            Avisos.error(redireccion, e.getMessage());
            return VOLVER;
        } catch (RuntimeException e) {
            fotosService.borrar(List.of(copia));
            Avisos.error(redireccion, "No pudimos destacarla. Intentá de nuevo en unos minutos.");
            return VOLVER;
        }
        destacadosDeLaPortada.olvidar();
        Avisos.ok(redireccion, "Quedó destacada en la portada.");
        return VOLVER;
    }

    @PostMapping("/{id}/quitar")
    public String quitar(@PathVariable Long id, RedirectAttributes redireccion) {
        String foto = donacionesApi.destacados().stream()
                .filter(d -> id.equals(d.id()))
                .map(DestacadoResponse::foto)
                .findFirst()
                .orElse(null);
        donacionesApi.quitarDestacado(id);
        if (foto != null) {
            fotosService.borrar(List.of(foto));
        }
        destacadosDeLaPortada.olvidar();
        Avisos.ok(redireccion, "Se quitó de la portada.");
        return VOLVER;
    }

    private record Candidata(EntregaResponse entrega, Long donacionId) {
    }

    // De las entregas con foto de los últimos días, las donaciones que todavía no están en la portada.
    // La donación y la entidad se piden solo para las de la página que se ve.
    private Pagina<CandidatoALaPortada> candidatas(Set<Long> yaDestacadas, int pagina) {
        List<EntregaResponse> entregas;
        try {
            entregas = logisticaApi.entregas();
        } catch (RuntimeException e) {
            return Pagina.de(List.of(), 0, CANDIDATAS_POR_PAGINA, 0);
        }
        LocalDateTime desde = LocalDateTime.now().minusDays(DIAS_DE_CANDIDATAS);
        List<Candidata> todas = entregas.stream()
                .filter(EntregaResponse::fueEntregada)
                .filter(e -> e.fotos() != null && !e.fotos().isEmpty() && e.donacionIds() != null)
                .filter(e -> e.fechaDelEstado() != null && e.fechaDelEstado().isAfter(desde))
                .sorted(Comparator.comparing(EntregaResponse::fechaDelEstado).reversed())
                .flatMap(entrega -> entrega.donacionIds().stream()
                        .filter(id -> !yaDestacadas.contains(id))
                        .map(id -> new Candidata(entrega, id)))
                .toList();
        int primera = Math.min(pagina * CANDIDATAS_POR_PAGINA, todas.size());
        List<Candidata> deLaPagina = todas.subList(primera, Math.min(primera + CANDIDATAS_POR_PAGINA, todas.size()));
        Map<Long, EntidadResponse> entidades = new HashMap<>();
        List<CandidatoALaPortada> candidatas = new ArrayList<>();
        for (Candidata candidata : deLaPagina) {
            try {
                EntregaResponse entrega = candidata.entrega();
                EntidadResponse entidad = entidades.computeIfAbsent(entrega.entidadBeneficiariaId(), this::entidadONada);
                String foto = entrega.fotos().getFirst().url();
                candidatas.add(new CandidatoALaPortada(candidata.donacionId(), foto,
                        TarjetaDeDonacion.deUnaEntrega(donacionesApi.donacion(candidata.donacionId()), entidad, foto)));
            } catch (RuntimeException e) {
            }
        }
        return Pagina.de(candidatas, pagina, CANDIDATAS_POR_PAGINA, todas.size());
    }

    private EntidadResponse entidadONada(Long entidadId) {
        try {
            return entidadId == null ? null : donacionesApi.entidad(entidadId);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
