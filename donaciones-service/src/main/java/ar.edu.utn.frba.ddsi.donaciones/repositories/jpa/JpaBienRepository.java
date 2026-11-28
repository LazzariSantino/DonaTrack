package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class JpaBienRepository implements BienRepository {
    private final SpringDataBienRepository springDataRepository;

    public JpaBienRepository(SpringDataBienRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<Bien> findByDescripcionAndSubcategoria(String descripcion, Subcategoria subcategoria) {
        return springDataRepository.findByDescripcionAndSubcategoria(descripcion, subcategoria);
    }

    @Override
    public Bien save(Bien bien) {
        return springDataRepository.save(bien);
    }
}
