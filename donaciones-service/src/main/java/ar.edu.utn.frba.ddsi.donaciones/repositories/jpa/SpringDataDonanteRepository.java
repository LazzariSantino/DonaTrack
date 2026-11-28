package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaJuridica;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SpringDataDonanteRepository extends JpaRepository<Donante, Long> {

    @Query("""
           SELECT d.id FROM Donante d
            WHERE d.fechaBaja IS NULL
              AND COALESCE(d.fechaUltimaActividad, d.fechaDeAlta) <= :limite
              AND (d.ultimoAvisoDeInactividad IS NULL
                   OR d.ultimoAvisoDeInactividad < COALESCE(d.fechaUltimaActividad, d.fechaDeAlta))
            ORDER BY d.id
           """)
    List<Long> findIdsDeInactivosHasta(@Param("limite") LocalDateTime limite);

    List<Donante> findByFechaBajaIsNull();

    Page<Donante> findByFechaBajaIsNull(Pageable pagina);

    List<Donante> findByFechaDeAltaGreaterThanEqualAndFechaBajaIsNull(LocalDateTime desde);

    // El documento vive en cada subclase: la humana lo tiene embebido con su tipo, la
    // jurídica lo guarda plano en cuit. Por eso son dos consultas y no una.
    @Query("""
           SELECT COUNT(h) > 0 FROM PersonaHumana h
            WHERE h.documento.tipo = :tipo AND h.documento.numero = :numero
           """)
    boolean existsPersonaHumanaConDocumento(@Param("tipo") TipoDocumento tipo,
                                            @Param("numero") String numero);

    @Query("""
           SELECT d FROM Donante d JOIN d.contactosDisponibles m
            WHERE m.valor = :email AND m.tipo = 'EMAIL'
            ORDER BY d.id
           """)
    List<Donante> findConEmail(@Param("email") String email);

    @Query("SELECT COUNT(j) > 0 FROM PersonaJuridica j WHERE j.cuit = :cuit")
    boolean existsPersonaJuridicaConCuit(@Param("cuit") String cuit);

    @Query("""
           SELECT h FROM PersonaHumana h
            WHERE h.documento.tipo = :tipo AND h.documento.numero = :numero
           """)
    Optional<PersonaHumana> findPersonaHumanaConDocumento(@Param("tipo") TipoDocumento tipo,
                                                         @Param("numero") String numero);

    @Query("SELECT j FROM PersonaJuridica j WHERE j.cuit = :cuit")
    Optional<PersonaJuridica> findPersonaJuridicaConCuit(@Param("cuit") String cuit);
}
