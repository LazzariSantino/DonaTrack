package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaJuridica;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Repository
public class JpaDonanteRepository implements DonanteRepository {
    private static final String NOMBRE_HUMANA = "CONCAT(h.nombre, ' ', COALESCE(h.apellido, ''))";

    private final SpringDataDonanteRepository springDataRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public JpaDonanteRepository(SpringDataDonanteRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<Donante> findAll() {
        return springDataRepository.findByFechaBajaIsNull();
    }

    @Override
    public Page<Donante> findAll(Pageable pagina) {
        return springDataRepository.findByFechaBajaIsNull(pagina);
    }

    @Override
    public Optional<Donante> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Donante save(Donante donante) {
        return springDataRepository.save(donante);
    }

    @Override
    public void delete(Donante donante) {
        springDataRepository.delete(donante);
    }

    // El plazo lo define el donante; acá solo se traduce a una consulta para no traer
    // todos los donantes y filtrarlos en memoria.
    @Override
    public List<Long> findIdsDeInactivos() {
        return springDataRepository.findIdsDeInactivosHasta(Donante.limiteDeInactividad());
    }

    @Override
    public List<Donante> findAltasDesde(LocalDateTime desde) {
        return springDataRepository.findByFechaDeAltaGreaterThanEqualAndFechaBajaIsNull(desde);
    }

    @Override
    public List<Donante> buscar(String texto, int maximo) {
        CriterioDeBusqueda criterio = new CriterioDeBusqueda(texto);
        TypedQuery<PersonaHumana> humanas = entityManager.createQuery("SELECT h FROM PersonaHumana h"
                + criterio.condiciones("h", NOMBRE_HUMANA, "h.documento.numero")
                + " ORDER BY h.nombre, h.apellido, h.id", PersonaHumana.class);
        TypedQuery<PersonaJuridica> juridicas = entityManager.createQuery("SELECT j FROM PersonaJuridica j"
                + criterio.condiciones("j", "j.razonSocial", "j.cuit")
                + " ORDER BY j.razonSocial, j.id", PersonaJuridica.class);
        criterio.completar(humanas);
        criterio.completar(juridicas);
        List<Donante> encontrados = new ArrayList<>();
        encontrados.addAll(humanas.setMaxResults(maximo).getResultList());
        encontrados.addAll(juridicas.setMaxResults(maximo).getResultList());
        return encontrados.stream()
                .sorted(Comparator.comparing(Donante::nombreParaMostrar, String.CASE_INSENSITIVE_ORDER))
                .limit(maximo)
                .toList();
    }

    @Override
    public long contarCoincidencias(String texto) {
        CriterioDeBusqueda criterio = new CriterioDeBusqueda(texto);
        TypedQuery<Long> humanas = entityManager.createQuery("SELECT COUNT(h) FROM PersonaHumana h"
                + criterio.condiciones("h", NOMBRE_HUMANA, "h.documento.numero"), Long.class);
        TypedQuery<Long> juridicas = entityManager.createQuery("SELECT COUNT(j) FROM PersonaJuridica j"
                + criterio.condiciones("j", "j.razonSocial", "j.cuit"), Long.class);
        criterio.completar(humanas);
        criterio.completar(juridicas);
        return humanas.getSingleResult() + juridicas.getSingleResult();
    }

    @Override
    public Optional<Donante> findByEmail(String email) {
        return email == null ? Optional.empty() : springDataRepository.findConEmail(email.trim().toLowerCase()).stream().findFirst();
    }

    @Override
    public Optional<Donante> findByDocumento(Documento documento) {
        if (documento == null || documento.numero() == null) {
            return Optional.empty();
        }
        Optional<Donante> humana = springDataRepository
                .findPersonaHumanaConDocumento(documento.tipo(), documento.numero()).map(Donante.class::cast);
        if (humana.isPresent() || documento.tipo() != TipoDocumento.CUIT) {
            return humana;
        }
        return springDataRepository.findPersonaJuridicaConCuit(documento.numero()).map(Donante.class::cast);
    }

    @Override
    public boolean existsByDocumento(Documento documento) {
        if (documento == null || documento.numero() == null) {
            return false;
        }
        if (springDataRepository.existsPersonaHumanaConDocumento(documento.tipo(), documento.numero())) {
            return true;
        }
        return documento.tipo() == TipoDocumento.CUIT
                && springDataRepository.existsPersonaJuridicaConCuit(documento.numero());
    }
}
