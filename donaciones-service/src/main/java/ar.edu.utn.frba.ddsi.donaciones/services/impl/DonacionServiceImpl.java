package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroDonaciones;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.data.domain.Page;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.incentivos.IncentivosBienDonadoDTO;
import ar.edu.utn.frba.ddsi.donaciones.events.CargaDonacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.mappers.DonacionMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.segmentador.Segmentador;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class DonacionServiceImpl implements DonacionService {

    private final DonacionRepository donacionRepository;
    private final BienRepository bienRepository;
    private final SubcategoriaRepository subcategoriaRepository;
    private final DonanteRepository donanteRepository;
    private final NecesidadRepository necesidadRepository;
    private final Segmentador segmentador;
    private final DonacionMapper mapper;
    private final DonacionesEventPublisher donacionesEventPublisher;
    private final MeterRegistry metricas;

    public DonacionServiceImpl(DonacionRepository donacionRepository, BienRepository bienRepository,
                               SubcategoriaRepository subcategoriaRepository, DonanteRepository donanteRepository,
                               NecesidadRepository necesidadRepository, Segmentador segmentador,
                               DonacionMapper mapper, DonacionesEventPublisher donacionesEventPublisher,
                               MeterRegistry metricas) {
        this.donacionRepository = donacionRepository;
        this.bienRepository = bienRepository;
        this.subcategoriaRepository = subcategoriaRepository;
        this.donanteRepository = donanteRepository;
        this.necesidadRepository = necesidadRepository;
        this.segmentador = segmentador;
        this.mapper = mapper;
        this.donacionesEventPublisher = donacionesEventPublisher;
        this.metricas = metricas;
    }


    @Override
    @Transactional(readOnly = true)
    public Pagina<DonacionResponse> buscar(FiltroDonaciones filtro, Pageable pagina) {
        Page<Donacion> encontradas = this.buscarDonaciones(filtro, pagina);
        return Pagina.de(mapper.toResponses(encontradas.getContent()), encontradas.getNumber(), encontradas.getSize(),
                encontradas.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenDonacionesResponse resumir(FiltroDonaciones alcance) {
        return ResumenDonacionesResponse.de(donacionRepository.resumir(alcance));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Donacion> buscarDonaciones(FiltroDonaciones filtro, Pageable pagina) {
        return donacionRepository.buscar(filtro, pagina);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Donacion> buscarDonacion(Long id) {
        return donacionRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, EntidadBeneficiaria> entidadesDeLasDonaciones(Collection<Long> donacionIds) {
        return necesidadRepository.entidadesDeLasDonaciones(donacionIds);
    }

    @Override
    @Transactional(readOnly = true)
    public DonacionResponse findById(Long id) {
        return mapper.toResponse(getDonacionOrThrow(id));
    }

    @Override
    @Transactional
    public List<DonacionResponse> create(CargaDonacionCreateRequest request) {
        validateCreateRequest(request);

        Donante donante = donanteRepository.findById(request.donanteId())
                .filter(existente -> !existente.estaDadoDeBaja())
                .orElseThrow(() -> new ResourceNotFoundException("Donante no encontrado con ID: " + request.donanteId()));

        CargaDonacion nuevaCarga = new CargaDonacion(
                donante,
                request.descripcion().trim(),
                request.fechaDeCarga() != null ? request.fechaDeCarga() : LocalDateTime.now());

        for (int i = 0; i < request.bienes().size(); i++) {
            nuevaCarga.agregarBienes(procesarEInstanciarBienDonado(request.bienes().get(i), i));
        }

        donacionRepository.saveCargaDonacion(nuevaCarga);
        donante.agregarDonaciones(nuevaCarga);
        donanteRepository.save(donante);

        List<Donacion> donacionesSegmentadas = segmentador.segmentar(nuevaCarga);
        donacionRepository.saveAll(donacionesSegmentadas);
        donacionesSegmentadas.forEach(d -> metricas.counter("donatrack.donaciones.registradas",
                "categoria", d.getSubcategoria().getCategoria().getNombre()).increment());

        List<IncentivosBienDonadoDTO> bienes = nuevaCarga.getBienes().stream()
                .map(bien -> new IncentivosBienDonadoDTO(
                        bien.getBien().getSubcategoria().getCategoria().getId(),
                        bien.getBien().getSubcategoria().getId(),
                        bien.getCantidad(),
                        bien.getUnidad().name()
                )).toList();

        // Publicar, no llamar: incentivos lleva el puntaje y no debe poder demorar ni hacer
        // fallar la carga de una donación. El evento va a la bandeja de salida en esta misma
        // transacción y el relay lo publica después del commit.
        donacionesEventPublisher.publicarCargaRegistrada(new CargaDonacionRegistradaEvent(
                nuevaCarga.getId(),
                donante.getId(),
                donante.nombreParaMostrar(),
                donante.getMedioPredeterminado().getValor(),
                donante.getMedioPredeterminado().getTipo(),
                nuevaCarga.getDescripcion(),
                bienes,
                nuevaCarga.getFechaDeCarga(),
                nuevaCarga.getBienes().stream().map(BienDonado::resumen).toList(),
                donacionesSegmentadas.size()
        ));

        return donacionesSegmentadas.stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public DonacionResponse update(DonacionUpdateRequest request) {
        validateUpdateRequest(request);
        Donacion donacion = getDonacionOrThrow(request.id());

        donacion.setDescripcion(request.descripcion().trim());

        return mapper.toResponse(donacionRepository.save(donacion));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        getDonacionOrThrow(id);
        throw new ConflictException("Las donaciones no se borran porque forman parte del historial. "
                + "Si no se puede entregar, cambiá su estado");
    }

    @Override
    @Transactional
    public DonacionResponse listaParaEntregar(Long id) {
        Donacion donacion = getDonacionOrThrow(id);
        donacion.prepararParaEntregar();
        return mapper.toResponse(donacionRepository.save(donacion));
    }

    @Override
    @Transactional
    public DonacionResponse iniciarTraslado(Long id) {
        Donacion donacion = getDonacionOrThrow(id);
        donacion.iniciarTraslado();
        return mapper.toResponse(donacionRepository.save(donacion));
    }

     @Override
    @Transactional
     public DonacionResponse entregaFallida(Long id, EntregaFallidaRequest request) {
         if (request == null || request.motivo() == null || request.motivo().isBlank()) {
             throw new BusinessException("El motivo de la entrega fallida es obligatorio");
         }
         Donacion donacion = getDonacionOrThrow(id);
         donacion.marcarEntregaFallida(request.motivo().trim());
         return mapper.toResponse(donacionRepository.save(donacion));
     }

     @Override
    @Transactional
     public DonacionResponse marcarComoVencida(Long id) {
         Donacion donacion = getDonacionOrThrow(id);
         donacion.marcarComoVencida();
         desasignarDeNecesidades(donacion);
         return mapper.toResponse(donacionRepository.save(donacion));
     }

     @Override
    @Transactional
     public DonacionResponse volverADeposito(Long id, String motivo) {
         Donacion donacion = getDonacionOrThrow(id);
         donacion.volverADeposito(motivo != null ? motivo.trim() : null);
         desasignarDeNecesidades(donacion);
         return mapper.toResponse(donacionRepository.save(donacion));
     }

    // Una donación que vence o vuelve al depósito deja de cubrir la necesidad: la cantidad
    // vuelve a estar disponible para el matchmaking.
    private void desasignarDeNecesidades(Donacion donacion) {
        necesidadRepository.findByDonacionAsignada(donacion.getId()).ifPresent(necesidad -> {
            necesidad.quitarAsignacion(donacion);
            necesidadRepository.save(necesidad);
        });
    }

    @Override
    @Transactional
    public DonacionResponse confirmarEntrega(Long idDonacion) {
        Donacion donacion = getDonacionOrThrow(idDonacion);
        donacion.confirmarEntrega();

        return mapper.toResponse(donacionRepository.save(donacion));
    }



    @Override
    @Transactional(readOnly = true)
    public List<HistorialEstadosDonacionResponse> obtenerHistorialEstados(Long id) {
        Donacion donacion = getDonacionOrThrow(id);
        return donacion.getHistorialEstados().stream()
                .map(mapper::toHistorialResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DonacionConContactoResponse> obtenerContactosPorDonaciones(List<Long> donacionIds) {
        if (donacionIds == null) return List.of();
        return donacionIds.stream()
                .map(donacionRepository::findById)
                .flatMap(Optional::stream)
                .map(this::toContactoResponse)
                .toList();
    }

    private DonacionConContactoResponse toContactoResponse(Donacion donacion) {
        Donante donante = donacion.getDonante();
        List<BienDonadoDetalle> bienes = donacion.getBienes().stream()
                .map(bien -> new BienDonadoDetalle(
                        bien.getCantidad(),
                        bien.getUnidad().name(),
                        bien.getBien().getDescripcion()
                ))
                .toList();

        return new DonacionConContactoResponse(
                donante.getId(),
                donante.getMedioPredeterminado().getTipo(),
                donante.getMedioPredeterminado().getValor(),
                donacion.getHistorialEstados().getFirst().fecha().toLocalDate(),
                bienes
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<DonacionParaPlanificarResponse> obtenerDonacionesParaPlanificacion() {
        return obtenerDonacionesParaPlanificacion(Pageable.unpaged());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DonacionParaPlanificarResponse> obtenerDonacionesParaPlanificacion(Pageable pageable) {
        Stream<DonacionParaPlanificarResponse> stream = necesidadRepository.findAll().stream()
                .flatMap(necesidad -> necesidad.getAsignaciones().stream()
                        .map(asignacion -> asignacion.getDonacion())
                        .filter(donacion -> donacion.getEstadoActual().estado() == EstadoDonacion.ASIGNACION_REALIZADA)
                        .map(donacion -> toParaPlanificarResponse(donacion, necesidad)));

        if (pageable == null || pageable.isUnpaged()) {
            return stream.toList();
        }

        return stream
                .skip(pageable.getOffset())
                .limit(pageable.getPageSize())
                .toList();
    }

    private DonacionParaPlanificarResponse toParaPlanificarResponse(Donacion donacion, Necesidad necesidad) {
        EntidadBeneficiaria entidad = necesidad.getEntidadNecesitada();
        Direccion direccion = entidad.getDireccion();
        double pesoKg = donacion.getBienes().stream().mapToDouble(this::estimarPesoKg).sum();
        double volumenM3 = donacion.getBienes().stream().mapToDouble(this::estimarVolumenM3).sum();

        return new DonacionParaPlanificarResponse(
                donacion.getId(),
                entidad.getId(),
                direccion.calle(),
                direccion.altura(),
                direccion.piso(),
                direccion.departamento(),
                direccion.localidad(),
                direccion.provincia(),
                direccion.codPostal(),
                entidad.getLatitud(),
                entidad.getLongitud(),
                pesoKg,
                volumenM3
        );
    }

    // El dominio no modela peso/volumen físico: se estima para el ruteo externo, que exige WeightKg/VolumeM3 (> 0).
    private double estimarPesoKg(BienDonado bien) {
        return switch (bien.getUnidad()) {
            case KILOGRAMOS -> bien.getCantidad();
            case GRAMOS -> bien.getCantidad() / 1000.0;
            case LITROS -> bien.getCantidad();
            case UNIDADES -> bien.getCantidad() * 0.5;
        };
    }

    private double estimarVolumenM3(BienDonado bien) {
        return switch (bien.getUnidad()) {
            case KILOGRAMOS, GRAMOS -> estimarPesoKg(bien) * 0.002;
            case LITROS -> bien.getCantidad() / 1000.0;
            case UNIDADES -> bien.getCantidad() * 0.005;
        };
    }

    private Donacion getDonacionOrThrow(Long id) {
        return donacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró la donación con id " + id));
    }

    private void validateCreateRequest(CargaDonacionCreateRequest request) {
        if (request == null) throw new BusinessException("El cuerpo de la donación es obligatorio");
        if (request.donanteId() == null) throw new BusinessException("El donanteId es obligatorio");
        if (request.descripcion() == null || request.descripcion().isBlank()) {
            throw new BusinessException("La descripción de la donación es obligatoria");
        }
        if (request.bienes() == null || request.bienes().isEmpty()) {
            throw new BusinessException("La carga de donación debe contener al menos un bien donado.");
        }
        // Sin esto una fecha futura inflaría la racha del donante en el servicio de incentivos.
        if (request.fechaDeCarga() != null && request.fechaDeCarga().isAfter(LocalDateTime.now())) {
            throw new BusinessException("La fecha de carga no puede ser futura");
        }
    }

    private void validateUpdateRequest(DonacionUpdateRequest request) {
        if (request == null) throw new BusinessException("El cuerpo de la actualización es obligatorio");
        if (request.id() == null) throw new BusinessException("El id de la donación es obligatorio");
        if (request.descripcion() == null || request.descripcion().isBlank()) {
            throw new BusinessException("La descripción a actualizar no puede estar vacía");
        }
    }

    private BienDonado procesarEInstanciarBienDonado(BienDonadoCreateDTO dto, int posicion) {
        String fila = "bienes[" + posicion + "].";
        if (dto == null) throw new BusinessException("Cada bien donado debe tener contenido");
        if (dto.subcategoriaId() == null) {
            throw new BusinessException(fila + "subcategoriaId", "El subcategoriaId del bien es obligatorio");
        }
        if (dto.cantidad() == null || dto.cantidad() <= 0) {
            throw new BusinessException(fila + "cantidad", "La cantidad del bien debe ser mayor a cero");
        }
        Subcategoria subcategoria = subcategoriaRepository.findById(dto.subcategoriaId())
                .stream().findFirst()
                .orElseThrow(() -> new BusinessException(fila + "subcategoriaId",
                        "No hay subcategoría con id: " + dto.subcategoriaId()));

        // Lo que cargó el admin ("Sillas de madera") es lo que compara el algoritmo semántico;
        // sin descripción, el bien se nombra por su subcategoría.
        String descripcionBien = dto.descripcion() != null && !dto.descripcion().isBlank()
                ? dto.descripcion().trim() : subcategoria.getNombre();

        CondicionDelBien condicion = subcategoria.getCategoria().getCondicion();
        Unidad unidad;
        try {
            unidad = Enums.valorDe(Unidad.class, dto.unidad(), "unidad");
        } catch (IllegalArgumentException e) {
            throw new BusinessException(fila + "unidad", e.getMessage());
        }
        EstadoBien estadoFisico;
        try {
            estadoFisico = condicion.estadoFisicoDe(dto.estadoFisico());
        } catch (BusinessException | IllegalArgumentException e) {
            throw new BusinessException(fila + "estadoFisico", e.getMessage());
        }
        LocalDate vencimiento;
        try {
            vencimiento = condicion.vencimientoDe(dto.fechaVencimiento());
        } catch (BusinessException e) {
            throw new BusinessException(fila + "fechaVencimiento", e.getMessage());
        }

        Bien bien = bienRepository.findByDescripcionAndSubcategoria(descripcionBien, subcategoria)
                .orElseGet(() -> bienRepository.save(new Bien(descripcionBien, subcategoria)));

        return new BienDonado(bien, dto.cantidad(), unidad, estadoFisico, vencimiento, dto.foto());
    }
}
