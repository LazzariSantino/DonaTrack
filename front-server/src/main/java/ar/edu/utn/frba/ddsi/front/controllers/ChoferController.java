package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.ChoferResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.RutaResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.ParadaDelChofer;
import ar.edu.utn.frba.ddsi.front.views.MapaSerializado;
import ar.edu.utn.frba.ddsi.front.views.PuntoDelMapa;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Map;

@Controller
@PreAuthorize("hasRole('CHOFER')")
public class ChoferController {
    private final SesionService sesionService;
    private final LogisticaApiService logisticaApi;
    private final DonacionesApiService donacionesApi;

    public ChoferController(SesionService sesionService, LogisticaApiService logisticaApi,
                            DonacionesApiService donacionesApi) {
        this.sesionService = sesionService;
        this.logisticaApi = logisticaApi;
        this.donacionesApi = donacionesApi;
    }

    @GetMapping("/chofer")
    public String ruta(HttpSession sesion, Model model) {
        Long legajo = sesionService.personaIdActiva(sesion);
        ChoferResponse chofer = logisticaApi.chofer(legajo);
        CamionResponse camion = chofer.tieneCamion() ? this.camionONada(chofer.camionId()) : null;
        RutaResponse ruta = chofer.tieneCamion() ? logisticaApi.rutaDelChofer(legajo) : null;

        model.addAttribute("titulo", "Mi ruta de hoy — DonaTrack");
        model.addAttribute("chofer", chofer);
        model.addAttribute("camion", camion);
        model.addAttribute("ruta", ruta);
        List<ParadaDelChofer> paradas = ParadaDelChofer.de(ruta,
                ruta == null ? Map.of() : this.entidadesPorId(ruta.idsDeEntidades()));
        model.addAttribute("paradas", paradas);
        List<PuntoDelMapa> puntos = new ArrayList<>();
        if (camion != null && camion.ubicacionActual() != null && camion.ubicacionActual().latitud() != null) {
            puntos.add(new PuntoDelMapa("mi-camion", PuntoDelMapa.CAMION, camion.ubicacionActual().latitud(),
                    camion.ubicacionActual().longitud(), camion.patente(), camion.ubicacionEnPalabras(), null));
        }
        paradas.stream().map(ParadaDelChofer::punto).filter(Objects::nonNull).forEach(puntos::add);
        model.addAttribute("puntosDelMapa", MapaSerializado.json(puntos));
        model.addAttribute("tienePosicion", !puntos.isEmpty() && "mi-camion".equals(puntos.getFirst().id()));
        model.addAttribute("etiquetaDelMapa", "Mapa con la posición del camión y las paradas de la ruta");
        return "chofer";
    }

    @PostMapping("/chofer/ruta/iniciar")
    public String iniciarRuta(HttpSession sesion, RedirectAttributes redireccion) {
        try {
            RutaResponse ruta = logisticaApi.rutaDelChofer(sesionService.personaIdActiva(sesion));
            if (ruta == null) {
                Avisos.error(redireccion, "No tenés una ruta para iniciar.");
            } else {
                logisticaApi.iniciarRuta(ruta.id());
                Avisos.ok(redireccion, "La ruta quedó iniciada.");
            }
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos iniciar la ruta. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/chofer";
    }

    @PostMapping("/chofer/entregas/{id}/fallida")
    public String fallida(@PathVariable String id, @RequestParam String motivo,
                          @RequestParam(required = false) String detalle,
                          HttpSession sesion, RedirectAttributes redireccion) {
        RutaResponse ruta = logisticaApi.rutaDelChofer(sesionService.personaIdActiva(sesion));
        boolean esDeSuRuta = ruta != null && ruta.destinos().stream()
                .anyMatch(d -> d.entrega() != null && id.equals(d.entrega().id()));
        if (!esDeSuRuta) {
            throw new RecursoNoEncontradoException("No encontramos esa entrega en tu ruta");
        }
        try {
            String completo = detalle == null || detalle.isBlank() ? motivo : motivo + ": " + detalle.trim();
            logisticaApi.marcarNoRecibida(id, Map.of("motivo", completo));
            Avisos.ok(redireccion, "Avisamos al depósito que la entrega no se pudo hacer.");
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos registrar la entrega fallida. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/chofer";
    }

    private Map<Long, EntidadResponse> entidadesPorId(Collection<Long> ids) {
        try {
            return donacionesApi.entidadesPorId(ids);
        } catch (RuntimeException e) {
            return new HashMap<>();
        }
    }

    private CamionResponse camionONada(String id) {
        try {
            return logisticaApi.camion(id);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
