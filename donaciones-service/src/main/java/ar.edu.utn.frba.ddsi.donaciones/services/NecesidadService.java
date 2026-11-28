package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadUpdateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.ResumenNecesidadesResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroNecesidades;
import org.springframework.data.domain.Pageable;

import java.util.Set;

public interface NecesidadService {

    // estados vacío no filtra por estado.
    Pagina<NecesidadResponse> buscar(FiltroNecesidades filtro, Set<EstadoNecesidad> estados, Pageable pagina);

    ResumenNecesidadesResponse resumir(FiltroNecesidades filtro);

    NecesidadResponse findById(Long id);

    NecesidadResponse create(NecesidadCreateRequest request);

    NecesidadResponse update(NecesidadUpdateRequest request);

    void delete(Long id);
}
