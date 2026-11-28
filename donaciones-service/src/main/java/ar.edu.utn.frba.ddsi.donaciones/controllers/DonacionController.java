package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.config.PermisosDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/donaciones-service/donaciones")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class DonacionController {

    // Sólo se puede ordenar por estos campos: ordenar por cualquier propiedad expondría
    // el modelo interno y permitiría consultas costosas.
    private static final Set<String> ORDENES_PERMITIDOS = Set.of("id", "fechaVencimiento");
    private static final Sort ORDEN_POR_DEFECTO = Sort.by(Sort.Direction.DESC, "id");

    private final DonacionService donacionService;
    private final PermisosDonaciones permisos;

    public DonacionController(DonacionService donacionService, PermisosDonaciones permisos) {
        this.donacionService = donacionService;
        this.permisos = permisos;
    }

    // Listados paginados: ?page=0&size=20&sort=id,desc, más los filtros opcionales.
    @GetMapping
    public Pagina<DonacionResponse> buscar(@RequestParam(required = false) String estado,
                                           @RequestParam(required = false) List<String> categoria,
                                           @RequestParam(required = false) List<String> subcategoria,
                                           @RequestParam(required = false) Boolean asignada,
                                           @RequestParam(required = false) List<Long> ids,
                                           @RequestParam(required = false) String texto,
                                           @PageableDefault(size = 20) Pageable pagina) {
        return donacionService.buscar(filtro(estado, categoria, subcategoria, asignada, ids, texto), conOrdenSeguro(pagina));
    }

    @GetMapping("/por-donante/{donanteId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#donanteId)")
    public Pagina<DonacionResponse> buscarDelDonante(@PathVariable Long donanteId,
                                                     @RequestParam(required = false) String estado,
                                                     @RequestParam(required = false) List<String> categoria,
                                                     @RequestParam(required = false) List<String> subcategoria,
                                                     @RequestParam(required = false) Boolean asignada,
                                                     @RequestParam(required = false) List<Long> ids,
                                                     @RequestParam(required = false) String texto,
                                                     @PageableDefault(size = 20) Pageable pagina) {
        return donacionService.buscar(filtro(estado, categoria, subcategoria, asignada, ids, texto).delDonante(donanteId),
                conOrdenSeguro(pagina));
    }

    @GetMapping("/por-entidad/{entidadId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#entidadId)")
    public Pagina<DonacionResponse> buscarDeLaEntidad(@PathVariable Long entidadId,
                                                      @RequestParam(required = false) String estado,
                                                      @RequestParam(required = false) List<String> categoria,
                                                      @RequestParam(required = false) List<String> subcategoria,
                                                      @RequestParam(required = false) Boolean asignada,
                                                      @RequestParam(required = false) List<Long> ids,
                                                      @RequestParam(required = false) String texto,
                                                      @PageableDefault(size = 20) Pageable pagina) {
        return donacionService.buscar(filtro(estado, categoria, subcategoria, asignada, ids, texto).deLaEntidad(entidadId),
                conOrdenSeguro(pagina));
    }

    // Conteos para paneles y filtros, sin traer las donaciones.
    @GetMapping("/resumen")
    public ResumenDonacionesResponse resumen() {
        return donacionService.resumir(FiltroDonaciones.ninguno());
    }

    @GetMapping("/por-donante/{donanteId}/resumen")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#donanteId)")
    public ResumenDonacionesResponse resumenDelDonante(@PathVariable Long donanteId) {
        return donacionService.resumir(FiltroDonaciones.ninguno().delDonante(donanteId));
    }

    @GetMapping("/por-entidad/{entidadId}/resumen")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#entidadId)")
    public ResumenDonacionesResponse resumenDeLaEntidad(@PathVariable Long entidadId) {
        return donacionService.resumir(FiltroDonaciones.ninguno().deLaEntidad(entidadId));
    }

    private static FiltroDonaciones filtro(String estado, List<String> categorias, List<String> subcategorias,
                                           Boolean asignada, List<Long> ids, String texto) {
        List<EstadoDonacion> estados = estado == null || estado.isBlank() ? null
                : List.of(Enums.valorDe(EstadoDonacion.class, estado, "estado"));
        return new FiltroDonaciones(estados, categorias, subcategorias, asignada, ids, texto, null, null, null, null);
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

    @GetMapping("/lote")
    public List<DonacionResponse> lote(@RequestParam List<Long> ids) {
        return ids.stream().distinct().map(donacionService::findById).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosDonaciones.esDuenioDeDonacion(#id)"
            + " or @permisosDonaciones.esEntidadDestinataria(#id)")
    public DonacionResponse getById(@PathVariable Long id) {
        return donacionService.findById(id);
    }

    @GetMapping("/pendientes-planificacion")
    public List<DonacionParaPlanificarResponse> getPendientesPlanificacion() {
        return donacionService.obtenerDonacionesParaPlanificacion();
    }

    @GetMapping("/pendientes-planificacion/pagina")
    public List<DonacionParaPlanificarResponse> getPendientesPlanificacionPaginada(
            @PageableDefault(size = 100) Pageable pageable) {
        return donacionService.obtenerDonacionesParaPlanificacion(pageable);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esDonante(#request.donanteId())")
    @ResponseStatus(HttpStatus.CREATED)
    public List<DonacionResponse> create(@RequestBody CargaDonacionCreateRequest request) {
        return donacionService.create(request);
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosDonaciones.esDuenioDeDonacion(#request.id())")
    public DonacionResponse update(@RequestBody DonacionUpdateRequest request) {
        return donacionService.update(request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosDonaciones.esDuenioDeDonacion(#id)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        donacionService.deleteById(id);
    }

    @PostMapping("/lista-para-entregar/{id}")
    public DonacionResponse listaParaEntregar(@PathVariable Long id) {
        return donacionService.listaParaEntregar(id);
    }

    @PostMapping("/iniciar-traslado/{id}")
    public DonacionResponse iniciarTraslado(@PathVariable Long id) {
        return donacionService.iniciarTraslado(id);
    }

    @PostMapping("/entrega-fallida/{id}")
    public DonacionResponse entregaFallida(@PathVariable Long id, @RequestBody EntregaFallidaRequest request) {
        return donacionService.entregaFallida(id, request);
    }

    @PostMapping("/marcar-vencida/{id}")
    public DonacionResponse marcarComoVencida(@PathVariable Long id) {
        return donacionService.marcarComoVencida(id);
    }

    @PostMapping("/volver-a-deposito/{id}")
    public DonacionResponse volverADeposito(@PathVariable Long id, @RequestParam(required = false) String motivo) {
        return donacionService.volverADeposito(id, motivo);
    }

    // Uso interno: lo consume notificaciones-service.
    @PostMapping("/contactos-batch")
    public List<DonacionConContactoResponse> getContactosPorDonaciones(@RequestBody List<Long> donacionIds) {
        return donacionService.obtenerContactosPorDonaciones(donacionIds);
    }

    @GetMapping("/historial/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosDonaciones.esDuenioDeDonacion(#id)"
            + " or @permisosDonaciones.esEntidadDestinataria(#id)")
    public List<HistorialEstadosDonacionResponse> obtenerHistorial(@PathVariable Long id) {
        List<HistorialEstadosDonacionResponse> historial = donacionService.obtenerHistorialEstados(id);
        return permisos.veQuienHizoCadaCambio() ? historial
                : historial.stream().map(HistorialEstadosDonacionResponse::sinUsuario).toList();
    }
}
