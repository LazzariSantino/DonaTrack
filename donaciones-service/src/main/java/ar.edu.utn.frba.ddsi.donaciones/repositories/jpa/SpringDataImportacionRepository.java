package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.importadores.ImportacionDeDonantes;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataImportacionRepository extends JpaRepository<ImportacionDeDonantes, Long> {
    Optional<ImportacionDeDonantes> findFirstByOrderByIdDesc();
}
