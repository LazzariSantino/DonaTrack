package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.portada.Destacado;

import java.util.List;
import java.util.Optional;

public interface DestacadoRepository {
    List<Destacado> todos();

    boolean existsDeLaDonacion(Long donacionId);

    Optional<Destacado> findById(Long id);

    Destacado save(Destacado destacado);

    void delete(Destacado destacado);
}
