package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaCategoriaRepository implements CategoriaRepository {
    private final SpringDataCategoriaRepository springDataRepository;

    public JpaCategoriaRepository(SpringDataCategoriaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<Categoria> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public List<Categoria> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public boolean existsByNombre(String nombre) {
        return springDataRepository.existsByNombre(nombre);
    }

    @Override
    public Categoria save(Categoria categoria) {
        return springDataRepository.save(categoria);
    }
}
