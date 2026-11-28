package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.services.ConsultaDeDonaciones;
import ar.edu.utn.frba.ddsi.front.views.Paginador;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.GeocodificadorService;
import ar.edu.utn.frba.ddsi.front.services.RevisionDeEntregasFallidas;
import ar.edu.utn.frba.ddsi.front.views.CambioDeEstado;
import ar.edu.utn.frba.ddsi.front.views.Filtros;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminInventarioController {
    private static final int ENTIDADES_A_UBICAR_POR_VEZ = 30;
    private final DonacionesApiService donacionesApi;
    private final GeocodificadorService geocodificador;
    private final RevisionDeEntregasFallidas entregasFallidas;

    public AdminInventarioController(DonacionesApiService donacionesApi,
                                     GeocodificadorService geocodificador,
                                     RevisionDeEntregasFallidas entregasFallidas) {
        this.donacionesApi = donacionesApi;
        this.geocodificador = geocodificador;
        this.entregasFallidas = entregasFallidas;
    }

    @GetMapping("/inventario")
    public String inventario(@RequestParam(required = false) String estado,
                             @RequestParam(required = false) List<String> categoria,
                             @RequestParam(defaultValue = "1") int pagina,
                             Model model) {
        Filtros filtros = new Filtros(estado, categoria, null);
        Pagina<DonacionResponse> donaciones = donacionesApi.inventario(filtros, Paginador.indiceDe(pagina),
                ConsultaDeDonaciones.TAMANIO);
        ResumenDeDonaciones resumen = donacionesApi.resumen();

        model.addAttribute("titulo", "Inventario — DonaTrack");
        model.addAttribute("donaciones", donaciones.contenido());
        model.addAttribute("paginador", Paginador.de(donaciones));
        model.addAttribute("filtros", filtros);
        model.addAttribute("estados", Filtros.ESTADOS);
        model.addAttribute("etiquetasDeEstado", Filtros.ETIQUETAS);
        model.addAttribute("categorias", donacionesApi.categorias());
        model.addAttribute("cuantasPorEstado", resumen.porEstadoConTotal());
        model.addAttribute("cuantasPorCategoria", resumen.porCategoria());
        model.addAttribute("cambiosDeEstado", CambioDeEstado.values());
        model.addAttribute("entidadesSinUbicar", this.entidadesSinUbicar().totalElementos());
        model.addAttribute("porVencer", resumen.porVencer());
        model.addAttribute("vencidas", resumen.vencidas());
        return "admin-inventario";
    }

    @PostMapping("/entidades/ubicar")
    public String ubicarEntidades(RedirectAttributes redireccion) {
        int ubicadas = 0;
        int sinEncontrar = 0;
        for (EntidadResponse entidad : this.entidadesSinUbicar().contenido()) {
            if (ubicadas + sinEncontrar > 0) {
                this.esperarUnSegundo();
            }
            var coordenadas = geocodificador.coordenadasDe(entidad.calle(), entidad.altura(),
                    entidad.localidad(), entidad.provincia());
            if (coordenadas.isEmpty()) {
                sinEncontrar++;
                continue;
            }
            try {
                donacionesApi.ubicarEntidad(entidad, coordenadas.get().latitud(), coordenadas.get().longitud());
                ubicadas++;
            } catch (RuntimeException e) {
                sinEncontrar++;
            }
        }
        String hechas = ubicadas == 1 ? "Ubicamos 1 entidad en el mapa." : "Ubicamos " + ubicadas + " entidades en el mapa.";
        if (sinEncontrar == 0) {
            Avisos.ok(redireccion, hechas);
        } else {
            Avisos.error(redireccion, hechas + " " + sinEncontrar + (sinEncontrar == 1 ? " no se encontró" : " no se encontraron")
                    + ": revisá cómo está escrita su dirección.");
        }
        return "redirect:/admin/inventario";
    }

    private Pagina<EntidadResponse> entidadesSinUbicar() {
        try {
            return donacionesApi.entidadesSinUbicar(ENTIDADES_A_UBICAR_POR_VEZ);
        } catch (RuntimeException e) {
            return Pagina.vacia(ENTIDADES_A_UBICAR_POR_VEZ);
        }
    }

    private void esperarUnSegundo() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @PostMapping("/inventario/estado")
    public String cambiarEstado(@RequestParam CambioDeEstado cambio,
                                @RequestParam(required = false) List<Long> donacionIds,
                                @RequestParam(required = false) String observaciones,
                                RedirectAttributes redireccion) {
        if (donacionIds == null || donacionIds.isEmpty()) {
            Avisos.error(redireccion, "Elegí al menos una donación.");
            return "redirect:/admin/inventario";
        }
        if (cambio.pideObservaciones() && (observaciones == null || observaciones.isBlank())) {
            Avisos.error(redireccion, "Contá en las observaciones por qué falló la entrega.");
            return "redirect:/admin/inventario";
        }
        int cambiadas = 0;
        String motivoDelPrimerRechazo = null;
        Set<String> entregasYaDevueltas = new HashSet<>();
        for (Long id : donacionIds) {
            try {
                if (cambio == CambioDeEstado.VOLVER_A_DEPOSITO) {
                    // Si la donación viene de una entrega sin recibir, se devuelve la entrega en logística.
                    entregasFallidas.volverADeposito(id, observaciones, entregasYaDevueltas);
                } else {
                    cambio.aplicar(donacionesApi, id, observaciones);
                }
                cambiadas++;
            } catch (RuntimeException e) {
                if (motivoDelPrimerRechazo == null) {
                    motivoDelPrimerRechazo = e instanceof RechazoDelServicioException ? e.getMessage()
                            : "el servicio no respondió";
                }
            }
        }
        int rechazadas = donacionIds.size() - cambiadas;
        String hechas = cambiadas == 1 ? "1 donación pasó a " + cambio.getEtiqueta() + "."
                : cambiadas + " donaciones pasaron a " + cambio.getEtiqueta() + ".";
        if (rechazadas == 0) {
            Avisos.ok(redireccion, hechas);
        } else {
            Avisos.error(redireccion, hechas + " " + rechazadas + (rechazadas == 1 ? " no se pudo cambiar: " : " no se pudieron cambiar: ")
                    + motivoDelPrimerRechazo);
        }
        return "redirect:/admin/inventario";
    }
}
