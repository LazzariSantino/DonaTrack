package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoAsignacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoSubatendidos;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SpringDataAlgoritmoAsignacionRepository extends JpaRepository<AlgoritmoAsignacion, Long> {
    @Query("select a from AlgoritmoAsignacion a order by a.id")
    List<AlgoritmoAsignacion> findAllOrdenados();

    @Query("select a from AlgoritmoCompatibilidadSemantica a")
    Optional<AlgoritmoCompatibilidadSemantica> findCompatibilidadSemantica();

    @Query("select a from AlgoritmoSubatendidos a")
    Optional<AlgoritmoSubatendidos> findSubatendidos();
}
