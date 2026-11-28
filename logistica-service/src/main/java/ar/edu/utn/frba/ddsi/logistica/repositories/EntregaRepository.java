package ar.edu.utn.frba.ddsi.logistica.repositories;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import org.bson.types.ObjectId;

import java.util.List;
import java.util.Optional;

public interface EntregaRepository {

    List<Entrega> findAll();

    Optional<Entrega> findById(ObjectId id);

    Optional<Entrega> findByDonacionId(Long donacionId);

    List<Entrega> findByEntidadBeneficiariaId(Long entidadBeneficiariaId);
    Optional<Entrega> findByTokenDeSeguimiento(String token);

    Entrega save(Entrega entrega);
}