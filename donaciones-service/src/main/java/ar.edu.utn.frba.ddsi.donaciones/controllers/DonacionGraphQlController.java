package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.config.PermisosDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.FiltroDonacionesInput;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.OrdenDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.RegistroEstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Consulta de donaciones por GraphQL (ver resources/graphql/donaciones.graphqls). Quien
// consulta elige los filtros y los campos: lo que no pide no se calcula. La entidad
// beneficiaria, por ejemplo, se busca sólo si se pide y en una sola consulta por página.
@Controller
public class DonacionGraphQlController {

    private static final int TAMANIO_MAXIMO = 100;

    private final DonacionService donacionService;
    private final PermisosDonaciones permisos;

    public DonacionGraphQlController(DonacionService donacionService, PermisosDonaciones permisos) {
        this.donacionService = donacionService;
        this.permisos = permisos;
    }

    // Cada uno ve lo suyo: un donante, sus donaciones; una entidad, las que tiene asignadas.
    @QueryMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO')"
            + " or (#filtro != null and @permisos.esDonante(#filtro.donanteId()))"
            + " or (#filtro != null and @permisos.esEntidad(#filtro.entidadId()))")
    public Pagina<Donacion> donaciones(@Argument FiltroDonacionesInput filtro, @Argument int pagina,
                                       @Argument int tamanio, @Argument OrdenDonaciones orden) {
        if (pagina < 0 || tamanio < 1 || tamanio > TAMANIO_MAXIMO) {
            throw new IllegalArgumentException("pagina tiene que ser 0 o más y tamanio, de 1 a " + TAMANIO_MAXIMO);
        }
        Page<Donacion> encontradas = donacionService.buscarDonaciones(FiltroDonacionesInput.aFiltro(filtro),
                PageRequest.of(pagina, tamanio, orden.orden()));
        return Pagina.de(encontradas.getContent(), encontradas.getNumber(), encontradas.getSize(),
                encontradas.getTotalElements());
    }

    @QueryMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosDonaciones.esDuenioDeDonacion(#id)"
            + " or @permisosDonaciones.esEntidadDestinataria(#id)")
    public Donacion donacion(@Argument Long id) {
        return donacionService.buscarDonacion(id).orElse(null);
    }

    @SchemaMapping(typeName = "Donacion")
    public String codigo(Donacion donacion) {
        return "DON-" + donacion.getId();
    }

    @SchemaMapping(typeName = "Donacion")
    public EstadoDonacion estado(Donacion donacion) {
        return donacion.getEstadoActual().estado();
    }

    @SchemaMapping(typeName = "Donacion")
    public LocalDateTime fechaDeAlta(Donacion donacion) {
        return donacion.getHistorialEstados().getFirst().fecha();
    }

    @SchemaMapping(typeName = "Donacion")
    public LocalDateTime fechaUltimoEstado(Donacion donacion) {
        return donacion.getEstadoActual().fecha();
    }

    @SchemaMapping(typeName = "Donacion")
    public Categoria categoria(Donacion donacion) {
        return donacion.getSubcategoria().getCategoria();
    }

    @SchemaMapping(typeName = "Donacion")
    public List<RegistroEstadoDonacion> historial(Donacion donacion) {
        return donacion.getHistorialEstados();
    }

    @SchemaMapping(typeName = "RegistroDeEstado")
    public String responsable(RegistroEstadoDonacion registro) {
        return permisos.veQuienHizoCadaCambio() ? registro.responsable() : null;
    }

    @BatchMapping(typeName = "Donacion")
    public Map<Donacion, EntidadBeneficiaria> entidadBeneficiaria(List<Donacion> donaciones) {
        Map<Long, EntidadBeneficiaria> porDonacion = donacionService.entidadesDeLasDonaciones(
                donaciones.stream().map(Donacion::getId).toList());
        Map<Donacion, EntidadBeneficiaria> entidades = new LinkedHashMap<>();
        donaciones.stream()
                .filter(d -> porDonacion.containsKey(d.getId()))   // sin asignar: queda en null
                .forEach(d -> entidades.put(d, porDonacion.get(d.getId())));
        return entidades;
    }

    @SchemaMapping(typeName = "BienDonado")
    public String descripcion(BienDonado bien) {
        return bien.getBien() != null ? bien.getBien().getDescripcion() : null;
    }

    @SchemaMapping(typeName = "Donante")
    public String nombre(Donante donante) {
        return donante.nombreParaMostrar();
    }
}
