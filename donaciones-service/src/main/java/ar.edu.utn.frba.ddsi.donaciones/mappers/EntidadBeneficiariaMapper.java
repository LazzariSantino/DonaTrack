package ar.edu.utn.frba.ddsi.donaciones.mappers;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.AsignacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadAsignadaResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EntidadBeneficiariaMapper {
    private final DonacionMapper donacionMapper;

    public EntidadBeneficiariaMapper(DonacionMapper donacionMapper) {
        this.donacionMapper = donacionMapper;
    }

    public EntidadResponse toResponse(EntidadBeneficiaria entidad) {
        if (entidad == null) return null;

        List<DonacionResponse> donaciones = entidad.getDonacionesRecibidas().stream()
                .map(this::toDonacionResponse)
                .toList();

        List<String> correos = List.copyOf(entidad.getCorreosPersonasRepresentantes());


        String calle = "";
        int altura = 0;
        Integer piso = null;
        String departamento = null;
        String localidad = null;
        String provincia = null;
        String codPostal = null;


        if (entidad.getDireccion() != null) {
            calle = entidad.getDireccion().calle();
            altura = entidad.getDireccion().altura();
            piso = entidad.getDireccion().piso();
            departamento = entidad.getDireccion().departamento();
            localidad = entidad.getDireccion().localidad();
            provincia = entidad.getDireccion().provincia();
            codPostal = entidad.getDireccion().codPostal();
        }

        return new EntidadResponse(
                entidad.getId(),
                entidad.getTipo() != null ? entidad.getTipo().name() : null,
                entidad.getRazonSocial(),
                calle,
                altura,
                piso,
                departamento,
                localidad,
                provincia,
                codPostal,
                entidad.getMedioDeContacto() != null ? entidad.getMedioDeContacto().getValor() : null,
                correos,
                entidad.getLatitud(),
                entidad.getLongitud(),
                donaciones,
                entidad.getMedioDeContacto() != null ? entidad.getMedioDeContacto().getTipo() : null
        );
    }

    public DonacionResponse toDonacionResponse(Donacion donacion) {
        return donacionMapper.toResponse(donacion);
    }

    public BienDonadoResponse toBienDonadoResponse(BienDonado bienDonado) {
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

    public NecesidadAsignadaResponse toAsignadaResponse(Necesidad necesidad) {
        if (necesidad == null) return null;

        List<AsignacionResponse> asignaciones = necesidad.getAsignaciones().stream()
                .map(a -> new AsignacionResponse(toDonacionResponse(a.getDonacion()), a.getFechaDeAsignacion()))
                .toList();

        return new NecesidadAsignadaResponse(
                necesidad.getId(),
                necesidad.getSubcategoria() != null ? necesidad.getSubcategoria().getId() : null,
                necesidad.getDescripcion(),
                asignaciones,
                necesidad.getCantidadRequerida(),
                necesidad.cantidadEnCamino(),
                necesidad.cantidadPorAsignar(),
                necesidad.getEntidadNecesitada() != null ? necesidad.getEntidadNecesitada().getRazonSocial() : null
        );
    }
}
