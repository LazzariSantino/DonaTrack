package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.views.Paginador;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;

import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionForm;
import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.ChoferForm;
import ar.edu.utn.frba.ddsi.front.dto.logistica.ChoferResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.RutaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EstadoDelPlanificador;
import ar.edu.utn.frba.ddsi.front.dto.logistica.SolicitudPlanificacionResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.services.UsuariosApiService;
import ar.edu.utn.frba.ddsi.front.views.MapaSerializado;
import ar.edu.utn.frba.ddsi.front.views.PuntoDelMapa;
import ar.edu.utn.frba.ddsi.front.views.EstadoEnVivo;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ResponseBody;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminLogisticaController {
    private final LogisticaApiService logisticaApi;
    private final UsuariosApiService usuariosApi;
    private final DonacionesApiService donacionesApi;

    public AdminLogisticaController(LogisticaApiService logisticaApi,
                                    UsuariosApiService usuariosApi,
                                    DonacionesApiService donacionesApi) {
        this.logisticaApi = logisticaApi;
        this.usuariosApi = usuariosApi;
        this.donacionesApi = donacionesApi;
    }

    @GetMapping("/rutas")
    public String rutas(@RequestParam(defaultValue = "1") int pagina,
                        @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(
                                iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dia,
                        Model model) {
        List<RutaResponse> todas = this.rutasONada();
        List<RutaResponse> rutas = todas.stream().filter(RutaResponse::estaActiva).toList();
        model.addAttribute("hayCompletadas", todas.stream().anyMatch(r -> !r.estaActiva()));
        model.addAttribute("diaFiltrado", dia);
        List<RutaResponse> completadas = todas.stream().filter(r -> !r.estaActiva())
                .filter(r -> dia == null || dia.equals(r.fecha()))
                .sorted(Comparator.comparing(RutaResponse::fecha, Comparator.nullsFirst(Comparator.naturalOrder())).reversed())
                .toList();
        int porPagina = 5;
        int actual = Math.max(1, pagina);
        int desde = Math.min((actual - 1) * porPagina, completadas.size());
        Pagina<RutaResponse> paginaDeCompletadas = Pagina.de(
                completadas.subList(desde, Math.min(desde + porPagina, completadas.size())), actual - 1, porPagina,
                completadas.size());
        model.addAttribute("completadas", paginaDeCompletadas.contenido());
        model.addAttribute("paginadorCompletadas", Paginador.de(paginaDeCompletadas));
        List<CamionResponse> camiones = this.camionesONada();
        List<SolicitudPlanificacionResponse> solicitudes = this.solicitudesONada();
        var ultimaSolicitud = solicitudes.stream()
                .filter(s -> s.fechaCreacion() != null)
                .max(Comparator.comparing(SolicitudPlanificacionResponse::fechaCreacion))
                .orElse(null);

        model.addAttribute("titulo", "Rutas del día — DonaTrack");
        model.addAttribute("rutas", rutas);
        model.addAttribute("camiones", camiones);
        model.addAttribute("solicitudes", solicitudes);
        model.addAttribute("ultimaSolicitud", ultimaSolicitud);
        List<SolicitudPlanificacionResponse> sinTerminar = SolicitudPlanificacionResponse.sinTerminar(solicitudes);
        model.addAttribute("solicitudesSinTerminar", sinTerminar);
        model.addAttribute("hayPlanificacionEnCurso", sinTerminar.stream().anyMatch(SolicitudPlanificacionResponse::estaEnCurso));
        model.addAttribute("planificador", this.estadoDelPlanificador());
        model.addAttribute("contenidoDeDonaciones", this.contenidoDeDonaciones(rutas));
        model.addAttribute("paradas", rutas.stream().mapToInt(RutaResponse::paradas).sum());
        model.addAttribute("entregadas", rutas.stream().mapToInt(RutaResponse::entregadas).sum());
        model.addAttribute("camionesConRuta", rutas.stream().map(RutaResponse::camionId).distinct().count());
        model.addAttribute("donacionesPlanificadas", rutas.stream().mapToInt(RutaResponse::donaciones).sum());
        Map<String, String> patentes = new HashMap<>();
        camiones.forEach(c -> patentes.put(c.id(), c.patente()));
        model.addAttribute("patentes", patentes);
        model.addAttribute("choferPorCamion", this.choferPorCamion());
        Map<Long, String> entidades = this.nombresDeEntidades(rutas, ultimaSolicitud);
        model.addAttribute("entidades", entidades);
        model.addAttribute("entidadPorCodigo", this.entidadPorCodigoSinAsignar(ultimaSolicitud, entidades));
        return "admin-rutas";
    }

    @GetMapping("/rutas/planificacion/estado")
    @ResponseBody
    public Map<String, Boolean> estadoDeLaPlanificacion() {
        boolean enCurso = SolicitudPlanificacionResponse.sinTerminar(this.solicitudesONada()).stream()
                .anyMatch(SolicitudPlanificacionResponse::estaEnCurso);
        return Map.of("enCurso", enCurso);
    }

    private Map<Long, String> contenidoDeDonaciones(List<RutaResponse> rutas) {
        Map<Long, String> contenido = new HashMap<>();
        List<Long> ids = rutas.stream().flatMap(r -> r.destinos().stream())
                .filter(d -> d.entrega() != null && d.entrega().donacionIds() != null)
                .flatMap(d -> d.entrega().donacionIds().stream())
                .distinct()
                .toList();
        try {
            donacionesApi.donacionesDe(ids).stream()
                    .filter(donacion -> donacion.bienes() != null && !donacion.bienes().isEmpty())
                    .forEach(donacion -> contenido.put(donacion.donacionId(), donacion.bienes().stream()
                            .map(ar.edu.utn.frba.ddsi.front.dto.donacion.BienDonadoResponse::resumen)
                            .collect(java.util.stream.Collectors.joining(", "))));
        } catch (RuntimeException e) {
            contenido.clear();
        }
        return contenido;
    }

    private EstadoDelPlanificador estadoDelPlanificador() {
        try {
            EstadoDelPlanificador estado = logisticaApi.estadoDelPlanificador();
            return estado == null ? EstadoDelPlanificador.SIN_DATOS : estado;
        } catch (RuntimeException e) {
            return EstadoDelPlanificador.SIN_DATOS;
        }
    }

    @PostMapping("/rutas/planificar")
    public String planificar(RedirectAttributes redireccion) {
        try {
            logisticaApi.planificarAhora();
            Avisos.ok(redireccion, "Se pidió una planificación nueva. Puede tardar unos minutos.");
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos pedir la planificación. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/rutas";
    }

    @PostMapping("/rutas/{id}/descartar")
    public String descartarRuta(@PathVariable String id, RedirectAttributes redireccion) {
        try {
            logisticaApi.descartarRuta(id);
            Avisos.ok(redireccion, "Descartamos la ruta. Sus donaciones vuelven al lote: usá «Volver a planificar» para pedirle una ruta nueva al planificador.");
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos descartar la ruta. Solo se descartan las que todavía no salieron.");
        }
        return "redirect:/admin/rutas";
    }

    @GetMapping("/monitoreo")
    public String monitoreo(Model model) {
        List<CamionResponse> camiones = this.camionesONada();
        List<CamionResponse> enRuta = camiones.stream().filter(CamionResponse::estaEnRuta).toList();
        List<RutaResponse> rutas = this.rutasONada();

        Map<String, RutaResponse> rutasPorId = new HashMap<>();
        rutas.forEach(r -> rutasPorId.put(r.id(), r));

        List<PuntoDelMapa> puntos = new ArrayList<>();
        for (CamionResponse camion : enRuta) {
            puntos.addAll(this.puntoDelCamion(camion));
            RutaResponse ruta = rutasPorId.get(camion.rutaActualId());
            if (ruta != null && ruta.destinosPendientes() != null) {
                ruta.destinosPendientes().stream()
                        .filter(d -> d.direccion() != null && d.direccion().latitud() != null)
                        .forEach(d -> puntos.add(new PuntoDelMapa("destino-" + camion.id() + "-" + d.direccion().enUnaLinea(),
                                PuntoDelMapa.DESTINO, d.direccion().latitud(), d.direccion().longitud(),
                                "Parada de " + camion.patente(), d.direccion().enUnaLinea(), null)));
            }
        }

        model.addAttribute("titulo", "Monitoreo en vivo — DonaTrack");
        model.addAttribute("camiones", camiones);
        model.addAttribute("enRuta", enRuta);
        model.addAttribute("rutas", rutas);
        model.addAttribute("rutasPorId", rutasPorId);
        model.addAttribute("puntosDelMapa", MapaSerializado.json(puntos));
        model.addAttribute("etiquetaDelMapa", "Mapa con la posición de los camiones en ruta y sus paradas pendientes");
        model.addAttribute("choferPorCamion", this.choferPorCamion());
        model.addAttribute("actualizado", EstadoEnVivo.horaDeAhora());
        return "admin-monitoreo";
    }

    // Lo que el mapa de /admin/monitoreo vuelve a pedir cada pocos segundos (js/mapa.js).
    // Si una ruta avanzó (se cerró una parada) o un camión salió o volvió, cambia la huella y
    // la página se recarga para redibujar paradas y barras de avance.
    @GetMapping(value = "/monitoreo/en-vivo", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public EstadoEnVivo monitoreoEnVivo() {
        List<CamionResponse> enRuta = logisticaApi.camiones().stream().filter(CamionResponse::estaEnRuta).toList();
        Map<String, RutaResponse> rutasPorId = new HashMap<>();
        logisticaApi.rutas().forEach(r -> rutasPorId.put(r.id(), r));

        EstadoEnVivo.Constructor estado = EstadoEnVivo.nuevo();
        for (CamionResponse camion : enRuta) {
            RutaResponse ruta = rutasPorId.get(camion.rutaActualId());
            estado.puntos(this.puntoDelCamion(camion))
                    .camion(camion.id(), camion.ubicacionActual())
                    .huella(camion.id() + ":" + (ruta == null ? "-" : ruta.estado() + ":" + ruta.porcentajeAvance()));
        }
        return estado.listo();
    }

    private List<PuntoDelMapa> puntoDelCamion(CamionResponse camion) {
        if (camion.ubicacionActual() == null || camion.ubicacionActual().latitud() == null) {
            return List.of();
        }
        return List.of(new PuntoDelMapa("camion-" + camion.id(), PuntoDelMapa.CAMION,
                camion.ubicacionActual().latitud(), camion.ubicacionActual().longitud(),
                camion.patente(), camion.ubicacionEnPalabras(), null));
    }

    @GetMapping("/camiones")
    public String camiones(@RequestParam(required = false) String editar,
                           @RequestParam(required = false) String historial, Model model) {
        CamionForm camion = new CamionForm();
        if (editar != null) {
            camion = CamionForm.de(logisticaApi.camion(editar));
        }
        model.addAttribute("camionForm", camion);
        model.addAttribute("camionEnEdicion", editar);
        model.addAttribute("modalAbierto", editar != null);
        model.addAttribute("choferForm", new ChoferForm());
        this.datosDeLaFlota(model, historial);
        return "admin-camiones";
    }

    @PostMapping("/camiones")
    public String crearCamion(@Valid @ModelAttribute("camionForm") CamionForm camion, BindingResult errores,
                              Model model, RedirectAttributes redireccion) {
        return this.guardarCamion(null, camion, errores, model, redireccion);
    }

    @PostMapping("/camiones/{id}")
    public String editarCamion(@PathVariable String id, @Valid @ModelAttribute("camionForm") CamionForm camion,
                               BindingResult errores, Model model, RedirectAttributes redireccion) {
        return this.guardarCamion(id, camion, errores, model, redireccion);
    }

    private String guardarCamion(String id, CamionForm camion, BindingResult errores,
                                 Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            try {
                if (id == null) {
                    logisticaApi.crearCamion(camion);
                    Avisos.ok(redireccion, "El camión quedó dado de alta.");
                } else {
                    logisticaApi.editarCamion(id, camion);
                    Avisos.ok(redireccion, "Los datos del camión quedaron actualizados.");
                }
                return "redirect:/admin/camiones";
            } catch (RechazoDelServicioException e) {
                model.addAttribute("error", e.getMessage());
            } catch (RuntimeException e) {
                model.addAttribute("error", "No pudimos guardar el camión. Intentá de nuevo en unos minutos.");
            }
        }
        model.addAttribute("camionEnEdicion", id);
        model.addAttribute("modalAbierto", true);
        model.addAttribute("choferForm", new ChoferForm());
        this.datosDeLaFlota(model, null);
        return "admin-camiones";
    }

    @PostMapping("/camiones/{id}/baja")
    public String darDeBajaCamion(@PathVariable String id, RedirectAttributes redireccion) {
        try {
            logisticaApi.borrarCamion(id);
            Avisos.ok(redireccion, "El camión se dio de baja.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos dar de baja el camión. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/camiones";
    }

    @PostMapping("/choferes")
    public String crearChofer(@Valid @ModelAttribute("choferForm") ChoferForm chofer, BindingResult errores,
                              Model model, RedirectAttributes redireccion) {
        if (!errores.hasErrors()) {
            ChoferResponse creado = null;
            try {
                creado = logisticaApi.crearChofer(chofer.getNombre(), chofer.getApellido());
                usuariosApi.darDeAltaChofer(chofer, creado.legajo());
                Avisos.ok(redireccion, "El chofer quedó dado de alta con el legajo " + creado.legajo() + ".");
                return "redirect:/admin/camiones";
            } catch (RuntimeException e) {
                this.deshacerAltaDeChofer(creado);
                model.addAttribute("errorChofer", e instanceof RechazoDelServicioException ? e.getMessage()
                        : "No pudimos dar de alta al chofer. Intentá de nuevo en unos minutos.");
            }
        }
        model.addAttribute("camionForm", new CamionForm());
        model.addAttribute("modalAbierto", false);
        this.datosDeLaFlota(model, null);
        return "admin-camiones";
    }

    private void deshacerAltaDeChofer(ChoferResponse creado) {
        if (creado == null) {
            return;
        }
        try {
            logisticaApi.borrarChofer(creado.legajo());
        } catch (RuntimeException e) {
        }
    }

    @PostMapping("/choferes/{legajo}/camion")
    public String asignarCamion(@PathVariable Long legajo, @RequestParam String camionId,
                                RedirectAttributes redireccion) {
        try {
            logisticaApi.asignarCamion(legajo, camionId);
            Avisos.ok(redireccion, "Le asignamos el camión al chofer.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos asignar el camión. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/camiones";
    }

    @PostMapping("/choferes/{legajo}/baja")
    public String darDeBajaChofer(@PathVariable Long legajo, RedirectAttributes redireccion) {
        try {
            logisticaApi.borrarChofer(legajo);
            usuariosApi.darDeBajaChofer(legajo);
            Avisos.ok(redireccion, "El chofer se dio de baja.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos dar de baja al chofer. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/admin/camiones";
    }

    private void datosDeLaFlota(Model model, String historial) {
        List<CamionResponse> camiones = this.camionesONada();
        model.addAttribute("titulo", "Camiones — DonaTrack");
        model.addAttribute("camiones", camiones);
        model.addAttribute("enRuta", camiones.stream().filter(CamionResponse::estaEnRuta).count());
        model.addAttribute("disponibles", camiones.stream().filter(c -> !c.estaEnRuta()).count());
        model.addAttribute("historialDe", historial);
        model.addAttribute("viajes", historial == null ? List.of() : this.historialONada(historial));
        model.addAttribute("choferes", this.choferesONada());
    }

    private List<RutaResponse> historialONada(String camionId) {
        try {
            return logisticaApi.historialDeCamion(camionId);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private Map<String, String> choferPorCamion() {
        Map<String, String> porCamion = new HashMap<>();
        this.choferesONada().stream().filter(ChoferResponse::tieneCamion)
                .forEach(c -> porCamion.put(c.camionId(), c.nombreCompleto()));
        return porCamion;
    }

    private List<ChoferResponse> choferesONada() {
        try {
            return logisticaApi.choferes();
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private Map<Long, String> nombresDeEntidades(List<RutaResponse> rutas, SolicitudPlanificacionResponse solicitud) {
        List<Long> ids = new ArrayList<>();
        rutas.forEach(ruta -> ids.addAll(ruta.idsDeEntidades()));
        if (solicitud != null && solicitud.noAsignados() != null) {
            solicitud.noAsignados().stream()
                    .map(codigo -> codigo.replaceFirst("^ENT-", ""))
                    .filter(id -> id.matches("[0-9]+"))
                    .map(Long::valueOf)
                    .forEach(ids::add);
        }
        Map<Long, String> nombres = new HashMap<>();
        try {
            donacionesApi.entidadesPorId(ids).forEach((id, e) -> nombres.put(id, e.razonSocial()));
        } catch (RuntimeException e) {
        }
        return nombres;
    }

    // Una entrega sin asignar es una parada: el código que devuelve el planificador es
    // ENT-<id de la entidad>, así que se muestra a nombre de quién iba.
    private Map<String, String> entidadPorCodigoSinAsignar(SolicitudPlanificacionResponse solicitud,
                                                           Map<Long, String> entidades) {
        Map<String, String> porCodigo = new HashMap<>();
        if (solicitud == null || solicitud.noAsignados() == null) {
            return porCodigo;
        }
        solicitud.noAsignados().forEach(codigo -> {
            String id = codigo.replaceFirst("^ENT-", "");
            if (id.matches("[0-9]+")) {
                porCodigo.put(codigo, entidades.get(Long.valueOf(id)));
            }
        });
        return porCodigo;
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

    private List<SolicitudPlanificacionResponse> solicitudesONada() {
        try {
            return logisticaApi.solicitudesDePlanificacion();
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}
