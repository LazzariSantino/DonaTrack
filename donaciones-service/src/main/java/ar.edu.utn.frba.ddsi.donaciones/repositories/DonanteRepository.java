package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DonanteRepository {

    List<Donante> findAll();

    Page<Donante> findAll(Pageable pagina);

    Optional<Donante> findById(Long id);

    Donante save(Donante donante);

    void delete(Donante donante);

    List<Long> findIdsDeInactivos();

    List<Donante> findAltasDesde(LocalDateTime desde);

    boolean existsByDocumento(Documento documento);

    Optional<Donante> findByDocumento(Documento documento);

    Optional<Donante> findByEmail(String email);

    List<Donante> buscar(String texto, int maximo);

    long contarCoincidencias(String texto);
}