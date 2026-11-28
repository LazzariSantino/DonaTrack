package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaDonanteRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaCategoriaDonanteRepository implements CategoriaDonanteRepository {
    private final SpringDataCategoriaDonanteRepository springDataRepository;

    public JpaCategoriaDonanteRepository(SpringDataCategoriaDonanteRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<CategoriaDonante> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public Optional<CategoriaDonante> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public List<CategoriaDonante> findCategoriasIniciales() {
        return springDataRepository.findCategoriasIniciales();
    }

    @Override
    public CategoriaDonante save(CategoriaDonante categoria) {
        return springDataRepository.save(categoria);
    }

    @Override
    public void flush() {
        springDataRepository.flush();
    }
}
