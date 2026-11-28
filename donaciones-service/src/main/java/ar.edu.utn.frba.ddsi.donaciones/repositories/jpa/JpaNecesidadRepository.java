package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroNecesidades;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JpaNecesidadRepository implements NecesidadRepository {
    private final SpringDataNecesidadRepository springDataRepository;

    public JpaNecesidadRepository(SpringDataNecesidadRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<Necesidad> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public Page<Necesidad> buscar(FiltroNecesidades filtro, Pageable pagina) {
        return springDataRepository.findAll(EspecificacionesNecesidad.de(filtro), pagina);
    }

    @Override
    public List<Necesidad> buscar(FiltroNecesidades filtro, Sort orden) {
        return springDataRepository.findAll(EspecificacionesNecesidad.de(filtro), orden);
    }

    @Override
    public Optional<Necesidad> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Necesidad save(Necesidad necesidad) {
        return springDataRepository.save(necesidad);
    }

    @Override
    public void delete(Necesidad necesidad) {
        springDataRepository.delete(necesidad);
    }

    @Override
    public List<Necesidad> findNecesidadesBySubcategoriaId(Long id) {
        return springDataRepository.findBySubcategoriaIdAndFechaBajaIsNull(id);
    }

    @Override
    public Optional<Necesidad> findByDonacionAsignada(Long donacionId) {
        return springDataRepository.findByDonacionAsignada(donacionId);
    }

    @Override
    public Map<Long, EntidadBeneficiaria> entidadesDeLasDonaciones(Collection<Long> donacionIds) {
        Map<Long, EntidadBeneficiaria> entidades = new HashMap<>();
        if (donacionIds.isEmpty()) {
            return entidades;
        }
        for (Object[] fila : springDataRepository.findEntidadesDeLasDonaciones(donacionIds)) {
            entidades.put((Long) fila[0], (EntidadBeneficiaria) fila[1]);
        }
        return entidades;
    }
}
