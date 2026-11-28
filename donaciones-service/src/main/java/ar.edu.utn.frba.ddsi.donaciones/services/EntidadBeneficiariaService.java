package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionAsignadaRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.*;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroEntidades;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface EntidadBeneficiariaService {
    Pagina<EntidadResponse> buscar(FiltroEntidades filtro, Pageable pagina);

    ResumenEntidadesResponse resumir(FiltroEntidades filtro);

    EntidadResponse findById(Long id);

    EntidadResponse create(EntidadCreateRequest request);

    EntidadResponse update(EntidadUpdateRequest request);

    void deleteById(Long id);

    void eliminarAltaIncompleta(Long id);

    NecesidadAsignadaResponse asignarDonacion(DonacionAsignadaRequest request);

    DonacionRecibidaResponse recibirDonacion(Long idEntidad, Long idDonacion);

    // Para el envío de notificaciones (contacto de la entidad beneficiaria)
    List<EntidadConContactoResponse> obtenerContactosPorEntidades(List<Long> entidadesIds);
}
