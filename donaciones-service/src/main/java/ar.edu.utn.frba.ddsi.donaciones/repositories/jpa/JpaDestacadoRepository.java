package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.portada.Destacado;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DestacadoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaDestacadoRepository implements DestacadoRepository {
    private final SpringDataDestacadoRepository springDataRepository;

    public JpaDestacadoRepository(SpringDataDestacadoRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<Destacado> todos() {
        return springDataRepository.findAllByOrderByFechaDestacadoDesc();
    }

    @Override
    public boolean existsDeLaDonacion(Long donacionId) {
        return springDataRepository.existsByDonacionId(donacionId);
    }

    @Override
    public Optional<Destacado> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Destacado save(Destacado destacado) {
        return springDataRepository.save(destacado);
    }

    @Override
    public void delete(Destacado destacado) {
        springDataRepository.delete(destacado);
    }
}
