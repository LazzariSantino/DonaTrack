package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.importadores.ImportacionDeDonantes;

import java.util.Optional;

public interface ImportacionRepository {
    ImportacionDeDonantes save(ImportacionDeDonantes importacion);

    Optional<ImportacionDeDonantes> findById(Long id);

    Optional<ImportacionDeDonantes> ultima();

    void delete(ImportacionDeDonantes importacion);
}
