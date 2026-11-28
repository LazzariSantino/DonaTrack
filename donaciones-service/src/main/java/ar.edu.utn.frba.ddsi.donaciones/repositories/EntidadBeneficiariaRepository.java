package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface EntidadBeneficiariaRepository {
    List<EntidadBeneficiaria> findAll();

    Page<EntidadBeneficiaria> buscar(FiltroEntidades filtro, Pageable pagina);

    long contar(FiltroEntidades filtro);

    Optional<EntidadBeneficiaria> findById(Long id);

    EntidadBeneficiaria save(EntidadBeneficiaria donante);

    void delete(EntidadBeneficiaria donante);

    boolean existsByRazonSocial(String razonSocial);
}
