package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaSubcategoriaRepository implements SubcategoriaRepository {
    private final SpringDataSubcategoriaRepository springDataRepository;

    public JpaSubcategoriaRepository(SpringDataSubcategoriaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<Subcategoria> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public List<Subcategoria> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public boolean existsByNombreAndCategoriaId(String nombre, Long categoriaId) {
        return springDataRepository.existsByNombreAndCategoriaId(nombre, categoriaId);
    }

    @Override
    public Subcategoria save(Subcategoria subcategoria) {
        return springDataRepository.save(subcategoria);
    }
}
