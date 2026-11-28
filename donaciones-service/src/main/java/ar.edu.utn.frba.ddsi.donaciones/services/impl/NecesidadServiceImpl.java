package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienDonadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.AsignacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.PeriodoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadUpdateRequest;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FrecuenciaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.NecesidadService;
import ar.edu.utn.frba.ddsi.donaciones.mappers.DonacionMapper;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.ResumenNecesidadesResponse;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroNecesidades;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class NecesidadServiceImpl implements NecesidadService {

    private final NecesidadRepository necesidadRepository;
    private final DonacionMapper donacionMapper;
    private final SubcategoriaRepository subcategoriaRepository;
    private final EntidadBeneficiariaRepository entidadBeneficiariaRepository;
    private final FrecuenciaRepository frecuenciaRepository;

    public NecesidadServiceImpl(NecesidadRepository necesidadRepository,
                                SubcategoriaRepository subcategoriaRepository,
                                EntidadBeneficiariaRepository entidadBeneficiariaRepository,
                                FrecuenciaRepository frecuenciaRepository,
                                DonacionMapper donacionMapper) {
        this.necesidadRepository = necesidadRepository;
        this.donacionMapper = donacionMapper;
        this.subcategoriaRepository = subcategoriaRepository;
        this.entidadBeneficiariaRepository = entidadBeneficiariaRepository;
        this.frecuenciaRepository = frecuenciaRepository;
    }

    // Sin filtro de estado pagina la base. El estado sale del período vigente (no es una
    // columna), así que con ese filtro se traen las que cumplen el resto, se filtran acá y
    // se recorta la página: son las de una entidad o, para el admin, las de todas.
    @Override
    @Transactional(readOnly = true)
    public Pagina<NecesidadResponse> buscar(FiltroNecesidades filtro, Set<EstadoNecesidad> estados, Pageable pagina) {
        if (estados.isEmpty() && !filtro.seFiltraEnMemoria()) {
            Page<Necesidad> encontradas = necesidadRepository.buscar(filtro, pagina);
            return Pagina.de(encontradas.getContent(), encontradas.getNumber(), encontradas.getSize(),
                    encontradas.getTotalElements()).map(this::toResponse);
        }
        List<Necesidad> enEseEstado = necesidadRepository.buscar(filtro, pagina.getSort()).stream()
                .filter(necesidad -> estados.isEmpty() || estados.contains(necesidad.estado()))
                .filter(necesidad -> switch (filtro.vigencia()) {
                    case ACTIVAS -> true;
                    case VIGENTES -> !necesidad.esPasada();
                    case PASADAS -> necesidad.esPasada();
                })
                .sorted(ordenSegun(filtro.vigencia()))
                .toList();
        int desde = (int) Math.min(pagina.getOffset(), enEseEstado.size());
        int hasta = Math.min(desde + pagina.getPageSize(), enEseEstado.size());
        return Pagina.de(enEseEstado.subList(desde, hasta), pagina.getPageNumber(), pagina.getPageSize(),
                enEseEstado.size()).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenNecesidadesResponse resumir(FiltroNecesidades filtro) {
        List<Necesidad> necesidades = necesidadRepository.buscar(filtro, Sort.unsorted());
        long satisfechas = necesidades.stream().filter(Necesidad::estaSatisfecha).count();
        long recurrentes = necesidades.stream().filter(n -> n.getTipo() instanceof TipoRecurrente).count();
        return new ResumenNecesidadesResponse(necesidades.size(), necesidades.size() - satisfechas, satisfechas,
                necesidades.size() - recurrentes, recurrentes);
    }

    @Override
    @Transactional(readOnly = true)
    public NecesidadResponse findById(Long id) {
        return toResponse(getNecesidadOrThrow(id));
    }

    @Override
    @Transactional
    public NecesidadResponse create(NecesidadCreateRequest request) {
        validateNecesidadCreateRequest(request);
        EntidadBeneficiaria entidad = getEntidadOrThrow(request.entidadBeneficiariaId());
        Subcategoria subcategoria = getSubcategoriaOrThrow(request.subcategoriaId());

        Necesidad necesidad = new Necesidad(
                request.descripcion().trim(), subcategoria,
                request.cantidadRequerida(), Enums.valorDe(Unidad.class, request.unidad(), "unidad"), entidad
        );
        aplicarTipo(necesidad, request.tipoNecesidad(), request.motivo(),
                request.frecuenciaNombre(), request.frecuenciaDias());
        necesidadRepository.save(necesidad);
        return toResponse(necesidad);
    }

    @Override
    @Transactional
    public NecesidadResponse update(NecesidadUpdateRequest request) {
        validateNecesidadUpdateRequest(request);
        Necesidad necesidad = getNecesidadOrThrow(request.id());
        EntidadBeneficiaria entidad = getEntidadOrThrow(request.entidadBeneficiariaId());
        Subcategoria subcategoria = getSubcategoriaOrThrow(request.subcategoriaId());

        necesidad.setDescripcion(request.descripcion().trim());
        necesidad.setSubcategoria(subcategoria);
        necesidad.setCantidadRequerida(request.cantidadRequerida());
        necesidad.setUnidad(Enums.valorDe(Unidad.class, request.unidad(), "unidad"));
        aplicarTipo(necesidad, request.tipoNecesidad(), request.motivo(),
                request.frecuenciaNombre(), request.frecuenciaDias());
        necesidad.setEntidadNecesitada(entidad);

        necesidadRepository.save(necesidad);
        return toResponse(necesidad);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Necesidad necesidad = getNecesidadOrThrow(id);
        necesidad.darDeBaja(LocalDateTime.now());
        necesidadRepository.save(necesidad);
    }

    // El tipo ya no es un objeto que se arma aparte y se enchufa: la Necesidad lo cambia
    // junto con las columnas de la recurrencia, que son suyas.
    private void aplicarTipo(Necesidad necesidad, String tipo, String motivo,
                             String frecuenciaNombre, Integer frecuenciaDias) {
        if (tipo == null || tipo.isBlank()) {
            throw new BusinessException("El tipoNecesidad es obligatorio (EXTRAORDINARIA o RECURRENTE)");
        }
        switch (tipo.trim().toUpperCase()) {
            case "EXTRAORDINARIA" -> {
                if (motivo == null || motivo.isBlank()) {
                    throw new BusinessException("El motivo es obligatorio para una necesidad EXTRAORDINARIA");
                }
                necesidad.hacerExtraordinaria(motivo.trim());
            }
            case "RECURRENTE" -> {
                if (frecuenciaDias == null || frecuenciaDias <= 0) {
                    throw new BusinessException("frecuenciaDias es obligatorio y debe ser mayor a cero para necesidades RECURRENTE");
                }
                necesidad.hacerRecurrente(buscarOCrearFrecuencia(frecuenciaNombre, frecuenciaDias));
            }
            default -> throw new BusinessException(
                    "Tipo inválido: '" + tipo + "'. Usá EXTRAORDINARIA o RECURRENTE");
        }
    }

    // La frecuencia es un catálogo con nombre UNIQUE: se reutiliza la fila en vez de crear
    // una por alta. El nombre por defecto sale de los días para que no colisionen dos
    // frecuencias distintas bajo un mismo rótulo genérico.
    private Frecuencia buscarOCrearFrecuencia(String nombrePedido, int dias) {
        String nombre = nombrePedido != null && !nombrePedido.isBlank()
                ? nombrePedido.trim()
                : "Cada " + dias + " días";

        return frecuenciaRepository.findByNombre(nombre)
                .map(existente -> {
                    if (existente.cantidadDias() != dias) {
                        throw new BusinessException("Ya existe una frecuencia '" + nombre + "' de "
                                + existente.cantidadDias() + " días: no se puede redefinir en " + dias);
                    }
                    return existente;
                })
                .orElseGet(() -> frecuenciaRepository.save(new Frecuencia(nombre, dias)));
    }

    private Necesidad getNecesidadOrThrow(Long id) {
        return necesidadRepository.findById(id)
                .filter(necesidad -> !necesidad.estaDadaDeBaja())
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró necesidad con id " + id));
    }

    private Subcategoria getSubcategoriaOrThrow(Long id) {
        return subcategoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró subcategoría con id " + id));
    }

    private EntidadBeneficiaria getEntidadOrThrow(Long id) {
        return entidadBeneficiariaRepository.findById(id)
                .filter(entidad -> !entidad.estaDadaDeBaja())
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró entidad beneficiaria con id " + id));
    }

    // Las vigentes, primero las recurrentes; las pasadas, de la que se cerró más cerca a la más vieja.
    private static Comparator<Necesidad> ordenSegun(FiltroNecesidades.Vigencia vigencia) {
        return switch (vigencia) {
            case VIGENTES -> Comparator.comparing((Necesidad n) -> !(n.getTipo() instanceof TipoRecurrente))
                    .thenComparing(Necesidad::getId, Comparator.reverseOrder());
            case PASADAS -> Comparator.comparing((Necesidad n) -> n.fechaDeCierre().orElse(LocalDateTime.MIN),
                    Comparator.reverseOrder()).thenComparing(Necesidad::getId, Comparator.reverseOrder());
            case ACTIVAS -> (una, otra) -> 0;
        };
    }

    private NecesidadResponse toResponse(Necesidad necesidad) {
        if (necesidad == null) return null;
        List<AsignacionResponse> asignaciones = necesidad.getAsignaciones().stream()
                .map(a -> new AsignacionResponse(toDonacionResponse(a.getDonacion()), a.getFechaDeAsignacion()))
                .toList();
        Subcategoria subcategoria = necesidad.getSubcategoria();
        EntidadBeneficiaria entidad = necesidad.getEntidadNecesitada();
        return new NecesidadResponse(
                necesidad.getId(),
                necesidad.getDescripcion(),
                necesidad.getMotivo(),
                subcategoria != null ? subcategoria.getId() : null,
                subcategoria != null ? subcategoria.getNombre() : null,
                subcategoria != null && subcategoria.getCategoria() != null
                        ? subcategoria.getCategoria().getNombre() : null,
                asignaciones,
                necesidad.getCantidadRequerida(),
                necesidad.getUnidad() != null ? necesidad.getUnidad().name() : null,
                necesidad.cantidadAsignada(),
                necesidad.cantidadRecibida(),
                necesidad.cantidadEnCamino(),
                necesidad.cantidadFaltante(),
                necesidad.cantidadPorAsignar(),
                necesidad.porcentajeCobertura(),
                necesidad.estado().name(),
                necesidad.getTipo() != null ? necesidad.getTipo().getTipoNombre() : null,
                necesidad.getFrecuencia() != null ? necesidad.getFrecuencia().nombre() : null,
                necesidad.getFrecuencia() != null ? necesidad.getFrecuencia().cantidadDias() : null,
                necesidad.getFechaInicio(),
                necesidad.inicioDelPeriodo(),
                necesidad.proximaRenovacion(),
                necesidad.cantidadRecibidaEnElPeriodoAnterior(),
                entidad != null ? entidad.getId() : null,
                entidad != null ? entidad.getRazonSocial() : null,
                necesidad.esPasada(),
                necesidad.estaDadaDeBaja(),
                necesidad.fechaDeCierre().orElse(null),
                necesidad.periodosAnteriores().stream()
                        .map(p -> new PeriodoResponse(p.inicio(), p.fin(), p.recibido(), p.completo()))
                        .toList()
        );
    }

    private DonacionResponse toDonacionResponse(Donacion donacion) {
        return donacionMapper.toResponse(donacion);
    }

    private void validateNecesidadCreateRequest(NecesidadCreateRequest request) {
        if (request == null) throw new BusinessException("El body de la necesidad es obligatorio");
        if (request.entidadBeneficiariaId() == null) throw new BusinessException("El entidadBeneficiariaId es obligatorio");
        validateNecesidadCommonFields(request.descripcion(), request.subcategoriaId(),
                request.cantidadRequerida(), request.tipoNecesidad());
    }

    private void validateNecesidadUpdateRequest(NecesidadUpdateRequest request) {
        if (request == null) throw new BusinessException("El body de la necesidad es obligatorio");
        if (request.id() == null) throw new BusinessException("El id de la necesidad es obligatorio");
        if (request.entidadBeneficiariaId() == null) throw new BusinessException("El entidadBeneficiariaId es obligatorio");
        validateNecesidadCommonFields(request.descripcion(), request.subcategoriaId(),
                request.cantidadRequerida(), request.tipoNecesidad());
    }

    private void validateNecesidadCommonFields(String descripcion, Long subcategoriaId,
                                               double cantidadRequerida, String tipoNecesidad) {
        if (descripcion == null || descripcion.isBlank()) throw new BusinessException("La descripción es obligatoria");
        if (subcategoriaId == null) throw new BusinessException("La subcategoría es obligatoria");
        if (cantidadRequerida <= 0) throw new BusinessException("La cantidad requerida debe ser mayor a cero");
        if (tipoNecesidad == null || tipoNecesidad.isBlank()) throw new BusinessException("El tipoNecesidad es obligatorio");
    }
}
