package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroEntidades;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaEntidadBeneficiariaRepository implements EntidadBeneficiariaRepository {
    private final SpringDataEntidadBeneficiariaRepository springDataRepository;

    public JpaEntidadBeneficiariaRepository(SpringDataEntidadBeneficiariaRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<EntidadBeneficiaria> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public Page<EntidadBeneficiaria> buscar(FiltroEntidades filtro, Pageable pagina) {
        return springDataRepository.findAll(EspecificacionesEntidad.de(filtro), pagina);
    }

    @Override
    public long contar(FiltroEntidades filtro) {
        return springDataRepository.count(EspecificacionesEntidad.de(filtro));
    }

    @Override
    public Optional<EntidadBeneficiaria> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public EntidadBeneficiaria save(EntidadBeneficiaria entidad) {
        return springDataRepository.save(entidad);
    }

    @Override
    public void delete(EntidadBeneficiaria entidad) {
        springDataRepository.delete(entidad);
    }

    @Override
    public boolean existsByRazonSocial(String razonSocial) {
        return springDataRepository.existsByRazonSocial(razonSocial);
    }
}
