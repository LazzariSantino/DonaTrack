package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Los casos «No recibida»: entregas que el chofer o la entidad no pudieron completar. Administración
 * los revisa acá y decide si lo que traían vuelve al depósito o se reprograma para el próximo lote.
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEntregasFallidasController {
    private final LogisticaApiService logisticaApi;
    private final DonacionesApiService donacionesApi;

    public AdminEntregasFallidasController(LogisticaApiService logisticaApi, DonacionesApiService donacionesApi) {
        this.logisticaApi = logisticaApi;
        this.donacionesApi = donacionesApi;
    }

    @GetMapping("/entregas-fallidas")
    public String entregasFallidas(Model model) {
        List<EntregaResponse> entregas = logisticaApi.entregasNoRecibidas().stream()
                .sorted(Comparator.comparing(EntregaResponse::fechaDelEstado,
                        Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())))
                .toList();

        model.addAttribute("titulo", "Entregas fallidas — DonaTrack");
        model.addAttribute("entregas", entregas);
        model.addAttribute("entidades", this.nombresDeEntidades(entregas));
        model.addAttribute("patentes", this.patentesDeCamiones());
        return "admin-entregas-fallidas";
    }

    @PostMapping("/entregas/{id}/volver-a-deposito")
    public String volverADeposito(@PathVariable String id, RedirectAttributes redireccion) {
        try {
            logisticaApi.devolverADeposito(id);
            Avisos.ok(redireccion, "Lo que traía la entrega vuelve al depósito: las donaciones quedan En depósito y "
                    + "pueden asignarse de nuevo. " + Avisos.EN_SEGUNDO_PLANO);
        } catch (RuntimeException e) {
            Avisos.error(redireccion, this.motivoDelRechazo(e, "No pudimos devolver la entrega al depósito."));
        }
        return "redirect:/admin/entregas-fallidas";
    }

    @PostMapping("/entregas/{id}/reprogramar")
    public String reprogramar(@PathVariable String id, RedirectAttributes redireccion) {
        try {
            logisticaApi.reprogramar(id);
            Avisos.ok(redireccion, "Reprogramamos la entrega: las donaciones siguen asignadas a la misma entidad y "
                    + "salen en el próximo lote de planificación. " + Avisos.EN_SEGUNDO_PLANO);
        } catch (RuntimeException e) {
            Avisos.error(redireccion, this.motivoDelRechazo(e, "No pudimos reprogramar la entrega."));
        }
        return "redirect:/admin/entregas-fallidas";
    }

    private String motivoDelRechazo(RuntimeException e, String porDefecto) {
        return e instanceof RechazoDelServicioException ? e.getMessage()
                : porDefecto + " Intentá de nuevo en unos minutos.";
    }

    private Map<Long, String> nombresDeEntidades(List<EntregaResponse> entregas) {
        Map<Long, String> nombres = new HashMap<>();
        try {
            donacionesApi.entidadesPorId(entregas.stream().map(EntregaResponse::entidadBeneficiariaId).distinct().toList())
                    .forEach((id, entidad) -> nombres.put(id, entidad.razonSocial()));
        } catch (RuntimeException e) {
            // Sin los nombres la lista sigue sirviendo: se muestra el número de la entidad.
        }
        return nombres;
    }

    private Map<String, String> patentesDeCamiones() {
        Map<String, String> patentes = new HashMap<>();
        try {
            for (CamionResponse camion : logisticaApi.camiones()) {
                patentes.put(camion.id(), camion.patente());
            }
        } catch (RuntimeException e) {
            // Igual que los nombres: la patente es de ayuda, no hace falta para decidir.
        }
        return patentes;
    }
}
