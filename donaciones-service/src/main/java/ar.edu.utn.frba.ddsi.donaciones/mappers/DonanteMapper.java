package ar.edu.utn.frba.ddsi.donaciones.mappers;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.CargaDonacionResumenResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaJuridica;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DonanteMapper {

    public DonanteResponse toResponse(Donante donante) {
        DetalleDonante detalleMapped = null;

        if (donante instanceof PersonaHumana humana) {
            detalleMapped = new DetallePersonaHumana(
                    humana.getNombre(),
                    humana.getApellido(),
                    humana.getFechaDeNacimiento(),
                    humana.getDocumento() != null ? humana.getDocumento().tipo().name() : null,
                    humana.getDocumento() != null ? humana.getDocumento().numeroFormateado() : null,
                    humana.getGenero() != null ? humana.getGenero().name() : null,
                    humana.getDireccion() != null ? humana.getDireccion().calle() : null,
                    humana.getDireccion() != null ? humana.getDireccion().altura() : 0,
                    humana.getDireccion() != null ? humana.getDireccion().piso() : null,
                    humana.getDireccion() != null ? humana.getDireccion().departamento() : null,
                    humana.getDireccion() != null ? humana.getDireccion().localidad() : null,
                    humana.getDireccion() != null ? humana.getDireccion().provincia() : null,
                    humana.getDireccion() != null ? humana.getDireccion().codPostal() : null
            );
        } else if (donante instanceof PersonaJuridica juridica) {
            List<RepresentanteResponse> representantesMapped = new ArrayList<>();
            if (juridica.getRepresentantes() != null) {
                representantesMapped = juridica.getRepresentantes().stream()
                        .map(r -> new RepresentanteResponse(
                                r.getNombre(),
                                r.getApellido(),
                                r.getMedioDeContacto() != null ? r.getMedioDeContacto().getValor() : null
                        )).toList();
            }

            detalleMapped = new DetallePersonaJuridica(
                    juridica.getRazonSocial(),
                    juridica.getTipo() != null ? juridica.getTipo().name() : null,
                    juridica.getRubro() != null ? juridica.getRubro().getNombre() : null,
                    juridica.cuitFormateado(),
                    representantesMapped
            );
        }

        List<CargaDonacionResumenResponse> donacionesMapped = new ArrayList<>();
        if (donante.getDonaciones() != null) {
            donacionesMapped = donante.getDonaciones().stream()
                    .map(d -> {
                        List<BienDonadoResponse> bienesMapped = new ArrayList<>();
                        if (d.getBienes() != null) {
                            bienesMapped = d.getBienes().stream()
                                    .map(b -> new BienDonadoResponse(
                                            b.getCantidad(),
                                            b.getUnidad(),
                                            b.getBien() != null ? b.getBien().getDescripcion() : null,
                                            b.getFoto()
                                    ))
                                    .toList();
                        }
                        return new CargaDonacionResumenResponse(
                                d.getId(),
                                d.getDescripcion(),
                                d.getFechaDeCarga(),
                                bienesMapped
                        );
                    })
                    .toList();
        }

        List<MedioDeContactoResponse> medios = donante.getContactosDisponibles().stream()
                .map(medio -> new MedioDeContactoResponse(medio.getId(), medio.getTipo(), medio.getValor(),
                        medio.equals(donante.getMedioPredeterminado())))
                .toList();

        return new DonanteResponse(
                donante.getId(),
                donante.getMedioPredeterminado() != null ? donante.getMedioPredeterminado().getValor() : null,
                detalleMapped,
                donacionesMapped,
                medios
        );
    }
}
