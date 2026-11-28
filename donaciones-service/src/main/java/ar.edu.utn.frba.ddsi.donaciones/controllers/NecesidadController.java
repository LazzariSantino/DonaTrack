package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;


import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingDeDonacionResponse;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionAsignadaRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadAsignadaResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingIndividualResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.OrigenEjecucion;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadUpdateRequest;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import ar.edu.utn.frba.ddsi.donaciones.services.MatchmakingService;
import ar.edu.utn.frba.ddsi.donaciones.services.NecesidadService;
import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.ResumenNecesidadesResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.converters.TipoNecesidadConverter;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroNecesidades;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/donaciones-service/necesidades")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class NecesidadController {
    // Sólo se puede ordenar por estos campos, como en el listado de donaciones.
    private static final Set<String> ORDENES_PERMITIDOS = Set.of("id", "cantidadRequerida");
    private static final Sort ORDEN_POR_DEFECTO = Sort.by(Sort.Direction.DESC, "id");

    private final NecesidadService necesidadService;
    private final EntidadBeneficiariaService entidadBeneficiariaService;
    private final MatchmakingService matchmakingService;

    public NecesidadController(NecesidadService necesidadService,
                               EntidadBeneficiariaService entidadBeneficiariaService,
                               MatchmakingService matchmakingService) {
        this.necesidadService = necesidadService;
        this.entidadBeneficiariaService = entidadBeneficiariaService;
        this.matchmakingService = matchmakingService;
    }

    @GetMapping("/rankings")
    public List<RankingDeDonacionResponse> rankings(@RequestParam List<Long> ids) {
        return ids.stream().distinct().flatMap(id -> this.rankingSiHay(id).stream()).toList();
    }

    private java.util.Optional<RankingDeDonacionResponse> rankingSiHay(Long id) {
        try {
            return java.util.Optional.of(new RankingDeDonacionResponse(id, matchmakingService.getRankingAsignacion(id)));
        } catch (ResourceNotFoundException e) {
            return java.util.Optional.empty();
        }
    }

    @GetMapping("/ranking/{donacionId}")
    public RankingResponse getRanking(@PathVariable Long donacionId) {
        return matchmakingService.getRankingAsignacion(donacionId);
    }

    // El ranking de una sola donación se calcula en el momento: es una sola donación contra
    // las necesidades de su subcategoría, y el admin la está mirando.
    @PostMapping("/ranking/{donacionId}")
    public RankingResponse calcularRanking(@PathVariable Long donacionId) {
        return matchmakingService.calcularRanking(donacionId);
    }

    @PostMapping("/asignar-donacion")
    public NecesidadAsignadaResponse asignarDonacion(@RequestBody DonacionAsignadaRequest evento) {
        return entidadBeneficiariaService.asignarDonacion(evento);
    }

    @GetMapping("/algoritmo-asignacion/{donacionId}")
    public RankingIndividualResponse ejecutarAlgoritmoAsignacion(
            @PathVariable Long donacionId,
            @RequestParam Long algoritmoId) {
        return matchmakingService.ejecutarAlgoritmoAsignacion(donacionId, algoritmoId);
    }

    // Recalcula todo el depósito en segundo plano y responde enseguida; el scheduler hace lo
    // mismo en el horario de MATCHMAKING_CRON.
    @PostMapping("/calcular-rankings")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, Object> calcularRankings() {
        boolean lanzado = matchmakingService.ejecutarFiltradorEnSegundoPlano(OrigenEjecucion.MANUAL);
        return Map.of("lanzado", lanzado,
                "mensaje", lanzado ? "El matchmaking empezó a correr en segundo plano"
                        : "Ya había un matchmaking en curso");
    }

    @GetMapping("/matchmaking/en-curso")
    public Map<String, Boolean> matchmakingEnCurso() {
        return Map.of("enCurso", matchmakingService.estaEnCurso());
    }

    @GetMapping("/matchmaking/parametros")
    public ParametrosMatchmaking parametrosDelMatchmaking() {
        return matchmakingService.parametros();
    }

    @PutMapping("/matchmaking/parametros")
    @PreAuthorize("hasRole('ADMIN')")
    public ParametrosMatchmaking actualizarParametrosDelMatchmaking(@RequestBody ParametrosMatchmaking parametros) {
        return matchmakingService.actualizarParametros(parametros);
    }

    // Listados paginados: ?page=0&size=20&sort=id,desc, más los filtros opcionales.
    // El de todas las entidades es para el admin; cada entidad pide sólo las suyas.
    @GetMapping()
    public Pagina<NecesidadResponse> buscar(@RequestParam(required = false) String tipo,
                                            @RequestParam(required = false) List<String> estado,
                                            @RequestParam(required = false) List<String> subcategoria,
                                            @RequestParam(required = false) List<Long> ids,
                                            @PageableDefault(size = 20) Pageable pagina) {
        return necesidadService.buscar(filtro(tipo, subcategoria, ids), estados(estado), conOrdenSeguro(pagina));
    }

    @GetMapping("/por-entidad/{entidadId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#entidadId)")
    public Pagina<NecesidadResponse> buscarDeLaEntidad(@PathVariable Long entidadId,
                                                       @RequestParam(required = false) String tipo,
                                                       @RequestParam(required = false) List<String> estado,
                                                       @RequestParam(required = false) List<String> subcategoria,
                                                       @RequestParam(required = false) String texto,
                                                       @RequestParam(required = false) String vigencia,
                                                       @PageableDefault(size = 20) Pageable pagina) {
        return necesidadService.buscar(filtro(tipo, subcategoria, null).deLaEntidad(entidadId).conTexto(texto)
                        .en(vigencia == null || vigencia.isBlank() ? null
                                : Enums.valorDe(FiltroNecesidades.Vigencia.class, vigencia, "vigencia")),
                estados(estado), conOrdenSeguro(pagina));
    }

    // Conteos para paneles, sin traer las necesidades.
    @GetMapping("/resumen")
    public ResumenNecesidadesResponse resumen() {
        return necesidadService.resumir(FiltroNecesidades.ninguno());
    }

    @GetMapping("/por-entidad/{entidadId}/resumen")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#entidadId)")
    public ResumenNecesidadesResponse resumenDeLaEntidad(@PathVariable Long entidadId) {
        return necesidadService.resumir(FiltroNecesidades.ninguno().deLaEntidad(entidadId));
    }

    private static FiltroNecesidades filtro(String tipo, List<String> subcategorias, List<Long> ids) {
        TipoNecesidad tipoBuscado = tipo == null || tipo.isBlank() ? null
                : new TipoNecesidadConverter().convertToEntityAttribute(
                        Enums.valorDe(TipoBuscado.class, tipo, "tipo").name());
        return new FiltroNecesidades(null, tipoBuscado, subcategorias, ids);
    }

    private static Set<EstadoNecesidad> estados(List<String> estados) {
        if (estados == null) {
            return Set.of();
        }
        return estados.stream()
                .filter(estado -> !estado.isBlank())
                .map(estado -> Enums.valorDe(EstadoNecesidad.class, estado, "estado"))
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Pageable conOrdenSeguro(Pageable pagina) {
        Sort orden = Sort.by(pagina.getSort().stream()
                .filter(o -> ORDENES_PERMITIDOS.contains(o.getProperty()))
                .toList());
        if (orden.isUnsorted()) {
            orden = ORDEN_POR_DEFECTO;
        } else if (orden.getOrderFor("id") == null) {
            orden = orden.and(Sort.by("id"));   // desempate estable entre páginas
        }
        return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), orden);
    }

    // Los valores que acepta ?tipo=, para que un valor inválido dé 400 con las opciones.
    private enum TipoBuscado { EXTRAORDINARIA, RECURRENTE }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public NecesidadResponse getNecesidadById(@PathVariable Long id) {
        return necesidadService.findById(id);
    }

    @PostMapping()
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#request.entidadBeneficiariaId())")
    @ResponseStatus(HttpStatus.CREATED)
    public NecesidadResponse createNecesidad(@RequestBody NecesidadCreateRequest request) {
        return necesidadService.create(request);
    }

    @PutMapping()
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosDonaciones.esDuenioDeNecesidad(#request.id())")
    public NecesidadResponse updateNecesidad(@RequestBody NecesidadUpdateRequest request) {
        return necesidadService.update(request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosDonaciones.esDuenioDeNecesidad(#id)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNecesidad(@PathVariable Long id) {
        necesidadService.delete(id);
    }
}