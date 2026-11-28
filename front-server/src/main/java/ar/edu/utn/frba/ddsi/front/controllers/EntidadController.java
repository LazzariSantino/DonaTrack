package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.config.ReglasDeFotos;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.services.ConsultaDeDonaciones;
import ar.edu.utn.frba.ddsi.front.views.Paginador;
import ar.edu.utn.frba.ddsi.front.dto.donacion.SubcategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadPerfilForm;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.NecesidadForm;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.ResumenDeNecesidades;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.front.services.CuentaDeGoogleService;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.FotosService;
import ar.edu.utn.frba.ddsi.front.services.GeocodificadorService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.Filtros;
import ar.edu.utn.frba.ddsi.front.views.HistorialDeDonacion;
import ar.edu.utn.frba.ddsi.front.views.MapaSerializado;
import ar.edu.utn.frba.ddsi.front.views.PuntoDelMapa;
import ar.edu.utn.frba.ddsi.front.views.EstadoEnVivo;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ResponseBody;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frba.ddsi.front.views.Opcion;
import jakarta.servlet.http.HttpSession;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/entidad")
@PreAuthorize("hasRole('ENTIDAD')")
public class EntidadController {
    private static final int NECESIDADES_DEL_HISTORIAL = 10;
    private final SesionService sesionService;
    private final DonacionesApiService donacionesApi;
    private final LogisticaApiService logisticaApi;
    private final NotificacionesApiService notificacionesApi;
    private final FotosService fotosService;
    private final GeocodificadorService geocodificador;
    private final ReglasDeFotos reglasDeFotos;

    private final CuentaDeGoogleService cuentaDeGoogle;

    public EntidadController(SesionService sesionService,
                             DonacionesApiService donacionesApi,
                             LogisticaApiService logisticaApi,
                             NotificacionesApiService notificacionesApi,
                             FotosService fotosService,
                             GeocodificadorService geocodificador,
                             ReglasDeFotos reglasDeFotos,
                             CuentaDeGoogleService cuentaDeGoogle) {
        this.cuentaDeGoogle = cuentaDeGoogle;
        this.reglasDeFotos = reglasDeFotos;
        this.fotosService = fotosService;
        this.geocodificador = geocodificador;
        this.sesionService = sesionService;
        this.donacionesApi = donacionesApi;
        this.logisticaApi = logisticaApi;
        this.notificacionesApi = notificacionesApi;
    }

    @GetMapping("/donaciones")
    public String donaciones(@RequestParam(required = false) String estado,
                             @RequestParam(required = false) List<String> categoria,
                             @RequestParam(required = false) String buscar,
                             @RequestParam(defaultValue = "1") int pagina,
                             HttpSession sesion, Model model) {
        Long entidadId = sesionService.personaIdActiva(sesion);
        Filtros filtros = new Filtros(estado, categoria, null);
        Pagina<DonacionResponse> pedida = donacionesApi.donacionesRecibidasPor(entidadId, ConsultaDeDonaciones.con(filtros)
                .conTexto(buscar).enLaPagina(Paginador.indiceDe(pagina), ConsultaDeDonaciones.TAMANIO));
        ResumenDeDonaciones resumen = donacionesApi.resumenDeLaEntidad(entidadId);
        List<DonacionResponse> visibles = pedida.contenido();

        model.addAttribute("titulo", "Donaciones asignadas — DonaTrack");
        model.addAttribute("donaciones", visibles);
        model.addAttribute("historiales", HistorialDeDonacion.de(visibles, donacionesApi::historialDe));
        model.addAttribute("buscar", buscar);
        model.addAttribute("filtros", filtros);
        model.addAttribute("estados", Filtros.ESTADOS);
        model.addAttribute("etiquetasDeEstado", Filtros.ETIQUETAS);
        model.addAttribute("paginador", Paginador.de(pedida));
        model.addAttribute("cuantasPorEstado", resumen.porEstadoConTotal());
        model.addAttribute("categorias", donacionesApi.categorias());
        model.addAttribute("esperanConfirmacion", resumen.en("EN_TRASLADO"));
        return "entidad-donaciones";
    }

