package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoFactory;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoSMS;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoWhatsApp;
import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionAsignadaRequest;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionRecibidaEvent;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.DonacionRecibidaResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadConContactoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadUpdateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadAsignadaResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.mappers.EntidadBeneficiariaMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.ResumenEntidadesResponse;
import ar.edu.utn.frba.ddsi.donaciones.repositories.FiltroEntidades;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ar.edu.utn.frba.ddsi.donaciones.services.MatchmakingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;

@Service
public class EntidadBeneficiariaServiceImpl implements EntidadBeneficiariaService {
    private final EntidadBeneficiariaRepository entidadBeneficiariaRepository;
    private final NecesidadRepository necesidadRepository;
    private final DonacionRepository donacionRepository;
    private final EntidadBeneficiariaMapper mapper;
    private final DonacionesEventPublisher donacionesEventPublisher;
    private final MatchmakingService matchmakingService;

    public EntidadBeneficiariaServiceImpl(EntidadBeneficiariaRepository entidadBeneficiariaRepository,
                                          NecesidadRepository necesidadRepository,
                                          DonacionRepository donacionRepository,
                                          EntidadBeneficiariaMapper mapper,
                                          DonacionesEventPublisher donacionesEventPublisher,
                                          MatchmakingService matchmakingService) {
        this.entidadBeneficiariaRepository = entidadBeneficiariaRepository;
        this.necesidadRepository = necesidadRepository;
        this.donacionRepository = donacionRepository;
        this.mapper = mapper;
        this.donacionesEventPublisher = donacionesEventPublisher;
        this.matchmakingService = matchmakingService;
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<EntidadResponse> buscar(FiltroEntidades filtro, Pageable pagina) {
        Page<EntidadBeneficiaria> encontradas = entidadBeneficiariaRepository.buscar(filtro, pagina);
        return Pagina.de(encontradas.getContent().stream().map(mapper::toResponse).toList(),
                encontradas.getNumber(), encontradas.getSize(), encontradas.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenEntidadesResponse resumir(FiltroEntidades filtro) {
        Map<String, Long> porTipo = new LinkedHashMap<>();
        long total = 0;
        for (TipoEntidad tipo : TipoEntidad.values()) {
            long cuantas = entidadBeneficiariaRepository.contar(
                    new FiltroEntidades(filtro.texto(), tipo, filtro.ids(), filtro.sinUbicar()));
            porTipo.put(tipo.name(), cuantas);
            total += cuantas;
        }
        return new ResumenEntidadesResponse(total, porTipo);
    }

    @Override
    @Transactional(readOnly = true)
    public EntidadResponse findById(Long id) {
        return mapper.toResponse(getEntidadOrThrow(id));
    }

    @Override
    @Transactional
    public EntidadResponse create(EntidadCreateRequest request) {
        validateCreateRequest(request);

        if (entidadBeneficiariaRepository.existsByRazonSocial(request.razonSocial().trim())) {
            throw new ConflictException("Ya existe una entidad beneficiaria con la razón social '"
                    + request.razonSocial().trim() + "'");
        }

        TipoEntidad tipoEnum = parseTipoEntidad(request.tipo());
        Direccion direccionObj = new Direccion(
                request.calle().trim(),
                request.altura(),
                request.piso(),
                this.limpiar(request.departamento()),
                request.localidad().trim(),
                request.provincia().trim(),
                request.codPostal().trim()
        );
        MedioDeContacto medio = medioDeContacto(request.tipoMedioDeContacto(), request.medioDeContacto().trim());

        EntidadBeneficiaria entidad = new EntidadBeneficiaria(null, tipoEnum, request.razonSocial().trim(), direccionObj, medio);
        entidad.ubicarEn(request.latitud(), request.longitud());

        if (request.correosPersonasRepresentantes() != null) {
            request.correosPersonasRepresentantes().forEach(correo ->
                    entidad.agregarCorreoPersonaRepresentante(new ContactoEmail(correo.trim()))
            );
        }

        entidadBeneficiariaRepository.save(entidad);
        return mapper.toResponse(entidad);
    }

    @Override
    @Transactional
    public EntidadResponse update(EntidadUpdateRequest request) {
        validateUpdateRequest(request);
        EntidadBeneficiaria entidad = getEntidadOrThrow(request.id());

        TipoEntidad tipoEnum = parseTipoEntidad(request.tipo());

        entidad.setTipo(tipoEnum);
        entidad.setRazonSocial(request.razonSocial().trim());
        Direccion direccionObj = new Direccion(
                request.calle().trim(),
                request.altura(),
                request.piso(),
                this.limpiar(request.departamento()),
                request.localidad().trim(),
                request.provincia().trim(),
                request.codPostal().trim()
        );
        entidad.setDireccion(direccionObj);
        entidad.setMedioDeContacto(medioDeContacto(request.tipoMedioDeContacto(), request.medioDeContacto().trim()));
        entidad.ubicarEn(request.latitud(), request.longitud());

        entidad.getCorreosPersonasRepresentantes().clear();
        if (request.correosPersonasRepresentantes() != null) {
            request.correosPersonasRepresentantes().forEach(correo ->
                    entidad.agregarCorreoPersonaRepresentante(new ContactoEmail(correo.trim()))
            );
        }

        entidadBeneficiariaRepository.save(entidad);
        return mapper.toResponse(entidad);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        EntidadBeneficiaria entidad = getEntidadOrThrow(id);
        entidad.darDeBaja(LocalDateTime.now());
        entidadBeneficiariaRepository.save(entidad);
    }

    @Override
    @Transactional
    public void eliminarAltaIncompleta(Long id) {
        EntidadBeneficiaria entidad = entidadBeneficiariaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró entidad beneficiaria con id " + id));
        if (!entidad.getNecesidades().isEmpty()) {
            throw new ConflictException("La entidad ya cargó necesidades: no es un alta incompleta");
        }
        entidadBeneficiariaRepository.delete(entidad);
    }

    @Override
    @Transactional
    public NecesidadAsignadaResponse asignarDonacion(DonacionAsignadaRequest request) {
        if (request == null) throw new BusinessException("El evento de asignación es obligatorio");
        if (request.idNecesidad() == null) throw new BusinessException("El idNecesidad es obligatorio");
        if (request.idDonacion() == null) throw new BusinessException("El idDonacion es obligatorio");

        Necesidad necesidad = this.getNecesidadOrThrow(request.idNecesidad());
        Donacion donacion = getDonacionOrThrow(request.idDonacion());

        if (necesidad.tieneAsignada(donacion)) {
            throw new ConflictException("La donación " + donacion.getId() + " ya está asignada a la necesidad " + necesidad.getId());
        }
        if (!donacion.estaEn(EstadoDonacion.EN_DEPOSITO)) {
            throw new ConflictException("Solo se puede asignar una donación EN_DEPOSITO, y la donación "
                    + donacion.getId() + " está " + donacion.getEstadoActual().estado());
        }
        if (!necesidad.getSubcategoria().getId().equals(donacion.getSubcategoria().getId())) {
            throw new BusinessException("necesidadId", "La donación es de " + donacion.getSubcategoria().getNombre()
                    + " y la necesidad pide " + necesidad.getSubcategoria().getNombre());
        }
        if (!donacion.estaMedidaEn(necesidad.getUnidad())) {
            throw new BusinessException("necesidadId", "La necesidad se mide en "
                    + necesidad.getUnidad().name().toLowerCase() + " y la donación no");
        }
        if (!necesidad.admiteAsignaciones()) {
            throw new BusinessException("necesidadId", "La necesidad ya está cubierta: requiere "
                    + necesidad.getCantidadRequerida() + ", recibió " + necesidad.cantidadRecibida()
                    + " y tiene " + necesidad.cantidadEnCamino() + " en camino");
        }
        if (!matchmakingService.rankingProponeLaNecesidad(donacion.getId(), necesidad.getId())) {
            throw new BusinessException("necesidadId",
                    "La necesidad no está entre las que propone el ranking para esta donación");
        }

        Donacion donacionAsignadaAlEvento;
        double cantidadPorAsignar = necesidad.cantidadPorAsignar();

        if(donacion.cantBienesDonados() <= cantidadPorAsignar){
            donacion.asignar();
            necesidad.agregarAsignacion(donacion);
            donacionAsignadaAlEvento = donacionRepository.save(donacion);
        } else {
            Donacion donacionFraccionada = donacion.fraccionar(cantidadPorAsignar);
            donacionFraccionada.asignar();
            necesidad.agregarAsignacion(donacionFraccionada);
            donacionRepository.save(donacion);
            donacionAsignadaAlEvento = donacionRepository.save(donacionFraccionada);
        }

        necesidadRepository.save(necesidad);

        donacionesEventPublisher.publicarDonacionAsignada(donacionAsignadaAlEvento, necesidad);

        return mapper.toAsignadaResponse(necesidad);
    }

    @Override
    @Transactional
    public DonacionRecibidaResponse recibirDonacion(Long idEntidad, Long idDonacion){
        Donacion donacion = getDonacionOrThrow(idDonacion);
        EntidadBeneficiaria entidad = getEntidadOrThrow(idEntidad);
        // Una entidad sólo confirma lo que le asignaron a ella. Se responde como si la donación
        // no existiera para no revelar qué ids tienen otras entidades.
        boolean esSuya = necesidadRepository.findByDonacionAsignada(idDonacion)
                .map(necesidad -> necesidad.getEntidadNecesitada() != null
                        && idEntidad.equals(necesidad.getEntidadNecesitada().getId()))
                .orElse(false);
        if (!esSuya) {
            throw new ResourceNotFoundException(
                    "La entidad " + idEntidad + " no tiene asignada la donación " + idDonacion);
        }
        donacion.confirmarEntrega();

        Donante donante = donacion.getDonante();

        donacionRepository.save(donacion);
        entidadBeneficiariaRepository.save(entidad);

        LocalDateTime momentoDeEntrega = LocalDateTime.now();

        // El contacto del donante viaja en el evento, que incentivos necesita para avisarle
        // que su donación llegó, pero no forma parte de lo que se le responde a la entidad.
        donacionesEventPublisher.publicarDonacionRecibida(new DonacionRecibidaEvent(
                donacion.getId(),
                donante.getId(),
                donante.nombreParaMostrar(),
                donante.getMedioPredeterminado().getValor(),
                donante.getMedioPredeterminado().getTipo(),
                idEntidad,
                momentoDeEntrega
        ));

        return new DonacionRecibidaResponse(donante.getId(), idEntidad, momentoDeEntrega);

    }

    @Override
    @Transactional(readOnly = true)
    public List<EntidadConContactoResponse> obtenerContactosPorEntidades(List<Long> entidadesIds) {
        if (entidadesIds == null) return List.of();
        return entidadesIds.stream()
                .map(entidadBeneficiariaRepository::findById)
                .flatMap(Optional::stream)
                .map(entidad -> new EntidadConContactoResponse(
                        entidad.getId(),
                        entidad.getMedioDeContacto().getTipo(),
                        entidad.getMedioDeContacto().getValor(),
                        entidad.getRazonSocial(),
                        List.copyOf(entidad.getCorreosPersonasRepresentantes())
                ))
                .toList();
    }

    private EntidadBeneficiaria getEntidadOrThrow(Long id) {
        return entidadBeneficiariaRepository.findById(id)
                .filter(entidad -> !entidad.estaDadaDeBaja())
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró entidad beneficiaria con id " + id));
    }

    private Necesidad getNecesidadOrThrow(Long id) {
        return necesidadRepository.findById(id)
                .filter(necesidad -> !necesidad.estaDadaDeBaja())
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró necesidad con id " + id));
    }

    private Donacion getDonacionOrThrow(Long id) {
        return donacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró donación con id " + id));
    }

    private TipoEntidad parseTipoEntidad(String tipo) {
        try {
            return TipoEntidad.valueOf(tipo.toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("El tipo de entidad '" + tipo + "' no es un tipo válido del sistema");
        }
    }

    // El tipo lo elige quien carga la entidad: un "+54" puede ser tanto SMS como WhatsApp, y adivinarlo
    // mandaba los avisos por un canal que la entidad no usa. Sólo si no viene (un cliente viejo) se deduce
    // del valor, como antes.
    private MedioDeContacto medioDeContacto(String tipo, String valor) {
        if (tipo != null && !tipo.isBlank()) {
            try {
                return ContactoFactory.crearContacto(tipo, valor);
            } catch (IllegalArgumentException e) {
                throw new BusinessException("El contacto de la entidad no es un " + tipo.trim().toLowerCase()
                        + " válido: " + e.getMessage());
            }
        }
        return deducirMedioDeContacto(valor);
    }

    private MedioDeContacto deducirMedioDeContacto(String valor) {
        if (valor.contains("@")) {
            return new ContactoEmail(valor);
        } else if (valor.startsWith("+54")) {
            return new ContactoWhatsApp(valor);
        } else {
            return new ContactoSMS(valor);
        }
    }

    private void validateCreateRequest(EntidadCreateRequest request) {
        if (request == null) throw new BusinessException("El body de la entidad es obligatorio");
        if (request.tipo() == null || request.tipo().isBlank()) throw new BusinessException("El tipo de entidad es obligatorio");
        validateCommonFields(
                request.razonSocial(),
                request.calle(),
                request.altura(),
                request.localidad(),
                request.provincia(),
                request.codPostal(),
                request.medioDeContacto()
        );
    }

    private void validateUpdateRequest(EntidadUpdateRequest request) {
        if (request == null) throw new BusinessException("El body de la entidad es obligatorio");
        if (request.id() == null) throw new BusinessException("El id de la entidad es obligatorio");
        if (request.tipo() == null || request.tipo().isBlank()) throw new BusinessException("El tipo de entidad es obligatorio");
        validateCommonFields(
                request.razonSocial(),
                request.calle(),
                request.altura(),
                request.localidad(),
                request.provincia(),
                request.codPostal(),
                request.medioDeContacto()
        );
    }

    private void validateCommonFields(String razonSocial, String calle, int altura, String localidad, String provincia, String codPostal, String medioDeContacto) {
        if (razonSocial == null || razonSocial.isBlank()) throw new BusinessException("La razón social es obligatoria");
        if (calle == null || calle.isBlank()) throw new BusinessException("La calle de la dirección es obligatoria");
        if (altura <= 0) throw new BusinessException("La altura de la dirección debe ser mayor a cero");
        if (localidad == null || localidad.isBlank()) throw new BusinessException("La localidad es obligatoria");
        if (provincia == null || provincia.isBlank()) throw new BusinessException("La provincia es obligatoria");
        if (codPostal == null || codPostal.isBlank()) throw new BusinessException("El código postal es obligatorio");
        if (medioDeContacto == null || medioDeContacto.isBlank()) throw new BusinessException("El medio de contacto es obligatorio");
    }

    // Un dato opcional ausente se guarda como null. Convertirlo en 0 o en "" inventaría
    // un piso y un departamento que nadie cargó.
    private String limpiar(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
