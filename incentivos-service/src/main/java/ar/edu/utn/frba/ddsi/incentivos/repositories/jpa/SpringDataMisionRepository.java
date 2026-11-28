package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataMisionRepository extends JpaRepository<Mision, Long> {
}
