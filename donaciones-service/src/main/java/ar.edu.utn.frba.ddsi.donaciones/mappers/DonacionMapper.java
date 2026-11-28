package ar.edu.utn.frba.ddsi.donaciones.mappers;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.HistorialEstadosDonacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.RegistroEstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class DonacionMapper {
    private final NecesidadRepository necesidadRepository;

    public DonacionMapper(NecesidadRepository necesidadRepository) {
        this.necesidadRepository = necesidadRepository;
    }

    public DonacionResponse toResponse(Donacion donacion) {
        if (donacion == null) {
            return null;
        }
        return this.toResponse(donacion, necesidadRepository.findByDonacionAsignada(donacion.getId())
                .map(Necesidad::getEntidadNecesitada)
                .orElse(null));
    }

    public List<DonacionResponse> toResponses(List<Donacion> donaciones) {
        Map<Long, EntidadBeneficiaria> entidades = necesidadRepository.entidadesDeLasDonaciones(
                donaciones.stream().map(Donacion::getId).toList());
        return donaciones.stream()
                .map(donacion -> this.toResponse(donacion, entidades.get(donacion.getId())))
                .toList();
    }

    private DonacionResponse toResponse(Donacion donacion, EntidadBeneficiaria entidad) {

        List<BienDonadoResponse> bienesMapped = new ArrayList<>();
        if (donacion.getBienes() != null) {
            bienesMapped = donacion.getBienes().stream()
                    .map(this::toBienDonadoResponse)
                    .toList();
        }

        Subcategoria subcategoria = donacion.getSubcategoria();
        List<RegistroEstadoDonacion> historial = donacion.getHistorialEstados();

        return new DonacionResponse(
                donacion.getId(),
                donacion.getDonante() != null ? donacion.getDonante().getId() : null,
                donacion.getDonante() != null ? donacion.getDonante().nombreParaMostrar() : null,
                subcategoria != null ? subcategoria.getId() : null,
                subcategoria != null ? subcategoria.getNombre() : null,
                subcategoria != null && subcategoria.getCategoria() != null
                        ? subcategoria.getCategoria().getNombre() : null,
                donacion.getDescripcion(),
                bienesMapped,
                donacion.getFechaVencimiento(),
                donacion.getEstadoFisico() != null ? donacion.getEstadoFisico().name() : null,
                donacion.getEstadoActual() != null ? donacion.getEstadoActual().estado().name() : null,
                historial != null && !historial.isEmpty() ? historial.getFirst().fecha() : null,
                donacion.getEstadoActual() != null ? donacion.getEstadoActual().fecha() : null,
                entidad != null ? entidad.getId() : null,
                entidad != null ? entidad.getRazonSocial() : null
        );
    }

    public HistorialEstadosDonacionResponse toHistorialResponse(RegistroEstadoDonacion registro) {
        if (registro == null) {
            return null;
        }
        return new HistorialEstadosDonacionResponse(
                registro.estado(),
                registro.fecha(),
                registro.motivo(),
                registro.responsable(),
                registro.rolDelResponsable()
        );
    }

    private BienDonadoResponse toBienDonadoResponse(BienDonado bienDonado) {
        if (bienDonado == null) {
            return null;
        }
        return new BienDonadoResponse(
                bienDonado.getCantidad(),
                bienDonado.getUnidad(),
                bienDonado.getBien() != null ? bienDonado.getBien().getDescripcion() : "",
                bienDonado.getFoto()
        );
    }
}
