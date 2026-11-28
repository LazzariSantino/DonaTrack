package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface NecesidadRepository {

    List<Necesidad> findAll();

    Page<Necesidad> buscar(FiltroNecesidades filtro, Pageable pagina);

    List<Necesidad> buscar(FiltroNecesidades filtro, Sort orden);

    Optional<Necesidad> findById(Long id);

    Necesidad save(Necesidad necesidad);

    void delete(Necesidad necesidad);

    List<Necesidad> findNecesidadesBySubcategoriaId(Long id);

    Optional<Necesidad> findByDonacionAsignada(Long donacionId);

    // La entidad a la que quedó asignada cada donación, en una sola consulta.
    Map<Long, EntidadBeneficiaria> entidadesDeLasDonaciones(Collection<Long> donacionIds);
}