    @GetMapping("/necesidades")
    public String necesidades(@RequestParam(required = false) Long editar,
                              @RequestParam(required = false) String tipo,
                              @RequestParam(required = false) String estado,
                              @RequestParam(defaultValue = "1") int pagina,
                              @RequestParam(required = false) String hbuscar,
                              @RequestParam(required = false) String htipo,
                              @RequestParam(defaultValue = "1") int hpagina,
                              HttpSession sesion, Model model) {
        Long entidadId = sesionService.personaIdActiva(sesion);
        model.addAttribute("necesidad", editar == null ? new NecesidadForm()
                : NecesidadForm.de(this.necesidadPropia(editar, entidadId)));
        this.datosDeNecesidades(entidadId, tipo, estado, pagina, model);
        this.historialDeNecesidades(entidadId, hbuscar, htipo, hpagina, model);
        return "entidad-necesidades";
    }

    private void historialDeNecesidades(Long entidadId, String buscar, String tipo, int pagina, Model model) {
        String tipoBuscado = "EXTRAORDINARIA".equals(tipo) || "RECURRENTE".equals(tipo) ? tipo : null;
        Pagina<NecesidadResponse> pasadas = donacionesApi.necesidadesDe(entidadId, tipoBuscado, List.of(), "PASADAS",
                buscar, Paginador.indiceDe(pagina), NECESIDADES_DEL_HISTORIAL);
        model.addAttribute("historial", pasadas.contenido());
        model.addAttribute("paginadorDelHistorial", Paginador.de(pasadas, "hpagina", "historial"));
        model.addAttribute("historialBuscar", buscar);
        model.addAttribute("historialTipo", tipoBuscado);
    }

    @PostMapping("/necesidades")
    public String guardarNecesidad(@Valid @ModelAttribute("necesidad") NecesidadForm necesidad,
                                   BindingResult errores, HttpSession sesion, Model model,
                                   RedirectAttributes redireccion) {
        Long entidadId = sesionService.personaIdActiva(sesion);
        if (necesidad.getId() != null) {
            this.necesidadPropia(necesidad.getId(), entidadId);
        }
        if (!errores.hasErrors()) {
            try {
                if (necesidad.getId() == null) {
                    donacionesApi.crearNecesidad(necesidad, entidadId);
                    Avisos.ok(redireccion, "La necesidad quedó publicada.");
                } else {
                    donacionesApi.actualizarNecesidad(necesidad.getId(), necesidad, entidadId);
                    Avisos.ok(redireccion, "La necesidad quedó actualizada.");
                }
                return "redirect:/entidad/necesidades";
            } catch (RechazoDelServicioException e) {
                model.addAttribute("error", e.getMessage());
            } catch (RuntimeException e) {
                model.addAttribute("error", "No pudimos guardar la necesidad. Intentá de nuevo en unos minutos.");
            }
        }
        this.datosDeNecesidades(entidadId, null, null, 1, model);
        this.historialDeNecesidades(entidadId, null, null, 1, model);
        return "entidad-necesidades";
    }

