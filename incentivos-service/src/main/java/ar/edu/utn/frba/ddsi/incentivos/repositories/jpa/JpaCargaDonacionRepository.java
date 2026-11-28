package ar.edu.utn.frba.ddsi.incentivos.repositories.jpa;

import ar.edu.utn.frba.ddsi.incentivos.repositories.CargaDonacionRepository;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCargaDonacionRepository implements CargaDonacionRepository {
    private final SpringDataCargaDonacionRepository springDataRepository;

    public JpaCargaDonacionRepository(SpringDataCargaDonacionRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public boolean existsByIdExterno(Long idExterno) {
        return springDataRepository.existsByIdExterno(idExterno);
    }
}
