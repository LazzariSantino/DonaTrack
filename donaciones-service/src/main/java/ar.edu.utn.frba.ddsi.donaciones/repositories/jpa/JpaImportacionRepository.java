package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.importadores.ImportacionDeDonantes;
import ar.edu.utn.frba.ddsi.donaciones.repositories.ImportacionRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaImportacionRepository implements ImportacionRepository {
    private final SpringDataImportacionRepository springDataRepository;

    public JpaImportacionRepository(SpringDataImportacionRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public ImportacionDeDonantes save(ImportacionDeDonantes importacion) {
        return springDataRepository.save(importacion);
    }

    @Override
    public Optional<ImportacionDeDonantes> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Optional<ImportacionDeDonantes> ultima() {
        return springDataRepository.findFirstByOrderByIdDesc();
    }

    @Override
    public void delete(ImportacionDeDonantes importacion) {
        springDataRepository.delete(importacion);
    }
}
