package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.services.ConsultaDeDonaciones;
import ar.edu.utn.frba.ddsi.front.views.Paginador;
import ar.edu.utn.frba.ddsi.front.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.front.dto.donante.MedioDeContactoForm;
import ar.edu.utn.frba.ddsi.front.dto.donante.PerfilForm;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.dto.donacion.SubcategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.front.services.CuentaDeGoogleService;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.IncentivosApiService;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.AnaliticaMensualResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.InsigniaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MetricaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MisionResumenResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.ProgresoCategoriaResponse;
import ar.edu.utn.frba.ddsi.front.views.EntregaSeguida;
import ar.edu.utn.frba.ddsi.front.views.EstadoEnVivo;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ResponseBody;
import ar.edu.utn.frba.ddsi.front.views.Filtros;
import ar.edu.utn.frba.ddsi.front.views.ListadoDeEntidades;
import ar.edu.utn.frba.ddsi.front.views.MapaSerializado;
import ar.edu.utn.frba.ddsi.front.views.Opcion;
import ar.edu.utn.frba.ddsi.front.views.GraficoDeDonaciones;
import ar.edu.utn.frba.ddsi.front.views.FotosDeLaDonacion;
import ar.edu.utn.frba.ddsi.front.views.HistorialDeDonacion;
import ar.edu.utn.frba.ddsi.front.views.Seguimiento;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@PreAuthorize("hasRole('DONANTE')")
public class DonanteController {
    private static final int POR_PAGINA = 6;

    private final SesionService sesionService;
    private final DonacionesApiService donacionesApi;
    private final IncentivosApiService incentivosApi;
    private final LogisticaApiService logisticaApi;
    private final NotificacionesApiService notificacionesApi;

    private final CuentaDeGoogleService cuentaDeGoogle;

    public DonanteController(SesionService sesionService,
                             DonacionesApiService donacionesApi,
                             IncentivosApiService incentivosApi,
                             LogisticaApiService logisticaApi,
                             NotificacionesApiService notificacionesApi,
                             CuentaDeGoogleService cuentaDeGoogle) {
        this.cuentaDeGoogle = cuentaDeGoogle;
        this.sesionService = sesionService;
        this.donacionesApi = donacionesApi;
        this.incentivosApi = incentivosApi;
        this.logisticaApi = logisticaApi;
        this.notificacionesApi = notificacionesApi;
    }

    @GetMapping("/mis-donaciones")
    public String misDonaciones(@RequestParam(required = false) String estado,
                                @RequestParam(required = false) List<String> categoria,
                                @RequestParam(required = false) List<String> subcategoria,
                                @RequestParam(defaultValue = "1") int pagina,
                                HttpSession sesion, Model model) {
        Long donanteId = sesionService.personaIdActiva(sesion);
        Filtros filtros = new Filtros(estado, categoria, subcategoria);
        Pagina<DonacionResponse> coincidentes = donacionesApi.donacionesDe(donanteId, ConsultaDeDonaciones.con(filtros)
                .enLaPagina(Paginador.indiceDe(pagina), POR_PAGINA));
        ResumenDeDonaciones resumen = donacionesApi.resumenDe(donanteId);

        model.addAttribute("titulo", "Mis donaciones");
        model.addAttribute("filtros", filtros);
        model.addAttribute("estados", Filtros.ESTADOS);
        model.addAttribute("etiquetasDeEstado", Filtros.ETIQUETAS);
        model.addAttribute("categorias", donacionesApi.categorias());
        model.addAttribute("subcategoriasPorCategoria", this.subcategoriasDe(filtros));
        model.addAttribute("cuantasPorEstado", resumen.porEstadoConTotal());
        model.addAttribute("cuantasPorCategoria", resumen.porCategoria());
        model.addAttribute("cuantasPorSubcategoria", resumen.porSubcategoria());
        model.addAttribute("coincidentes", coincidentes.totalElementos());
        model.addAttribute("paginador", Paginador.de(coincidentes));
        List<DonacionResponse> visibles = coincidentes.contenido();
        model.addAttribute("donaciones", visibles);
        model.addAttribute("historiales", HistorialDeDonacion.de(visibles, donacionesApi::historialDe));
        model.addAttribute("fotos", FotosDeLaDonacion.de(visibles, logisticaApi::entregaDeLaDonacion));
        return "mis-donaciones";
    }

