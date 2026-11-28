package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.DonacionRecibidaResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadConContactoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadUpdateRequest;
import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.ResumenEntidadesResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroEntidades;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/donaciones-service/entidades")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class EntidadBeneficiariaController {
    private static final Sort ORDEN = Sort.by("razonSocial").and(Sort.by("id"));

    private final EntidadBeneficiariaService entidadBeneficiariaService;

    public EntidadBeneficiariaController(EntidadBeneficiariaService entidadBeneficiariaService) {
        this.entidadBeneficiariaService = entidadBeneficiariaService;
    }

    @GetMapping
    public Pagina<EntidadResponse> buscar(@RequestParam(required = false) String buscar,
                                          @RequestParam(required = false) String tipo,
                                          @RequestParam(required = false) List<Long> ids,
                                          @RequestParam(defaultValue = "false") boolean sinUbicar,
                                          @PageableDefault(size = 20) Pageable pagina) {
        return entidadBeneficiariaService.buscar(filtro(buscar, tipo, ids, sinUbicar),
                PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), ORDEN));
    }

    @GetMapping("/resumen")
    public ResumenEntidadesResponse resumen(@RequestParam(required = false) String buscar,
                                            @RequestParam(defaultValue = "false") boolean sinUbicar) {
        return entidadBeneficiariaService.resumir(filtro(buscar, null, null, sinUbicar));
    }

    private static FiltroEntidades filtro(String buscar, String tipo, List<Long> ids, boolean sinUbicar) {
        TipoEntidad tipoBuscado = tipo == null || tipo.isBlank() ? null : Enums.valorDe(TipoEntidad.class, tipo, "tipo");
        return new FiltroEntidades(buscar, tipoBuscado, ids, sinUbicar);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#id)")
    public EntidadResponse getById(@PathVariable Long id) {
        return entidadBeneficiariaService.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
    @ResponseStatus(HttpStatus.CREATED)
    public EntidadResponse create(@RequestBody EntidadCreateRequest request) {
        return entidadBeneficiariaService.create(request);
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#request.id())")
    public EntidadResponse update(@RequestBody EntidadUpdateRequest request) {
        return entidadBeneficiariaService.update(request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#id)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        entidadBeneficiariaService.deleteById(id);
    }

    @DeleteMapping("/{id}/alta-incompleta")
    @PreAuthorize("hasRole('SERVICIO')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarAltaIncompleta(@PathVariable Long id) {
        entidadBeneficiariaService.eliminarAltaIncompleta(id);
    }

    @PostMapping("/{idEntidad}/recepciones")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#idEntidad)")
    public DonacionRecibidaResponse recibirDonacion(@PathVariable Long idEntidad, @RequestParam Long idDonacion){
        return entidadBeneficiariaService.recibirDonacion(idEntidad, idDonacion);
    }

    // Uso interno: lo consume notificaciones-service.
    @PostMapping("/contactos-batch")
    public List<EntidadConContactoResponse> getContactosPorEntidades(@RequestBody List<Long> entidadesIds) {
        return entidadBeneficiariaService.obtenerContactosPorEntidades(entidadesIds);
    }
}