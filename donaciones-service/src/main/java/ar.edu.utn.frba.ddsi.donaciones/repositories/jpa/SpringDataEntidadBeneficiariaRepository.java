package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SpringDataEntidadBeneficiariaRepository extends JpaRepository<EntidadBeneficiaria, Long>,
        JpaSpecificationExecutor<EntidadBeneficiaria> {
    boolean existsByRazonSocial(String razonSocial);
}