    @GetMapping("/seguimiento")
    public String seguimiento(@RequestParam(required = false) List<Long> siguiendo,
                              HttpSession sesion, Model model) {
        Long donanteId = sesionService.personaIdActiva(sesion);
        List<DonacionResponse> enCamino = this.enCaminoDe(donanteId);
        List<Long> elegidas = this.elegidas(siguiendo, enCamino);
        List<EntregaResponse> entregas = this.entregasDe(enCamino, elegidas);

        model.addAttribute("titulo", "Seguir entregas");
        model.addAttribute("enCamino", enCamino);
        model.addAttribute("elegidas", elegidas);
        model.addAttribute("entregas", entregas);
        model.addAttribute("donacionesPorId", enCamino.stream()
                .collect(Collectors.toMap(DonacionResponse::donacionId, d -> d)));
        model.addAttribute("seguimiento", new Seguimiento(elegidas));
        List<EntregaSeguida> seguidas = this.entregasSeguidas(enCamino, entregas, true);
        model.addAttribute("seguidas", seguidas);
        model.addAttribute("puntosDelMapa", MapaSerializado.json(seguidas.stream()
                .flatMap(seguida -> seguida.puntos().stream()).toList()));
        model.addAttribute("etiquetaDelMapa", "Mapa con los camiones que llevan tus donaciones y las entidades a las que van");
        model.addAttribute("actualizado", EstadoEnVivo.horaDeAhora());
        return "seguimiento";
    }

