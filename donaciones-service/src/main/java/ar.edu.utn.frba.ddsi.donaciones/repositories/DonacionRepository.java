package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface DonacionRepository {
    List<Donacion> findAll();

    Page<Donacion> buscar(FiltroDonaciones filtro, Pageable pagina);

    // Sólo toma en cuenta el alcance del filtro (donanteId y entidadId).
    ResumenDonaciones resumir(FiltroDonaciones alcance);

    Optional<Donacion> findById(Long id);

    Donacion save(Donacion donacion);

    List<Donacion> saveAll(List<Donacion> donacionesSegmentadas);

    void delete(Donacion donacion);

    List<Donacion> findAllEnDeposito();

    CargaDonacion saveCargaDonacion(CargaDonacion nuevaCarga);

}
