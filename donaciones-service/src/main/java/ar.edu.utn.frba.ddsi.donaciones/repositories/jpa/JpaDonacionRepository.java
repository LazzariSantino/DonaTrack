package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroDonaciones;
import ar.edu.utn.frba.ddsi.donaciones.repositories.ResumenDonaciones;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JpaDonacionRepository implements DonacionRepository {
    private static final int MESES_DE_ALTAS = 6;

    private final SpringDataDonacionRepository springDataRepository;
    private final SpringDataCargaDonacionRepository springDataCargaRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public JpaDonacionRepository(SpringDataDonacionRepository springDataRepository,
                                 SpringDataCargaDonacionRepository springDataCargaRepository) {
        this.springDataRepository = springDataRepository;
        this.springDataCargaRepository = springDataCargaRepository;
    }

    @Override
    public List<Donacion> findAll() {
        return springDataRepository.findAll();
    }

    @Override
    public Page<Donacion> buscar(FiltroDonaciones filtro, Pageable pagina) {
        return springDataRepository.findAll(EspecificacionesDonacion.de(filtro), pagina);
    }

    @Override
    public ResumenDonaciones resumir(FiltroDonaciones alcance) {
        Map<String, Long> porEstado = new LinkedHashMap<>();
        for (Object[] fila : this.filas("""
                SELECT e.estado, COUNT(d) FROM Donacion d JOIN d.historialEstados e
                 WHERE e.id = (SELECT MAX(e2.id) FROM Donacion d2 JOIN d2.historialEstados e2 WHERE d2.id = d.id)
                """, " GROUP BY e.estado", alcance)) {
            porEstado.put(((EstadoDonacion) fila[0]).name(), (Long) fila[1]);
        }

        Map<String, Long> porCategoria = new LinkedHashMap<>();
        Map<String, Long> porSubcategoria = new LinkedHashMap<>();
        long total = 0;
        for (Object[] fila : this.filas("""
                SELECT c.nombre, s.nombre, COUNT(d) FROM Donacion d JOIN d.subcategoria s JOIN s.categoria c
                 WHERE 1 = 1
                """, " GROUP BY c.nombre, s.nombre ORDER BY c.nombre, s.nombre", alcance)) {
            long cuantas = (Long) fila[2];
            porCategoria.merge((String) fila[0], cuantas, Long::sum);
            porSubcategoria.merge((String) fila[1], cuantas, Long::sum);
            total += cuantas;
        }

        LocalDate hoy = LocalDate.now();
        TypedQuery<Object[]> vencimientos = this.consulta("""
                SELECT SUM(CASE WHEN d.fechaVencimiento < :hoy THEN 1 ELSE 0 END),
                       SUM(CASE WHEN d.fechaVencimiento >= :hoy AND d.fechaVencimiento < :enUnaSemana THEN 1 ELSE 0 END)
                  FROM Donacion d WHERE 1 = 1
                """, "", alcance, Object[].class);
        vencimientos.setParameter("hoy", hoy);
        vencimientos.setParameter("enUnaSemana", hoy.plusDays(7));
        Object[] cuantasVencen = vencimientos.getSingleResult();

        Number asignadas = this.consulta("""
                SELECT COUNT(a) FROM Necesidad n JOIN n.asignaciones a JOIN a.donacion d WHERE 1 = 1
                """, "", alcance, Number.class).getSingleResult();

        TypedQuery<Number> alcanzadas = this.consulta("""
                SELECT COUNT(DISTINCT n.entidadNecesitada.id)
                  FROM Necesidad n JOIN n.asignaciones a JOIN a.donacion d JOIN d.historialEstados e
                 WHERE e.estado = :entregada
                """, "", alcance, Number.class);
        alcanzadas.setParameter("entregada", EstadoDonacion.ENTREGADA);
        Number entidadesAlcanzadas = alcanzadas.getSingleResult();

        Number bienes = this.consulta("SELECT SUM(b.cantidad) FROM Donacion d JOIN d.bienes b WHERE 1 = 1",
                "", alcance, Number.class).getSingleResult();

        Number cargas = this.consulta("SELECT COUNT(DISTINCT b.cargaDonacion.id) FROM Donacion d JOIN d.bienes b WHERE 1 = 1",
                "", alcance, Number.class).getSingleResult();

        return new ResumenDonaciones(total, porEstado, porCategoria, porSubcategoria,
                total - numero(asignadas), numero(entidadesAlcanzadas),
                numero(cuantasVencen[1]), numero(cuantasVencen[0]),
                bienes == null ? 0 : bienes.doubleValue(), this.altasPorMes(alcance),
                numero(cargas));
    }

    // La fecha de alta de una donación es la de su primer registro de estado.
    private Map<String, Long> altasPorMes(FiltroDonaciones alcance) {
        YearMonth hasta = YearMonth.now();
        YearMonth desde = hasta.minusMonths(MESES_DE_ALTAS - 1);
        Map<String, Long> altas = new LinkedHashMap<>();
        for (YearMonth mes = desde; !mes.isAfter(hasta); mes = mes.plusMonths(1)) {
            altas.put(mes.toString(), 0L);
        }
        this.consulta("SELECT MIN(e.fecha) FROM Donacion d JOIN d.historialEstados e WHERE 1 = 1",
                        " GROUP BY d.id", alcance, LocalDateTime.class)
                .getResultList().stream()
                .map(YearMonth::from)
                .filter(mes -> altas.containsKey(mes.toString()))
                .forEach(mes -> altas.merge(mes.toString(), 1L, Long::sum));
        return altas;
    }

    private List<Object[]> filas(String jpql, String cierre, FiltroDonaciones alcance) {
        return this.consulta(jpql, cierre, alcance, Object[].class).getResultList();
    }

    // El alcance usa alias propios (nx, ax) para no chocar con los de la consulta.
    private <T> TypedQuery<T> consulta(String jpql, String cierre, FiltroDonaciones alcance, Class<T> tipo) {
        StringBuilder completa = new StringBuilder(jpql);
        if (alcance.donanteId() != null) {
            completa.append(" AND d.donante.id = :donanteId");
        }
        if (alcance.entidadId() != null) {
            completa.append(" AND d.id IN (SELECT ax.donacion.id FROM Necesidad nx JOIN nx.asignaciones ax")
                    .append(" WHERE nx.entidadNecesitada.id = :entidadId)");
        }
        TypedQuery<T> consulta = entityManager.createQuery(completa.append(cierre).toString(), tipo);
        if (alcance.donanteId() != null) {
            consulta.setParameter("donanteId", alcance.donanteId());
        }
        if (alcance.entidadId() != null) {
            consulta.setParameter("entidadId", alcance.entidadId());
        }
        return consulta;
    }

    private static long numero(Object valor) {
        return valor == null ? 0 : ((Number) valor).longValue();
    }

    @Override
    public Optional<Donacion> findById(Long id) {
        return springDataRepository.findById(id);
    }

    @Override
    public Donacion save(Donacion donacion) {
        return springDataRepository.save(donacion);
    }

    @Override
    public List<Donacion> saveAll(List<Donacion> donacionesSegmentadas) {
        return springDataRepository.saveAll(donacionesSegmentadas);
    }

    @Override
    public void delete(Donacion donacion) {
        springDataRepository.delete(donacion);
    }

    @Override
    public List<Donacion> findAllEnDeposito() {
        return springDataRepository.findByEstadoActual(EstadoDonacion.EN_DEPOSITO);
    }

    @Override
    public CargaDonacion saveCargaDonacion(CargaDonacion nuevaCarga) {
        return springDataCargaRepository.save(nuevaCarga);
    }
}