    // Lo que el mapa de /seguimiento vuelve a pedir cada pocos segundos (js/mapa.js). Las
    // entidades de destino no se mueven: no se vuelven a pedir.
    @GetMapping(value = "/seguimiento/en-vivo", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public EstadoEnVivo seguimientoEnVivo(@RequestParam(required = false) List<Long> siguiendo, HttpSession sesion) {
        Long donanteId = sesionService.personaIdActiva(sesion);
        List<DonacionResponse> enCamino = this.enCaminoDe(donanteId);
        List<Long> elegidas = this.elegidas(siguiendo, enCamino);
        List<EntregaSeguida> seguidas = this.entregasSeguidas(enCamino, this.entregasDe(enCamino, elegidas), false);

        EstadoEnVivo.Constructor estado = EstadoEnVivo.nuevo()
                .huella(enCamino.stream().map(DonacionResponse::donacionId).sorted().toList());
        for (EntregaSeguida seguida : seguidas) {
            estado.puntos(seguida.puntos())
                    .camion(seguida.clave(), seguida.entrega().ubicacionCamion())
                    .huella(seguida.entrega().id() + ":" + seguida.entrega().estado());
        }
        return estado.listo();
    }

    private List<DonacionResponse> enCaminoDe(Long donanteId) {
        return DonacionesApiService.todasLasPaginas(
                ConsultaDeDonaciones.todas().enEstado("EN_TRASLADO"),
                consulta -> donacionesApi.donacionesDe(donanteId, consulta));
    }

    private List<Long> elegidas(List<Long> siguiendo, List<DonacionResponse> enCamino) {
        return siguiendo == null || siguiendo.isEmpty()
                ? enCamino.stream().map(DonacionResponse::donacionId).toList()
                : siguiendo;
    }

    private List<EntregaResponse> entregasDe(List<DonacionResponse> enCamino, List<Long> elegidas) {
        List<EntregaResponse> entregas = new ArrayList<>();
        for (DonacionResponse donacion : enCamino) {
            if (!elegidas.contains(donacion.donacionId())) {
                continue;
            }
            try {
                entregas.add(logisticaApi.entregaDeLaDonacion(donacion.donacionId()));
            } catch (RuntimeException e) {
            }
        }
        return entregas;
    }

    private List<EntregaSeguida> entregasSeguidas(List<DonacionResponse> enCamino, List<EntregaResponse> entregas,
                                                  boolean conEntidades) {
        Map<String, CamionResponse> camiones = logisticaApi.camionesDe(entregas);
        Map<Long, EntidadResponse> entidades = new HashMap<>();
        try {
            if (conEntidades) {
                entidades.putAll(donacionesApi.entidadesPorId(entregas.stream()
                        .map(EntregaResponse::entidadBeneficiariaId).toList()));
            }
        } catch (RuntimeException e) {
        }
        List<EntregaSeguida> seguidas = new ArrayList<>();
        for (EntregaResponse entrega : entregas) {
            enCamino.stream()
                    .filter(d -> entrega.donacionIds() != null && entrega.donacionIds().contains(d.donacionId()))
                    .findFirst()
                    .ifPresent(donacion -> {
                        EntidadResponse entidad = entidades.get(entrega.entidadBeneficiariaId());
                        seguidas.add(new EntregaSeguida(donacion, entrega, camiones.get(entrega.camionId()), entidad));
                    });
        }
        return seguidas;
    }

    @GetMapping("/incentivos")
    public String incentivos(HttpSession sesion, Model model) {
        Long donanteId = sesionService.personaIdActiva(sesion);
        ProgresoCategoriaResponse progreso = this.progresoONada(donanteId);
        model.addAttribute("titulo", "Incentivos");
        model.addAttribute("metricas", this.metricasONada(donanteId));
        model.addAttribute("progreso", progreso);
        List<InsigniaResponse> obtenidas = this.insigniasONada(donanteId);
        model.addAttribute("insignias", obtenidas);
        List<InsigniaResponse> porObtener = new ArrayList<>();
        if (progreso != null) {
            if (progreso.enCurso() != null && progreso.enCurso().recompensa() != null) {
                porObtener.add(progreso.enCurso().recompensa());
            }
            if (progreso.pendientes() != null) {
                progreso.pendientes().stream().map(MisionResumenResponse::recompensa)
                        .filter(Objects::nonNull).forEach(porObtener::add);
            }
        }
        Set<Long> yaVistas = obtenidas.stream().map(InsigniaResponse::id).collect(Collectors.toCollection(HashSet::new));
        model.addAttribute("insigniasPorObtener", porObtener.stream().filter(i -> yaVistas.add(i.id())).toList());
        String mes = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-AR")));
        model.addAttribute("mesActual", Character.toUpperCase(mes.charAt(0)) + mes.substring(1));
        return "incentivos";
    }

    @GetMapping("/mis-entidades")
    public String entidades(@RequestParam(required = false) String buscar,
                            @RequestParam(required = false) String tipo,
                            @RequestParam(defaultValue = "1") int pagina, Model model) {
        model.addAttribute("titulo", "Entidades — DonaTrack");
        model.addAttribute("listado", ListadoDeEntidades.pedir(donacionesApi, buscar, tipo, pagina));
        model.addAttribute("tiposDeEntidad", Opcion.TIPOS_DE_ENTIDAD);
        model.addAttribute("etiquetaDelMapa", "Mapa de la Ciudad de Buenos Aires con las entidades beneficiarias");
        return "entidades-panel";
    }

    @GetMapping("/notificaciones")
    public String notificaciones(@RequestParam(required = false) String tipo,
                                 @RequestParam(defaultValue = "1") int pagina,
                                 HttpSession sesion, Model model) {
        model.addAttribute("titulo", "Notificaciones — DonaTrack");
        BandejaDeNotificaciones.ponerLaDe(model, notificacionesApi, "DONANTE",
                sesionService.personaIdActiva(sesion), tipo, pagina);
        return "notificaciones";
    }

    @GetMapping("/perfil")
    public String perfil(HttpSession sesion, Model model) {
        this.datosDelPerfil(sesionService.personaIdActiva(sesion), model);
        return "perfil";
    }

    @PostMapping("/perfil")
    public String editarPerfil(@Valid @ModelAttribute("perfilForm") PerfilForm perfilForm, BindingResult errores,
                               HttpSession sesion, Model model, RedirectAttributes redireccion) {
        Long donanteId = sesionService.personaIdActiva(sesion);
        DonanteResponse actual = donacionesApi.donante(donanteId);
        boolean esHumana = actual.detalle() != null && actual.detalle().esHumana();
        perfilForm.datosFaltantes(esHumana).forEach((campo, mensaje) -> errores.rejectValue(campo, "error." + campo, mensaje));
        if (!errores.hasErrors()) {
            try {
                donacionesApi.actualizarDonante(actual, perfilForm);
                Avisos.ok(redireccion, "Guardamos tus datos.");
                return "redirect:/perfil";
            } catch (RechazoDelServicioException e) {
                model.addAttribute("errorPerfil", e.getMessage());
            } catch (RuntimeException e) {
                model.addAttribute("errorPerfil", "No pudimos guardar tus datos. Intentá de nuevo en unos minutos.");
            }
        }
        model.addAttribute("abrirModalPerfil", true);
        this.datosDelPerfil(donanteId, model);
        return "perfil";
    }

    private void datosDelPerfil(Long donanteId, Model model) {
        model.addAttribute("titulo", "Mi perfil");
        model.addAttribute("vinculoConGoogle", cuentaDeGoogle.vinculo());
        model.addAttribute("donante", donacionesApi.donante(donanteId));
        model.addAttribute("insignias", this.insigniasONada(donanteId));
        model.addAttribute("metricas", this.metricasONada(donanteId));
        model.addAttribute("grafico", GraficoDeDonaciones.ultimosDoceMeses(this.historicoONada(donanteId)));
        model.addAttribute("progreso", this.progresoONada(donanteId));
        if (!model.containsAttribute("perfilForm")) {
            model.addAttribute("perfilForm", PerfilForm.de((DonanteResponse) model.getAttribute("donante")));
        }
        if (!model.containsAttribute("abrirModalPerfil")) {
            model.addAttribute("abrirModalPerfil", false);
        }
        model.addAttribute("generos", Opcion.GENEROS);
        if (!model.containsAttribute("medioForm")) {
            model.addAttribute("medioForm", new MedioDeContactoForm());
        }
        model.addAttribute("tiposDeMedio", Opcion.MEDIOS_DE_CONTACTO);
    }

    @PostMapping("/perfil/medios-de-contacto")
    public String agregarMedio(@Valid @ModelAttribute("medioForm") MedioDeContactoForm medioForm, BindingResult errores,
                               HttpSession sesion, Model model, RedirectAttributes redireccion) {
        Long donanteId = sesionService.personaIdActiva(sesion);
        if (!errores.hasErrors() && medioForm.problemaDelValor() != null) {
            errores.rejectValue("valor", "error.valor", medioForm.problemaDelValor());
        }
        if (!errores.hasErrors()) {
            try {
                donacionesApi.agregarMedioDeContacto(donanteId, medioForm.getTipo(), medioForm.valorNormalizado());
                Avisos.ok(redireccion, "Agregamos el medio de contacto.");
                return "redirect:/perfil#medios";
            } catch (RechazoDelServicioException e) {
                errores.rejectValue("valor", "error.valor", e.getMessage());
            } catch (RuntimeException e) {
                errores.rejectValue("valor", "error.valor", "No pudimos agregarlo. Intentá de nuevo en unos minutos.");
            }
        }
        this.datosDelPerfil(donanteId, model);
        return "perfil";
    }

    @PostMapping("/perfil/medios-de-contacto/{medioId}/predeterminado")
    public String usarMedio(@PathVariable Long medioId, HttpSession sesion, RedirectAttributes redireccion) {
        this.cambiarMedio(redireccion, "Ahora te avisamos por ahí.",
                () -> donacionesApi.marcarMedioPredeterminado(sesionService.personaIdActiva(sesion), medioId));
        return "redirect:/perfil#medios";
    }

    @PostMapping("/perfil/medios-de-contacto/{medioId}/quitar")
    public String quitarMedio(@PathVariable Long medioId, HttpSession sesion, RedirectAttributes redireccion) {
        this.cambiarMedio(redireccion, "Quitamos el medio de contacto.",
                () -> donacionesApi.quitarMedioDeContacto(sesionService.personaIdActiva(sesion), medioId));
        return "redirect:/perfil#medios";
    }

    private void cambiarMedio(RedirectAttributes redireccion, String siSale, Runnable cambio) {
        try {
            cambio.run();
            Avisos.ok(redireccion, siSale);
        } catch (RechazoDelServicioException e) {
            Avisos.error(redireccion, e.getMessage());
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos cambiar tus medios de contacto. Intentá de nuevo en unos minutos.");
        }
    }

    @PostMapping("/perfil/insignias/{insigniaId}/visibilidad")
    public String cambiarVisibilidad(@PathVariable Long insigniaId, @RequestParam boolean visible,
                                     @RequestParam(defaultValue = "/perfil") String volverA,
                                     HttpSession sesion, RedirectAttributes redireccion) {
        try {
            incentivosApi.cambiarVisibilidad(sesionService.personaIdActiva(sesion), insigniaId, visible);
            Avisos.ok(redireccion, visible
                    ? "Listo: la insignia se ve junto a tu nombre en el ranking."
                    : "Listo: la insignia quedó oculta.");
        } catch (RuntimeException e) {
            Avisos.error(redireccion, "No pudimos cambiar la insignia. Intentá de nuevo en unos minutos.");
        }
        return "/incentivos".equals(volverA) ? "redirect:/incentivos" : "redirect:/perfil";
    }

    private Map<String, List<SubcategoriaResponse>> subcategoriasDe(Filtros filtros) {
        if (!filtros.tieneCategorias()) {
            return Map.of();
        }
        return donacionesApi.subcategorias().stream()
                .filter(s -> filtros.categorias().contains(s.categoriaNombre()))
                .sorted(Comparator.comparing(SubcategoriaResponse::nombre))
                .collect(Collectors.groupingBy(SubcategoriaResponse::categoriaNombre,
                        LinkedHashMap::new, Collectors.toList()));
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

    private ProgresoCategoriaResponse progresoONada(Long donanteId) {
        try {
            return incentivosApi.progreso(donanteId);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private List<InsigniaResponse> insigniasONada(Long donanteId) {
        try {
            return incentivosApi.insignias(donanteId);
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}