    @PostMapping("/necesidades/{id}/baja")
    public String darDeBajaNecesidad(@PathVariable Long id, HttpSession sesion, RedirectAttributes redireccion) {
        this.necesidadPropia(id, sesionService.personaIdActiva(sesion));
        try {
            donacionesApi.borrarNecesidad(id);
            Avisos.ok(redireccion, "La necesidad se dio de baja.");
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos dar de baja la necesidad. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/entidad/necesidades";
    }

    private NecesidadResponse necesidadPropia(Long id, Long entidadId) {
        NecesidadResponse necesidad = donacionesApi.necesidad(id);
        if (necesidad == null || !entidadId.equals(necesidad.entidadNecesitadaId())) {
            throw new RecursoNoEncontradoException("No encontramos esa necesidad");
        }
        return necesidad;
    }

    @GetMapping("/seguimiento")
    public String seguimiento(HttpSession sesion, Model model) {
        Long entidadId = sesionService.personaIdActiva(sesion);
        List<EntregaResponse> entregas = this.entregasONada(entidadId);

        List<EntregaResponse> enCamino = entregas.stream().filter(EntregaResponse::estaEnCamino).toList();

        model.addAttribute("titulo", "Seguimiento de entregas — DonaTrack");
        model.addAttribute("entregas", entregas);
        model.addAttribute("enCamino", enCamino);

        EntidadResponse entidad = this.entidadONada(entidadId);
        model.addAttribute("entidad", entidad);
        Map<String, CamionResponse> camiones = logisticaApi.camionesDe(enCamino);
        List<PuntoDelMapa> puntos = new ArrayList<>();
        if (entidad != null && entidad.tieneCoordenadas()) {
            puntos.add(new PuntoDelMapa("sede", PuntoDelMapa.DESTINO, entidad.latitud(), entidad.longitud(),
                    entidad.razonSocial(), entidad.direccion(), null));
        }
        puntos.addAll(this.camionesEnElMapa(enCamino, camiones));
        model.addAttribute("puntosDelMapa", MapaSerializado.json(puntos));
        model.addAttribute("etiquetaDelMapa", "Mapa con la sede de la entidad y los camiones que vienen hacia ella");
        model.addAttribute("camionesPorId", camiones);
        model.addAttribute("actualizado", EstadoEnVivo.horaDeAhora());
        Map<Long, DonacionResponse> donaciones = new HashMap<>();
        this.donacionesDeLasEntregas(entidadId, entregas).forEach(d -> donaciones.put(d.donacionId(), d));
        model.addAttribute("donacionesPorId", donaciones);
        model.addAttribute("reglasDeFotos", reglasDeFotos);
        return "entidad-seguimiento";
    }

    // Lo que el mapa de /entidad/seguimiento vuelve a pedir cada pocos segundos (js/mapa.js).
    // La sede no se mueve: sólo viajan los camiones.
    @GetMapping(value = "/seguimiento/en-vivo", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public EstadoEnVivo seguimientoEnVivo(HttpSession sesion) {
        Long entidadId = sesionService.personaIdActiva(sesion);
        List<EntregaResponse> enCamino = logisticaApi.entregasDe(entidadId).stream()
                .filter(EntregaResponse::estaEnCamino).toList();
        EstadoEnVivo.Constructor estado = EstadoEnVivo.nuevo()
                .puntos(this.camionesEnElMapa(enCamino, logisticaApi.camionesDe(enCamino)));
        enCamino.forEach(e -> estado.camion(e.id(), e.ubicacionCamion()).huella(e.id()));
        return estado.listo();
    }

    private List<PuntoDelMapa> camionesEnElMapa(List<EntregaResponse> enCamino, Map<String, CamionResponse> camiones) {
        return enCamino.stream()
                .filter(e -> e.ubicacionCamion() != null && e.ubicacionCamion().latitud() != null)
                .map(e -> {
                    CamionResponse camion = camiones.get(e.camionId());
                    return new PuntoDelMapa("camion-" + e.id(), PuntoDelMapa.CAMION,
                            e.ubicacionCamion().latitud(), e.ubicacionCamion().longitud(),
                            camion == null ? "Camión" : camion.patente(),
                            e.cuantasDonaciones() == 1 ? "Trae 1 donación" : "Trae " + e.cuantasDonaciones() + " donaciones", null);
                })
                .toList();
    }

    private EntidadResponse entidadONada(Long entidadId) {
        try {
            return donacionesApi.entidad(entidadId);
        } catch (RuntimeException e) {
            return null;
        }
    }

    @GetMapping("/perfil")
    public String perfil(HttpSession sesion, Model model) {
        Long entidadId = sesionService.personaIdActiva(sesion);
        EntidadResponse entidad = donacionesApi.entidad(entidadId);
        model.addAttribute("perfilForm", EntidadPerfilForm.de(entidad));
        this.datosDelPerfil(entidad, model);
        return "entidad-perfil";
    }

    @PostMapping("/perfil")
    public String editarPerfil(@Valid @ModelAttribute("perfilForm") EntidadPerfilForm perfilForm, BindingResult errores,
                               HttpSession sesion, Model model, RedirectAttributes redireccion) {
        EntidadResponse actual = donacionesApi.entidad(sesionService.personaIdActiva(sesion));
        perfilForm.datosFaltantes().forEach((campo, mensaje) -> errores.rejectValue(campo, "error." + campo, mensaje));
        if (!errores.hasErrors()) {
            try {
                Double latitud = actual.latitud();
                Double longitud = actual.longitud();
                boolean sinUbicar = false;
                if (perfilForm.mudaLaDireccion(actual)) {
                    var direccion = perfilForm.calleYNumero();
                    var coordenadas = geocodificador.coordenadasDe(direccion.calle(), direccion.altura(),
                            perfilForm.getLocalidad(), perfilForm.getProvincia());
                    latitud = coordenadas.map(GeocodificadorService.Coordenadas::latitud).orElse(null);
                    longitud = coordenadas.map(GeocodificadorService.Coordenadas::longitud).orElse(null);
                    sinUbicar = coordenadas.isEmpty();
                }
                donacionesApi.actualizarEntidad(actual, perfilForm, latitud, longitud);
                Avisos.ok(redireccion, sinUbicar
                        ? "Guardamos los datos, pero no pudimos ubicar la dirección nueva en el mapa."
                        : "Guardamos los datos de la entidad.");
                return "redirect:/entidad/perfil";
            } catch (RechazoDelServicioException e) {
                model.addAttribute("errorPerfil", e.getMessage());
            } catch (RuntimeException e) {
                model.addAttribute("errorPerfil", "No pudimos guardar los datos. Intentá de nuevo en unos minutos.");
            }
        }
        model.addAttribute("abrirModalPerfil", true);
        this.datosDelPerfil(actual, model);
        return "entidad-perfil";
    }

    @PostMapping("/perfil/representantes")
    public String agregarRepresentante(@RequestParam String correo, HttpSession sesion, RedirectAttributes redireccion) {
        EntidadResponse actual = donacionesApi.entidad(sesionService.personaIdActiva(sesion));
        String nuevo = correo == null ? "" : correo.trim().toLowerCase();
        List<String> correos = actual.correosPersonasRepresentantes() == null ? List.of() : actual.correosPersonasRepresentantes();
        if (!ContactoEmail.esValido(nuevo)) {
            Avisos.error(redireccion, "Escribí un correo válido, por ejemplo juanperez@gmail.com.");
        } else if (correos.stream().anyMatch(nuevo::equalsIgnoreCase)) {
            Avisos.error(redireccion, "Ese correo ya representa a la entidad.");
        } else {
            List<String> conElNuevo = new ArrayList<>(correos);
            conElNuevo.add(nuevo);
            this.guardarRepresentantes(actual, conElNuevo, nuevo + " ya recibe los avisos de la entidad.", redireccion);
        }
        return "redirect:/entidad/perfil#representantes";
    }

    @PostMapping("/perfil/representantes/quitar")
    public String quitarRepresentante(@RequestParam String correo, HttpSession sesion, RedirectAttributes redireccion) {
        EntidadResponse actual = donacionesApi.entidad(sesionService.personaIdActiva(sesion));
        List<String> correos = actual.correosPersonasRepresentantes() == null ? List.of() : actual.correosPersonasRepresentantes();
        List<String> sinEse = correos.stream().filter(c -> !c.equalsIgnoreCase(correo == null ? "" : correo.trim())).toList();
        if (sinEse.isEmpty()) {
            Avisos.error(redireccion, "La entidad tiene que tener al menos un representante.");
        } else if (sinEse.size() < correos.size()) {
            this.guardarRepresentantes(actual, sinEse, correo.trim() + " dejó de recibir los avisos de la entidad.", redireccion);
        }
        return "redirect:/entidad/perfil#representantes";
    }

    private void guardarRepresentantes(EntidadResponse actual, List<String> correos, String siSale,
                                       RedirectAttributes redireccion) {
        try {
            donacionesApi.actualizarRepresentantes(actual, correos);
            Avisos.ok(redireccion, siSale);
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos cambiar los representantes. Intentá de nuevo en unos minutos.");
        }
    }

    private void datosDelPerfil(EntidadResponse entidad, Model model) {
        model.addAttribute("vinculoConGoogle", cuentaDeGoogle.vinculo());
        model.addAttribute("tiposDeMedio", Opcion.MEDIOS_DE_CONTACTO);
        ResumenDeDonaciones resumen = this.resumenONada(entidad.id());
        model.addAttribute("titulo", "Perfil de la entidad — DonaTrack");
        model.addAttribute("entidad", entidad);
        model.addAttribute("recibidas", resumen.total());
        model.addAttribute("confirmadas", resumen.en("ENTREGADA"));
        model.addAttribute("enCamino", resumen.en("EN_TRASLADO"));
        model.addAttribute("necesidadesPublicadas", this.resumenDeNecesidadesONada(entidad.id()).total());
        model.addAttribute("puntosDelMapa", entidad.tieneCoordenadas()
                ? MapaSerializado.json(List.of(new PuntoDelMapa("entidad-" + entidad.id(), PuntoDelMapa.ENTIDAD,
                        entidad.latitud(), entidad.longitud(), entidad.razonSocial(), entidad.direccion(), null)))
                : null);
    }

    private ResumenDeDonaciones resumenONada(Long entidadId) {
        try {
            return donacionesApi.resumenDeLaEntidad(entidadId);
        } catch (RuntimeException e) {
            return ResumenDeDonaciones.VACIO;
        }
    }

    // Sólo las donaciones que viajan en esas entregas, no todas las de la entidad.
    private List<DonacionResponse> donacionesDeLasEntregas(Long entidadId, List<EntregaResponse> entregas) {
        List<Long> ids = entregas.stream()
                .filter(e -> e.donacionIds() != null)
                .flatMap(e -> e.donacionIds().stream())
                .distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        return DonacionesApiService.todasLasPaginas(ConsultaDeDonaciones.todas().conIds(ids),
                consulta -> donacionesApi.donacionesRecibidasPor(entidadId, consulta));
    }

    private ResumenDeNecesidades resumenDeNecesidadesONada(Long entidadId) {
        try {
            return donacionesApi.resumenDeNecesidadesDe(entidadId);
        } catch (RuntimeException e) {
            return ResumenDeNecesidades.VACIO;
        }
    }

    @GetMapping("/notificaciones")
    public String notificaciones(@RequestParam(required = false) String tipo,
                                 @RequestParam(defaultValue = "1") int pagina,
                                 HttpSession sesion, Model model) {
        model.addAttribute("titulo", "Notificaciones — DonaTrack");
        BandejaDeNotificaciones.ponerLaDe(model, notificacionesApi, "ENTIDAD",
                sesionService.personaIdActiva(sesion), tipo, pagina);
        return "entidad-notificaciones";
    }

    @PostMapping("/entregas/{id}/confirmar")
    public String confirmarRecepcion(@PathVariable String id,
                                     @RequestParam(value = "fotos", required = false) List<MultipartFile> fotos,
                                     HttpSession sesion, RedirectAttributes redireccion) {
        this.entregaPropia(id, sesionService.personaIdActiva(sesion));
        if (fotos == null || fotos.stream().allMatch(foto -> foto == null || foto.isEmpty())) {
            Avisos.error(redireccion, "Para confirmar la recepción subí al menos una foto de lo que llegó.");
            return "redirect:/entidad/seguimiento";
        }
        List<String> urls = List.of();
        try {
            urls = fotosService.guardarTodas(fotos, "entregas/" + id, reglasDeFotos.maximoPorEntrega());
            logisticaApi.confirmar(id, urls);
        } catch (RechazoDelServicioException e) {
            fotosService.borrar(urls);
            Avisos.error(redireccion, e.getMessage());
            return "redirect:/entidad/seguimiento";
        } catch (RuntimeException e) {
            fotosService.borrar(urls);
            Avisos.error(redireccion, "No pudimos registrar la recepción. Intentá de nuevo en unos minutos.");
            return "redirect:/entidad/seguimiento";
        }
        Avisos.ok(redireccion, "Quedó registrada la recepción.");
        return "redirect:/entidad/seguimiento";
    }

    @PostMapping("/entregas/{id}/no-recibida")
    public String marcarNoRecibida(@PathVariable String id, @RequestParam(required = false) String motivo,
                                   HttpSession sesion, RedirectAttributes redireccion) {
        this.entregaPropia(id, sesionService.personaIdActiva(sesion));
        try {
            logisticaApi.marcarNoRecibida(id, Map.of("motivo",
                    motivo == null || motivo.isBlank() ? "La entidad informó que no la recibió" : motivo.trim()));
            Avisos.ok(redireccion, "Avisamos al depósito que la entrega no se pudo hacer.");
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos avisar al depósito. Intentá de nuevo en unos minutos.");
        }
        return "redirect:/entidad/seguimiento";
    }

    private void entregaPropia(String entregaId, Long entidadId) {
        boolean esSuya = this.entregasONada(entidadId).stream().anyMatch(e -> entregaId.equals(e.id()));
        if (!esSuya) {
            throw new RecursoNoEncontradoException("No encontramos esa entrega");
        }
    }

    // estado viene de la vista: "abiertas" (todavía demandan algo) o "satisfechas".
    private void datosDeNecesidades(Long entidadId, String tipo, String estado, int pagina, Model model) {
        List<String> estados = switch (estado == null ? "" : estado) {
            case "abiertas" -> List.of("ABIERTA", "PARCIALMENTE_CUBIERTA");
            case "satisfechas" -> List.of("SATISFECHA");
            default -> List.of();
        };
        String tipoBuscado = "EXTRAORDINARIA".equals(tipo) || "RECURRENTE".equals(tipo) ? tipo : null;
        Pagina<NecesidadResponse> pedida = donacionesApi.necesidadesDe(entidadId, tipoBuscado, estados, "VIGENTES",
                null, Paginador.indiceDe(pagina), ConsultaDeDonaciones.TAMANIO);
        ResumenDeNecesidades resumen = donacionesApi.resumenDeNecesidadesDe(entidadId);
        List<SubcategoriaResponse> subcategorias = donacionesApi.subcategorias();
        model.addAttribute("titulo", "Mis necesidades — DonaTrack");
        model.addAttribute("unidades", Opcion.UNIDADES);
        model.addAttribute("necesidades", pedida.contenido());
        model.addAttribute("paginador", Paginador.de(pedida));
        model.addAttribute("filtroTipo", tipoBuscado);
        model.addAttribute("filtroEstado", estados.isEmpty() ? null : estado);
        model.addAttribute("resumen", resumen);
        model.addAttribute("categorias", donacionesApi.categorias());
        model.addAttribute("subcategorias", subcategorias);
        model.addAttribute("subcategoriasPorCategoria", subcategorias.stream()
                .collect(Collectors.groupingBy(SubcategoriaResponse::categoriaNombre, LinkedHashMap::new, Collectors.toList())));
    }

    private List<EntregaResponse> entregasONada(Long entidadId) {
        try {
            return logisticaApi.entregasDe(entidadId);
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}
