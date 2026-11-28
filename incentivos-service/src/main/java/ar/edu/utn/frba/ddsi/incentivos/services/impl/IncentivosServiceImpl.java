package ar.edu.utn.frba.ddsi.incentivos.services.impl;

import ar.edu.utn.frba.ddsi.incentivos.dto.perfil.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.perfil.InsigniaPublicaResponse;
import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.incentivos.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.DonacionRecibidaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.CargaDonacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.insignia.InsigniaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.metricas.AnaliticaMensualResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.ranking.PosicionRankingResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.ranking.RankingMensualResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.metricas.MetricaResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.MisionResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.ProgresoCategoriaResponse;
import ar.edu.utn.frba.ddsi.incentivos.events.IncentivosEventPublisher;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.mappers.IncentivosMapper;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.AnaliticaMensual;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.BienDonado;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.CargaDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Unidad;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.ranking.PosicionRanking;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.ranking.RankingMensual;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.DonanteInsignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.MisionCompletada;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.ProgresoMision;
import ar.edu.utn.frba.ddsi.incentivos.repositories.AnaliticaMensualRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CargaDonacionRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaDonanteRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.RankingMensualRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.DifusorInsigniasService;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class IncentivosServiceImpl implements IncentivosService {
    private static final Logger log = LoggerFactory.getLogger(IncentivosServiceImpl.class);

    private final DonanteRepository donanteRepository;
    private final CategoriaDonanteRepository categoriaRepository;
    private final AnaliticaMensualRepository analiticaRepository;
    private final RankingMensualRepository rankingRepository;
    private final CargaDonacionRepository cargaDonacionRepository;
    private final DonacionesClient donacionesClient;
    private final IncentivosMapper mapper;
    private final DifusorInsigniasService difusorInsigniasService;
    private final IncentivosEventPublisher incentivosEventPublisher;

    // Misiones cumplidas en el mes; a igualdad, más donaciones, más bienes y, por último, orden alfabético.
    private static final Comparator<AnaliticaMensual> ORDEN_DEL_RANKING =
            Comparator.comparingInt(AnaliticaMensual::getMisionesCompletadas)
                    .thenComparingInt(AnaliticaMensual::cantidadDonacionesEnElMes)
                    .thenComparingDouble(AnaliticaMensual::cantidadBienesDonadosEnElMes)
                    .reversed()
                    .thenComparing(analitica -> analitica.getDonante().getNombre(), String.CASE_INSENSITIVE_ORDER);

    // La primera corrida, sin fichas todavía, trae el padrón completo de donaciones.
    private static final LocalDateTime COMIENZO = LocalDateTime.of(1970, 1, 1, 0, 0);

    public IncentivosServiceImpl(DonanteRepository donanteRepository,
                                 CategoriaDonanteRepository categoriaRepository,
                                 AnaliticaMensualRepository analiticaRepository,
                                 RankingMensualRepository rankingRepository,
                                 CargaDonacionRepository cargaDonacionRepository,
                                 DonacionesClient donacionesClient,
                                 IncentivosMapper mapper,
                                 DifusorInsigniasService difusorInsigniasService,
                                 IncentivosEventPublisher incentivosEventPublisher) {
        this.donanteRepository = donanteRepository;
        this.categoriaRepository = categoriaRepository;
        this.analiticaRepository = analiticaRepository;
        this.rankingRepository = rankingRepository;
        this.cargaDonacionRepository = cargaDonacionRepository;
        this.donacionesClient = donacionesClient;
        this.mapper = mapper;
        this.difusorInsigniasService = difusorInsigniasService;
        this.incentivosEventPublisher = incentivosEventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public MetricaResponse getMetricasById(Long donanteId) {
        Donante donante = this.buscarFichaOFallar(donanteId);

        // El puesto es el del último ranking publicado, sea el del mes pasado o uno generado a mano.
        Optional<YearMonth> periodoDelRanking = rankingRepository.findPeriodosDisponibles().stream().findFirst();
        int posicion = periodoDelRanking
                .flatMap(periodo -> rankingRepository.findPuestoDe(donante.getId(), periodo))
                .orElse(0);
        int mejorPuesto = rankingRepository.findMejorPuestoHistorico(donante.getId()).orElse(0);

        return mapper.toResponse(donante, posicion, mejorPuesto, periodoDelRanking.orElse(null));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MisionResponse> getMisionesCompletadasById(Long donanteId) {
        return this.buscarFichaOFallar(donanteId).getMisionesCompletadas().stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProgresoCategoriaResponse getMisionesById(Long donanteId) {
        return mapper.toResponse(this.buscarFichaOFallar(donanteId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InsigniaResponse> getInsigniasById(Long donanteId) {
        return this.buscarFichaOFallar(donanteId).getInsignias().stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RankingMensualResponse> ultimoRanking() {
        return rankingRepository.findPeriodosDisponibles().stream()
                .findFirst()
                .flatMap(rankingRepository::findByPeriodo)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> periodosConRanking() {
        return rankingRepository.findPeriodosDisponibles().stream().map(YearMonth::toString).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RankingMensualResponse> rankingDe(YearMonth periodo) {
        return rankingRepository.findByPeriodo(periodo).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnaliticaMensualResponse> historicoDe(Long donanteId, int meses) {
        Donante donante = this.buscarFichaOFallar(donanteId);
        return analiticaRepository.findDelDonanteDesde(donante.getId(), YearMonth.now().minusMonths(meses)).stream()
                .map(analitica -> new AnaliticaMensualResponse(
                        analitica.getAnioYMes().toString(),
                        rankingRepository.findPuestoDe(donante.getId(), analitica.getAnioYMes()).orElse(0),
                        analitica.getMisionesCompletadas(),
                        analitica.cantidadDonacionesEnElMes(),
                        analitica.cantidadEntidadesBeneficiariasAyudadasEnElMes(),
                        analitica.cantidadSubcategoriasDistintasDonadas(),
                        analitica.cantidadBienesDonadosEnElMes()))
                .toList();
    }

    @Override
    @Transactional
    public InsigniaResponse cambiarVisibilidadDeInsignia(Long donanteId, Long insigniaId, boolean visible) {
        Donante donante = this.buscarFichaOFallar(donanteId);
        DonanteInsignia obtenida = donante.getInsignias().stream()
                .filter(i -> i.getInsignia().getId().equals(insigniaId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "El donante " + donanteId + " no obtuvo la insignia " + insigniaId));
        donante.cambiarVisibilidadDeInsignia(obtenida.getInsignia(), visible);
        donanteRepository.save(donante);
        return mapper.toResponse(obtenida);
    }

    private RankingMensualResponse toResponse(RankingMensual ranking) {
        List<PosicionRankingResponse> posiciones = ranking.getPosiciones().stream()
                .map(posicion -> new PosicionRankingResponse(
                        posicion.getPuesto(),
                        posicion.getDonante().getIdExterno(),
                        posicion.getNombreDonante(),
                        posicion.getDonante().getCategoriaActual() != null
                                ? posicion.getDonante().getCategoriaActual().getNombre() : null,
                        posicion.getMisionesCompletadas(),
                        posicion.getDonaciones(),
                        posicion.getBienesAportados(),
                        posicion.getDonante().insigniasVisibles().stream().map(Insignia::getNombre).toList()))
                .toList();
        return new RankingMensualResponse(ranking.getPeriodo().toString(), ranking.getGeneradoEn(), posiciones);
    }

    @Override
    @Transactional(readOnly = true)
    public PerfilPublicoResponse getPerfilPublico(Long donanteId) {
        String noDisponible = "No existe el perfil público del donante " + donanteId;
        Donante donante = donanteRepository.findByIdExterno(donanteId)
                .orElseThrow(() -> new ResourceNotFoundException(noDisponible));
        Integer mejorPuesto = rankingRepository.findMejorPuestoHistorico(donante.getId())
                .orElseThrow(() -> new ResourceNotFoundException(noDisponible));
        List<InsigniaPublicaResponse> insignias = donante.getInsignias().stream()
                .filter(DonanteInsignia::isVisible)
                .sorted(Comparator.comparing(DonanteInsignia::getObtenidaEn))
                .map(obtenida -> new InsigniaPublicaResponse(obtenida.getInsignia().getNombre(),
                        obtenida.getInsignia().getDescripcion(), obtenida.getInsignia().getImagen(),
                        obtenida.getObtenidaEn()))
                .toList();
        return new PerfilPublicoResponse(donante.getIdExterno(), donante.getNombre(),
                donante.getCategoriaActual() != null ? donante.getCategoriaActual().getNombre() : null,
                donante.cantidadMisionesCompletadas(), insignias, donante.getFechaDeAlta(),
                donante.cantidadTotalDonaciones(), donante.cantidadBienesDonadosHistoricos(), mejorPuesto);
    }

    private Donante buscarFichaOFallar(Long donanteId) {
        return donanteRepository.findByIdExterno(donanteId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No hay un donante registrado con id " + donanteId));
    }

    // Generar de nuevo un período lo recalcula con lo registrado hasta ahora: así el cierre de mes
    // completa un ranking que se generó a mano antes de tiempo.
    @Override
    @Transactional
    public List<PosicionRanking> generarRankingMensual(YearMonth periodo) {
        rankingRepository.findByPeriodo(periodo).ifPresent(anterior -> {
            log.info("Se vuelve a generar el ranking de {}", periodo);
            rankingRepository.delete(anterior);
        });

        RankingMensual ranking = new RankingMensual(periodo);
        List<AnaliticaMensual> analiticasDelMes = analiticaRepository.findConMisionesCompletadasEn(periodo).stream()
                .sorted(ORDEN_DEL_RANKING)
                .toList();

        int puesto = 1;
        for (AnaliticaMensual analitica : analiticasDelMes) {
            ranking.agregarPosicion(new PosicionRanking(
                    analitica.getDonante(),
                    puesto,
                    analitica.getMisionesCompletadas(),
                    analitica.cantidadDonacionesEnElMes(),
                    analitica.cantidadBienesDonadosEnElMes()
            ));
            puesto++;
        }

        rankingRepository.save(ranking);
        return ranking.obtenerTop3();
    }

    @Override
    @Transactional
    public int evaluarRachaPorPasoDelTiempo() {
        int reiniciadas = 0;
        for (Donante donante : donanteRepository.findAllConRacha()) {
            int antes = donante.obtenerProgresoActual();
            donante.evaluarRachaPorPasoDelTiempo();
            if (donante.obtenerProgresoActual() < antes) {
                reiniciadas++;
                donanteRepository.save(donante);
            }
        }
        log.info("Rachas evaluadas: {} perdieron el progreso", reiniciadas);
        return reiniciadas;
    }

    @Override
    @Transactional
    public void registrarDonante(Long idExterno, String nombre) {
        this.buscarOCrearFicha(idExterno, nombre);
    }

    // Si el donante ya figura en un ranking publicado, la ficha queda para no reescribir la historia.
    @Override
    @Transactional
    public void darDeBajaDonante(Long idExterno) {
        donanteRepository.findByIdExterno(idExterno).ifPresent(ficha -> {
            if (rankingRepository.findMejorPuestoHistorico(ficha.getId()).isPresent()) {
                log.info("La ficha del donante {} queda porque figura en rankings publicados", idExterno);
                return;
            }
            donanteRepository.delete(ficha);
            log.info("Ficha cerrada por baja del donante {}", idExterno);
        });
    }

    // Lee la marca de las fichas ya guardadas, no de un campo en memoria, para que un
    // reinicio no salte a quien se registró mientras el servicio estaba caído.
    @Override
    @Transactional
    public void sincronizarDonantesNuevos() {
        LocalDateTime desde = donanteRepository.findUltimaFechaDeAlta().orElse(COMIENZO);

        donacionesClient.donantesDesde(desde).forEach(dto ->
                donanteRepository.findByIdExterno(dto.idExterno())
                        .ifPresentOrElse(
                                ficha -> {
                                    ficha.setNombre(dto.nombre());
                                    ficha.setFechaDeAlta(dto.fechaDeAlta());
                                },
                                () -> donanteRepository.save(this.crearFicha(
                                        dto.idExterno(), dto.nombre(), dto.fechaDeAlta()))
                        ));
    }

    @Override
    @Transactional
    public void procesarNuevaDonacion(CargaDonacionRegistradaEvent request) {
        if (cargaDonacionRepository.existsByIdExterno(request.cargaId())) {
            log.info("La carga de donación {} ya había sido procesada, se ignora el reintento", request.cargaId());
            return;
        }

        Donante donante = this.buscarOCrearFicha(request.donanteId(), request.nombreDonante());

        CargaDonacion carga = new CargaDonacion(
                request.cargaId(),
                request.descripcion(),
                request.fechaDeCarga()
        );
        carga.agregarBienes(request.bienes().stream()
                .map(dto -> new BienDonado(
                        dto.cantidad(),
                        Enums.valorDe(Unidad.class, dto.unidad(), "unidad"),
                        dto.categoriaId(),
                        dto.subcategoriaId()))
                .toList());

        CategoriaDonante categoriaAntes = donante.getCategoriaActual();
        donante.registrarNuevaDonacion(carga);
        YearMonth periodo = YearMonth.from(carga.getFechaDeCarga());
        // La misma carga puede cumplir también la misión que se desbloquea (muchos bienes de varias categorías).
        while (this.completarMisionSiCorresponde(donante, periodo, request.medio(), request.contactoDonante())) {
            donante.reevaluarCargaEnMisionActual(carga);
        }
        this.publicarCambioDeCategoriaSiCorresponde(donante, categoriaAntes, request.medio(), request.contactoDonante());

        donanteRepository.save(donante);
    }

    @Override
    @Transactional
    public void procesarDonacionRecibida(DonacionRecibidaEvent request) {
        Donante donante = this.buscarOCrearFicha(request.donanteId(), request.nombreDonante());

        LocalDateTime momento = request.momentoDeEntrega() != null ? request.momentoDeEntrega() : LocalDateTime.now();
        YearMonth periodo = YearMonth.from(momento);

        CategoriaDonante categoriaAntes = donante.getCategoriaActual();
        if (!donante.registrarDonacionEntregada(request.donacionId(), request.entidadBeneficiariaId(), periodo)) {
            log.info("La recepción de la donación {} ya había sido contada, se ignora el reintento", request.donacionId());
            return;
        }
        // Una entrega cuenta una sola vez: no se la vuelve a medir contra la misión siguiente.
        this.completarMisionSiCorresponde(donante, periodo, request.medio(), request.contactoDonante());
        this.publicarCambioDeCategoriaSiCorresponde(donante, categoriaAntes, request.medio(), request.contactoDonante());

        donanteRepository.save(donante);
    }

    private boolean completarMisionSiCorresponde(Donante donante, YearMonth periodo, String medio, String contacto) {
        ProgresoMision progreso = donante.getProgresoMisionActual();
        if (progreso == null || !progreso.estaCompletada()) {
            return false;
        }

        MisionCompletada completada = donante.completarMisionActual(periodo);
        Insignia insignia = completada.getInsignia();
        String nombre = donante.getNombre();
        String categoria = donante.getCategoriaActual().getNombre();

        incentivosEventPublisher.publicarMisionCompletada(donante, completada, medio, contacto);
        if (insignia != null) {
            despuesDelCommit(() -> difusorInsigniasService.publicarInsignia(nombre, categoria, insignia));
        }
        return true;
    }

    private void publicarCambioDeCategoriaSiCorresponde(Donante donante, CategoriaDonante categoriaAntes,
                                                        String medio, String contacto) {
        CategoriaDonante categoriaAhora = donante.getCategoriaActual();
        if (categoriaAntes == null || categoriaAntes.equals(categoriaAhora)) {
            return;
        }
        incentivosEventPublisher.publicarCambioCategoria(donante, categoriaAntes, categoriaAhora, medio, contacto);
    }

    private void despuesDelCommit(Runnable accion) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            accion.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                accion.run();
            }
        });
    }

    private Donante buscarOCrearFicha(Long idExterno, String nombre) {
        return donanteRepository.findByIdExterno(idExterno)
                .orElseGet(() -> donanteRepository.save(this.crearFicha(idExterno, nombre)));
    }

    private Donante crearFicha(Long idExterno, String nombre) {
        return this.crearFicha(idExterno, nombre, null);
    }

    private Donante crearFicha(Long idExterno, String nombre, LocalDateTime fechaDeAlta) {
        return new Donante(idExterno, nombre, fechaDeAlta, this.categoriaInicialOFallar());
    }

    private CategoriaDonante categoriaInicialOFallar() {
        List<CategoriaDonante> iniciales = categoriaRepository.findCategoriasIniciales();
        if (iniciales.isEmpty()) {
            throw new BusinessException("No hay ninguna categoría cargada: el sistema de incentivos no está configurado");
        }
        if (iniciales.size() > 1) {
            throw new BusinessException("El catálogo de categorías está mal encadenado: " + iniciales.size()
                    + " categorías sin predecesora (" + iniciales.stream().map(CategoriaDonante::getNombre).toList() + ")");
        }
        return iniciales.getFirst();
    }
}
