package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaMision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SpringDataDonanteRepository extends JpaRepository<Donante, Long> {
    Optional<Donante> findByIdExterno(Long idExterno);

    // El converter traduce el parámetro al texto de la columna, así que filtra el motor.
    @Query("""
           SELECT d FROM Donante d
             JOIN d.progresoMisionActual p
             JOIN p.mision m
            WHERE m.estrategia = :estrategia
           """)
    List<Donante> findAllConEstrategia(@Param("estrategia") EstrategiaMision estrategia);

    @Query("""
           SELECT d FROM Donante d
             JOIN d.progresoMisionActual p
            WHERE p.mision = :mision
           """)
    List<Donante> findAllConMisionEnCurso(@Param("mision") Mision mision);

    @Query("SELECT MAX(d.fechaDeAlta) FROM Donante d")
    Optional<LocalDateTime> findUltimaFechaDeAlta();
}
