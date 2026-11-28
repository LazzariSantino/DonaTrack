package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataInsigniaRepository extends JpaRepository<Insignia, Long> {
    @Query("select count(d) > 0 from DonanteInsignia d where d.insignia = :insignia")
    boolean fueGanada(@Param("insignia") Insignia insignia);
}
