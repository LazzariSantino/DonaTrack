package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingIndividualResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.mappers.RankingAsignacionMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoAsignacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoSubatendidos;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.Filtrador;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.OrigenEjecucion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.ResultadoMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.repositories.AlgoritmoAsignacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.MatchmakingRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.MatchmakingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class MatchmakingServiceImpl implements MatchmakingService {
    private static final Logger log = LoggerFactory.getLogger(MatchmakingServiceImpl.class);

    private final DonacionRepository donacionRepository;
    private final NecesidadRepository necesidadRepository;
    private final MatchmakingRepository matchmakingRepository;
    private final AlgoritmoAsignacionRepository algoritmoRepository;
    private final RankingAsignacionMapper mapper;
    private final Executor executor;
    private final TransactionTemplate lectura;
    private final TransactionTemplate escritura;
    private final AtomicBoolean enCurso = new AtomicBoolean(false);

    public MatchmakingServiceImpl(DonacionRepository donacionRepository, NecesidadRepository necesidadRepository,
                                  MatchmakingRepository matchmakingRepository,
                                  AlgoritmoAsignacionRepository algoritmoRepository,
                                  RankingAsignacionMapper mapper,
                                  @Qualifier("matchmakingTaskExecutor") Executor executor,
                                  PlatformTransactionManager transactionManager) {
        this.donacionRepository = donacionRepository;
        this.necesidadRepository = necesidadRepository;
        this.matchmakingRepository = matchmakingRepository;
        this.algoritmoRepository = algoritmoRepository;
        this.mapper = mapper;
        this.executor = executor;
        this.lectura = new TransactionTemplate(transactionManager);
        this.lectura.setReadOnly(true);
        this.escritura = new TransactionTemplate(transactionManager);
    }

    @Override
    public boolean ejecutarFiltradorEnSegundoPlano(OrigenEjecucion origen) {
        if (!enCurso.compareAndSet(false, true)) {
            log.info("Ya hay un matchmaking en curso: no se lanza otro ({})", origen);
            return false;
        }
        try {
            executor.execute(() -> {
                try {
                    this.calcularTodos(origen);
                } finally {
                    enCurso.set(false);
                }
            });
            return true;
        } catch (RejectedExecutionException e) {
            enCurso.set(false);
            throw e;
        }
    }

    @Override
    public boolean estaEnCurso() {
        return enCurso.get();
    }

    @Override
    public void ejecutarFiltrador(OrigenEjecucion origen) {
        this.calcularTodos(origen);
    }

    // Una transacción por donación: si una falla, las demás quedan calculadas, y la corrida
    // larga no retiene locks sobre todo el depósito.
    private void calcularTodos(OrigenEjecucion origen) {
        List<Long> ids = lectura.execute(estado -> donacionRepository.findAllEnDeposito().stream()
                .map(Donacion::getId)
                .toList());

        int fallidas = 0;
        for (Long id : ids) {
            try {
                escritura.executeWithoutResult(estado -> donacionRepository.findById(id)
                        .filter(donacion -> donacion.estaEn(EstadoDonacion.EN_DEPOSITO))
                        .ifPresent(donacion -> this.calcularYGuardar(donacion, origen)));
            } catch (RuntimeException e) {
                fallidas++;
                log.error("No se pudo calcular el ranking de la donación {}: {}", id, e.getMessage(), e);
            }
        }
        log.info("Matchmaking {} finalizado: {} donaciones procesadas, {} con error",
                origen, ids.size() - fallidas, fallidas);
    }

    private ResultadoMatchmaking calcularYGuardar(Donacion donacion, OrigenEjecucion origen) {
        Filtrador filtrador = new Filtrador(algoritmoRepository.findAll());
        return matchmakingRepository.save(filtrador.filtrarResultados(donacion, necesidadesCandidatas(donacion), origen));
    }

    private List<Necesidad> necesidadesCandidatas(Donacion donacion) {
        return necesidadRepository.findNecesidadesBySubcategoriaId(donacion.getSubcategoria().getId()).stream()
                .filter(Necesidad::admiteAsignaciones)
                .filter(necesidad -> donacion.estaMedidaEn(necesidad.getUnidad()))
                .toList();
    }

    @Override
    @Transactional
    public RankingResponse calcularRanking(Long donacionId) {
        Donacion donacion = getDonacionOrThrow(donacionId);
        if (!donacion.estaEn(EstadoDonacion.EN_DEPOSITO)) {
            throw new ConflictException("Sólo se calcula el ranking de una donación en depósito, y la donación "
                    + donacionId + " está " + donacion.getEstadoActual().estado());
        }
        return mapper.mapearARankingResponse(this.calcularYGuardar(donacion, OrigenEjecucion.MANUAL));
    }

    @Override
    @Transactional(readOnly = true)
    public RankingResponse getRankingAsignacion(Long donacionId) {
        Donacion donacion = getDonacionOrThrow(donacionId);

        ResultadoMatchmaking ejecucion = matchmakingRepository.findUltimaByDonacion(donacion)
                .orElseThrow(() -> new ResourceNotFoundException("No hay rankings calculados para la donación: " + donacionId));

        return mapper.mapearARankingResponse(ejecucion);
    }

    // Es una consulta: no se guarda, así no pisa la última corrida completa con un ranking
    // de un solo algoritmo.
    @Override
    @Transactional(readOnly = true)
    public RankingIndividualResponse ejecutarAlgoritmoAsignacion(Long donacionId, Long algoritmoId) {
        Donacion donacion = getDonacionOrThrow(donacionId);

        AlgoritmoAsignacion algoritmo = algoritmoRepository.findAll().stream()
                .filter(a -> a.getId().equals(algoritmoId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Algoritmo no encontrado con ID: " + algoritmoId));

        Ranking rankingGenerado = algoritmo.obtenerRanking(donacion, necesidadesCandidatas(donacion));
        return mapper.mapearARankingIndividual(rankingGenerado);
    }

    // Si el último ranking no la propone (o no hay ninguno), se recalcula antes de rechazarla:
    // la necesidad pudo publicarse después de la última corrida.
    @Override
    @Transactional
    public boolean rankingProponeLaNecesidad(Long donacionId, Long necesidadId) {
        Donacion donacion = getDonacionOrThrow(donacionId);
        boolean propuesta = matchmakingRepository.findUltimaByDonacion(donacion)
                .map(ejecucion -> propone(ejecucion, necesidadId))
                .orElse(false);
        return propuesta || propone(this.calcularYGuardar(donacion, OrigenEjecucion.MANUAL), necesidadId);
    }

    private static boolean propone(ResultadoMatchmaking ejecucion, Long necesidadId) {
        return ejecucion.scores().stream()
                .anyMatch(score -> necesidadId.equals(score.necesidad().getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public ParametrosMatchmaking parametros() {
        AlgoritmoCompatibilidadSemantica semantico = semantico();
        return new ParametrosMatchmaking(semantico.getPesoSimilitudTextual(), semantico.getPesoCoberturaVolumen(),
                semantico.getPesoTipoNecesidad(), subatendidos().getFactorSuavizado());
    }

    @Override
    @Transactional
    public ParametrosMatchmaking actualizarParametros(ParametrosMatchmaking parametros) {
        if (parametros == null) {
            throw new BusinessException("Los parámetros del matchmaking son obligatorios");
        }
        semantico().configurarPesos(
                obligatorio(parametros.pesoTextual(), "pesoTextual"),
                obligatorio(parametros.pesoVolumen(), "pesoVolumen"),
                obligatorio(parametros.pesoTipo(), "pesoTipo"));
        subatendidos().configurarSuavizado(obligatorio(parametros.factorSuavizado(), "factorSuavizado"));
        log.info("Parámetros del matchmaking actualizados: {}", parametros);
        return this.parametros();
    }

    private static double obligatorio(Double valor, String campo) {
        if (valor == null) {
            throw new BusinessException(campo, "Completá este valor");
        }
        return valor;
    }

    private AlgoritmoCompatibilidadSemantica semantico() {
        return algoritmoRepository.findCompatibilidadSemantica()
                .orElseThrow(() -> new ResourceNotFoundException("No está dado de alta el algoritmo semántico"));
    }

    private AlgoritmoSubatendidos subatendidos() {
        return algoritmoRepository.findSubatendidos()
                .orElseThrow(() -> new ResourceNotFoundException("No está dado de alta el algoritmo de sub-atendidos"));
    }

    private Donacion getDonacionOrThrow(Long donacionId) {
        return donacionRepository.findById(donacionId)
                .orElseThrow(() -> new ResourceNotFoundException("Donación no encontrada con ID: " + donacionId));
    }
}
