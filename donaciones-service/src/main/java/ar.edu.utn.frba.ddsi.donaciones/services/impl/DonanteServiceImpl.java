package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoFactory;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoWhatsApp;
import ar.edu.utn.frba.ddsi.common.contactos.MedioDeContacto;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.common.padron.FilaDelPadron;
import ar.edu.utn.frba.ddsi.common.padron.TipoDePersona;
import ar.edu.utn.frba.ddsi.donaciones.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.importaciones.ImportacionCsvResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.mappers.DonanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.contactos.MedioContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importadores.ImportacionDeDonantes;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importadores.Importador;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.ImportacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.RubroRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteSyncResponse;
import java.util.List;
import java.util.Optional;

@Service
public class DonanteServiceImpl implements DonanteService {

    private static final Logger log = LoggerFactory.getLogger(DonanteServiceImpl.class);
    private static final int MINIMO_PARA_BUSCAR = 2;
    private static final int RESULTADOS_DE_BUSQUEDA = 20;
    private static final int FILAS_POR_LOTE = 100;
    private static final int DONANTES_POR_LOTE = 100;

    private final DonanteRepository donanteRepository;
    private final RubroRepository rubroRepository;
    private final DonanteMapper donanteMapper;
    private final DonacionesEventPublisher donacionesEventPublisher;
    private final Importador importadorCSV;
    private final ImportacionRepository importacionRepository;
    private final AuthClient authClient;
    private final TransactionTemplate transaccion;

    public DonanteServiceImpl(DonanteRepository donanteRepository, RubroRepository rubroRepository,
                              DonanteMapper donanteMapper, DonacionesEventPublisher donacionesEventPublisher,
                              Importador importadorCSV, ImportacionRepository importacionRepository,
                              AuthClient authClient, PlatformTransactionManager transacciones) {
        this.authClient = authClient;
        this.transaccion = new TransactionTemplate(transacciones);
        this.donanteRepository = donanteRepository;
        this.rubroRepository = rubroRepository;
        this.donanteMapper = donanteMapper;
        this.donacionesEventPublisher = donacionesEventPublisher;
        this.importadorCSV = importadorCSV;
        this.importacionRepository = importacionRepository;
    }

    // El rubro es un catálogo con nombre UNIQUE: dos personas jurídicas del mismo rubro
    // comparten la fila en vez de intentar insertarla dos veces.
    private Rubro buscarOCrearRubro(String nombre) {
        String nombreLimpio = validarCampo(nombre, "El rubro es obligatorio");
        return rubroRepository.findByNombre(nombreLimpio)
                .orElseGet(() -> rubroRepository.save(new Rubro(nombreLimpio)));
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<DonanteResponse> listar(Pageable pagina) {
        Page<Donante> donantes = donanteRepository.findAll(pagina);
        return Pagina.de(donantes.getContent().stream().map(donanteMapper::toResponse).toList(),
                donantes.getNumber(), donantes.getSize(), donantes.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public DonanteResponse findById(Long id) {
        return donanteMapper.toResponse(getDonanteOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public BusquedaDeDonantesResponse buscar(String texto) {
        if (texto == null || texto.trim().length() < MINIMO_PARA_BUSCAR) {
            throw new BusinessException("Escribí al menos " + MINIMO_PARA_BUSCAR + " caracteres para buscar");
        }
        List<DonanteResponse> donantes = donanteRepository.buscar(texto, RESULTADOS_DE_BUSQUEDA).stream()
                .map(donanteMapper::toResponse)
                .toList();
        long coincidencias = donantes.size() < RESULTADOS_DE_BUSQUEDA
                ? donantes.size()
                : donanteRepository.contarCoincidencias(texto);
        return new BusquedaDeDonantesResponse(donantes, coincidencias);
    }

    @Override
    @Transactional
    public DonanteResponse create(DonanteCreateRequest request) {
        validateCreateRequest(request);

        // El medio de contacto se resuelve primero: ahora es el donante quien nace con él.
        MedioDeContacto medioContactoPredeterminado = instanciarMedioDeContacto(request.medioDeContacto());
        Donante nuevoDonante;

        if (request.detalle() instanceof DetallePersonaHumana pHumanaDetalle) {
            Direccion direccionObj = new Direccion(
                    pHumanaDetalle.calle().trim(),
                    pHumanaDetalle.altura(),
                    pHumanaDetalle.piso(),
                    this.limpiar(pHumanaDetalle.departamento()),
                    pHumanaDetalle.localidad().trim(),
                    pHumanaDetalle.provincia().trim(),
                    pHumanaDetalle.codPostal().trim()
            );

            nuevoDonante = new PersonaHumana(
                    pHumanaDetalle.nombre().trim(),
                    pHumanaDetalle.apellido().trim(),
                    pHumanaDetalle.fechaDeNacimiento(),
                    new Documento(this.tipoDeDocumento(pHumanaDetalle.tipoDocumento(), TipoDocumento.DNI),
                            pHumanaDetalle.documento()),
                    Enums.valorDe(Genero.class, pHumanaDetalle.genero(), "genero"),
                    direccionObj,
                    medioContactoPredeterminado
            );
        } else if (request.detalle() instanceof DetallePersonaJuridica pJuridicaDetalle) {
            PersonaJuridica juridica = new PersonaJuridica(
                    pJuridicaDetalle.razonSocial().trim(),
                    Enums.valorDe(TipoOrganizacion.class, pJuridicaDetalle.tipo(), "tipo"),
                    buscarOCrearRubro(pJuridicaDetalle.rubro()),
                    pJuridicaDetalle.cuit().trim(),
                    medioContactoPredeterminado
            );

            if (pJuridicaDetalle.representantes() != null) {
                pJuridicaDetalle.representantes().forEach(representante -> {
                    MedioDeContacto medioRep = instanciarMedioDeContacto(representante.medioDeContacto());
                    juridica.agregarRepresentantes(new Representante(representante.nombre().trim(), representante.apellido().trim(), medioRep));
                });
            }
            nuevoDonante = juridica;
        } else {
            throw new BusinessException("Tipo de donante no reconocido");
        }

        if (nuevoDonante instanceof PersonaJuridica && donanteRepository.existsByDocumento(nuevoDonante.documentoIdentificatorio())) {
            throw new ConflictException("Ya existe un donante con el CUIT "
                    + nuevoDonante.documentoIdentificatorio().numeroFormateado());
        }
        this.agregarOtrosMedios(nuevoDonante, request.otrosMedios(), request.medioPredeterminado());
        for (MedioContacto medio : nuevoDonante.getContactosDisponibles()) {
            if ("EMAIL".equals(medio.getTipo()) && donanteRepository.findByEmail(medio.getValor()).isPresent()) {
                throw new ConflictException("Ya existe un donante con el correo " + medio.getValor());
            }
        }

        Donante donante = donanteRepository.save(nuevoDonante);

        // Después de guardar: publicarlo antes dejaría a incentivos consultando un donante inexistente.
        donacionesEventPublisher.publicarDonanteRegistrado(donante);

        return donanteMapper.toResponse(donante);
    }

    @Override
    @Transactional
    public DonanteResponse update(DonanteUpdateRequest request) {
        validateUpdateRequest(request);
        Donante donante = getDonanteOrThrow(request.id());

        MedioDeContacto nuevoMedio = instanciarMedioDeContacto(request.medioDeContacto());
        if (!donante.tieneMedioDeContacto(nuevoMedio)) {
            donante.agregarMedioDeContacto(nuevoMedio);
        }
        donante.cambiarMedioPredeterminado(nuevoMedio);

        if (donante instanceof PersonaHumana pHumana && request.detalle() instanceof DetallePersonaHumana pHumanaDetalle) {
            pHumana.setNombre(pHumanaDetalle.nombre().trim());
            pHumana.setApellido(pHumanaDetalle.apellido().trim());
            pHumana.setFechaDeNacimiento(pHumanaDetalle.fechaDeNacimiento());
            TipoDocumento tipoActual = pHumana.getDocumento() == null ? TipoDocumento.DNI : pHumana.getDocumento().tipo();
            pHumana.cambiarDocumento(this.tipoDeDocumento(pHumanaDetalle.tipoDocumento(), tipoActual),
                    pHumanaDetalle.documento());
            pHumana.setGenero(Enums.valorDe(Genero.class, pHumanaDetalle.genero(), "genero"));
            Direccion direccionObj = new Direccion(
                    pHumanaDetalle.calle().trim(),
                    pHumanaDetalle.altura(),
                    pHumanaDetalle.piso(),
                    this.limpiar(pHumanaDetalle.departamento()),
                    pHumanaDetalle.localidad().trim(),
                    pHumanaDetalle.provincia().trim(),
                    pHumanaDetalle.codPostal().trim()
            );
            pHumana.setDireccion(direccionObj);

        } else if (donante instanceof PersonaJuridica pJuridica && request.detalle() instanceof DetallePersonaJuridica pJuridicaDetalle) {
            pJuridica.setRazonSocial(pJuridicaDetalle.razonSocial().trim());
            pJuridica.setTipo(Enums.valorDe(TipoOrganizacion.class, pJuridicaDetalle.tipo(), "tipo"));
            pJuridica.setRubro(buscarOCrearRubro(pJuridicaDetalle.rubro()));
            pJuridica.setCuit(pJuridicaDetalle.cuit().trim());

            if (pJuridicaDetalle.representantes() != null) {
                pJuridica.getRepresentantes().clear();
                pJuridicaDetalle.representantes().forEach(representante -> {
                    MedioDeContacto medioRepresentante = instanciarMedioDeContacto(representante.medioDeContacto());
                    pJuridica.agregarRepresentantes(new Representante(representante.nombre().trim(), representante.apellido().trim(), medioRepresentante));
                });
            }
        } else {
            throw new BusinessException("El tipo de detalle enviado no coincide con la naturaleza jurídica/humana del donante actual.");
        }

        return donanteMapper.toResponse(donanteRepository.save(donante));
    }

    @Override
    @Transactional
    public DonanteResponse agregarMedioDeContacto(Long donanteId, MedioDeContactoCreateRequest request) {
        MedioDeContacto medio = this.crearMedio(request);
        Donante donante = getDonanteOrThrow(donanteId);
        donante.agregarMedioDeContacto(medio);
        return donanteMapper.toResponse(donanteRepository.save(donante));
    }

    @Override
    @Transactional
    public DonanteResponse marcarMedioPredeterminado(Long donanteId, Long medioId) {
        Donante donante = getDonanteOrThrow(donanteId);
        donante.cambiarMedioPredeterminado(donante.medioDeContactoConId(medioId));
        return donanteMapper.toResponse(donanteRepository.save(donante));
    }

    @Override
    @Transactional
    public DonanteResponse quitarMedioDeContacto(Long donanteId, Long medioId) {
        Donante donante = getDonanteOrThrow(donanteId);
        donante.quitarMedioDeContacto(donante.medioDeContactoConId(medioId));
        return donanteMapper.toResponse(donanteRepository.save(donante));
    }

    private MedioDeContacto crearMedio(MedioDeContactoCreateRequest request) {
        if (request == null || request.tipo() == null || request.valor() == null || request.valor().isBlank()) {
            throw new BusinessException("Indicá el tipo y el valor del medio de contacto");
        }
        try {
            return ContactoFactory.crearContacto(request.tipo(), request.valor().trim());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Revisá el medio de contacto: " + e.getMessage());
        }
    }

    // El correo nace como predeterminado. Los otros medios se suman y, si la persona eligió
    // uno de ellos para recibir los avisos, pasa a ser ese.
    private void agregarOtrosMedios(Donante donante, List<MedioDeContactoCreateRequest> otrosMedios,
                                    String predeterminado) {
        if (otrosMedios != null) {
            otrosMedios.forEach(medio -> donante.agregarMedioDeContacto(this.crearMedio(medio)));
        }
        if (predeterminado == null || predeterminado.isBlank()) {
            return;
        }
        MedioDeContacto elegido = donante.getContactosDisponibles().stream()
                .filter(medio -> medio.getTipo().equalsIgnoreCase(predeterminado.trim()))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Elegiste " + predeterminado
                        + " como medio predeterminado, pero no lo cargaste"));
        donante.cambiarMedioPredeterminado(elegido);
    }

    private MedioDeContacto instanciarMedioDeContacto(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new BusinessException("El valor del medio de contacto no puede estar vacío");
        }

        String valorLimpio = valor.trim();

        try {
            if (valorLimpio.contains("@")) {
                return new ContactoEmail(valorLimpio);
            } else {
                return new ContactoWhatsApp(valorLimpio);
            }
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Error en formato de contacto: " + e.getMessage());
        }
    }

    // Alimenta la sincronización periódica de incentivos, que solo pide lo nuevo desde su última corrida.
    @Override
    @Transactional(readOnly = true)
    public List<DonanteSyncResponse> getAltasDesde(LocalDateTime desde) {
        return donanteRepository.findAltasDesde(desde).stream()
                .map(donante -> new DonanteSyncResponse(
                        donante.getId(),
                        donante.nombreParaMostrar(),
                        donante.getFechaDeAlta()))
                .toList();
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        Donante donante = getDonanteOrThrow(id);
        donante.darDeBaja(LocalDateTime.now());
        donanteRepository.save(donante);
        donacionesEventPublisher.publicarDonanteDadoDeBaja(id);
    }

    @Override
    @Transactional
    public void eliminarAltaIncompleta(Long id) {
        Donante donante = donanteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Donante no encontrado con ID: " + id));
        if (!donante.getDonaciones().isEmpty()) {
            throw new ConflictException("La persona donante ya tiene donaciones: no es un alta incompleta");
        }
        donanteRepository.delete(donante);
    }

    private Donante getDonanteOrThrow(Long id) {
        return donanteRepository.findById(id)
                .filter(donante -> !donante.estaDadoDeBaja())
                .orElseThrow(() -> new ResourceNotFoundException("Donante no encontrado con ID: " + id));
    }

    private void validateCreateRequest(DonanteCreateRequest request) {
        if (request == null) throw new BusinessException("El cuerpo del donante es obligatorio");
        if (request.medioDeContacto() == null || request.medioDeContacto().isBlank()) {
            throw new BusinessException("medioDeContacto", "El correo electrónico es obligatorio");
        }
        if (!request.medioDeContacto().contains("@")) {
            throw new BusinessException("medioDeContacto", "El medio de contacto principal tiene que ser un correo electrónico");
        }
        switch (request.detalle()) {
            case null -> throw new BusinessException("Los detalles específicos del donante son obligatorios");
            case DetallePersonaHumana humana -> {
                if (humana.nombre() == null || humana.nombre().isBlank())
                    throw new BusinessException("El nombre es obligatorio");
                if (humana.apellido() == null || humana.apellido().isBlank())
                    throw new BusinessException("El apellido es obligatorio");
                if (humana.documento() == null || humana.documento().isBlank())
                    throw new BusinessException("El documento es obligatorio");
                validarDireccion(humana.calle(), humana.altura(), humana.localidad(), humana.provincia(), humana.codPostal());
            }
            case DetallePersonaJuridica juridica -> {
                if (juridica.razonSocial() == null || juridica.razonSocial().isBlank())
                    throw new BusinessException("La razón social es obligatoria");
                if (juridica.cuit() == null || juridica.cuit().isBlank())
                    throw new BusinessException("El CUIT es obligatorio");
                if (juridica.tipo() == null || juridica.tipo().isBlank())
                    throw new BusinessException("El tipo de organización es obligatorio");
                if (juridica.rubro() == null || juridica.rubro().isBlank())
                    throw new BusinessException("El rubro es obligatorio");
            }
            default -> {
            }
        }

    }

    private void validarDireccion(String calle, int altura, String localidad, String provincia, String codPostal) {
        if (calle == null || calle.isBlank()) throw new BusinessException("La calle de la dirección es obligatoria");
        if (altura <= 0) throw new BusinessException("La altura de la dirección debe ser mayor a cero");
        if (localidad == null || localidad.isBlank()) throw new BusinessException("La localidad es obligatoria");
        if (provincia == null || provincia.isBlank()) throw new BusinessException("La provincia es obligatoria");
        if (codPostal == null || codPostal.isBlank()) throw new BusinessException("El código postal es obligatorio");
    }

    private void validateUpdateRequest(DonanteUpdateRequest request) {
        if (request == null) throw new BusinessException("El cuerpo de la actualización es obligatorio");
        if (request.id() == null) throw new BusinessException("El id del donante es obligatorio");
        if (request.medioDeContacto() == null || request.medioDeContacto().isBlank()) {
            throw new BusinessException("El medio de contacto no puede estar vacío");
        }
        if (request.detalle() == null) throw new BusinessException("El detalle de actualización no puede ser nulo");
        if (request.detalle() instanceof DetallePersonaHumana humana) {
            if (humana.nombre() == null || humana.nombre().isBlank()) throw new BusinessException("El nombre es obligatorio");
            if (humana.apellido() == null || humana.apellido().isBlank()) throw new BusinessException("El apellido es obligatorio");
            if (humana.documento() == null || humana.documento().isBlank()) throw new BusinessException("El documento es obligatorio");
            validarDireccion(humana.calle(), humana.altura(), humana.localidad(), humana.provincia(), humana.codPostal());
        } else if (request.detalle() instanceof DetallePersonaJuridica juridica) {
            if (juridica.razonSocial() == null || juridica.razonSocial().isBlank()) throw new BusinessException("La razón social es obligatoria");
            if (juridica.cuit() == null || juridica.cuit().isBlank()) throw new BusinessException("El CUIT es obligatorio");
            if (juridica.tipo() == null || juridica.tipo().isBlank()) throw new BusinessException("El tipo de organización es obligatorio");
            if (juridica.rubro() == null || juridica.rubro().isBlank()) throw new BusinessException("El rubro es obligatorio");
        }
    }

    @Override
    public int verificarInactividadDonante() {
        List<Long> ids = donanteRepository.findIdsDeInactivos();
        LocalDateTime ahora = LocalDateTime.now();
        int avisados = 0;
        for (int desde = 0; desde < ids.size(); desde += DONANTES_POR_LOTE) {
            List<Long> lote = ids.subList(desde, Math.min(desde + DONANTES_POR_LOTE, ids.size()));
            try {
                avisados += transaccion.execute(estado -> this.avisarInactividad(lote, ahora));
            } catch (RuntimeException e) {
                log.error("Falló el lote de avisos de inactividad que empieza en el donante {}: {}",
                        lote.getFirst(), e.getMessage(), e);
            }
        }
        return avisados;
    }

    private int avisarInactividad(List<Long> ids, LocalDateTime ahora) {
        List<Donante> inactivos = ids.stream()
                .map(donanteRepository::findById)
                .flatMap(Optional::stream)
                .filter(Donante::correspondeAvisarInactividad)
                .toList();
        inactivos.forEach(donante -> {
            donacionesEventPublisher.publicarDonanteInactivo(donante, Donante.DIAS_PARA_INACTIVIDAD);
            donante.registrarAvisoDeInactividad(ahora);
            donanteRepository.save(donante);
        });
        return inactivos.size();
    }

    @Override
    @Transactional
    public ImportacionCsvResponse importarDesdeCsv(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("El archivo CSV es obligatorio");
        }

        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new BusinessException("No se pudo leer el archivo CSV: " + e.getMessage());
        }
        int totalDeFilas = importadorCSV.procesarArchivo(new ByteArrayInputStream(contenido)).size();
        String nombre = archivo.getOriginalFilename() == null ? "padron.csv" : archivo.getOriginalFilename();

        ImportacionDeDonantes importacion = importacionRepository.save(new ImportacionDeDonantes(nombre, totalDeFilas));
        donacionesEventPublisher.publicarImportacionPedida(importacion.getId(), new String(contenido, StandardCharsets.UTF_8));
        return this.respuestaDeImportacion(importacion);
    }

    @Override
    public void procesarImportacion(Long idImportacion, String contenido) {
        ImportacionDeDonantes importacion = importacionRepository.findById(idImportacion).orElse(null);
        if (importacion == null || !importacion.estaEnCurso()) {
            log.warn("Pedido de importación {} repetido o desconocido, se descarta.", idImportacion);
            return;
        }
        importacion.empezar();

        List<FilaDelPadron> filas = importadorCSV.procesarArchivo(
                new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)));
        List<String> errores = new ArrayList<>();
        for (int desde = 0; desde < filas.size(); desde += FILAS_POR_LOTE) {
            List<FilaDelPadron> lote = filas.subList(desde, Math.min(desde + FILAS_POR_LOTE, filas.size()));
            for (ResultadoDeFila resultado : this.procesarLote(lote)) {
                resultado.registrarEn(importacion, errores);
            }
            importacionRepository.save(importacion);
        }
        importacion.terminar(errores);
        importacionRepository.save(importacion);

        log.info("Importación de donantes {} finalizada: {} filas, {} creados, {} actualizados, {} errores",
                idImportacion, filas.size(), importacion.getCreados(), importacion.getActualizados(), importacion.getErrores());
    }

    @Override
    public ImportacionCsvResponse ultimaImportacion() {
        return importacionRepository.ultima()
                .map(this::respuestaDeImportacion)
                .orElseThrow(() -> new ResourceNotFoundException("Todavía no se importó ningún padrón"));
    }

    private ImportacionCsvResponse respuestaDeImportacion(ImportacionDeDonantes importacion) {
        return new ImportacionCsvResponse(importacion.getId(), importacion.getArchivo(), importacion.estaEnCurso(),
                importacion.getInicio(), importacion.getFin(), importacion.getTotalDeFilas(),
                importacion.getFilasProcesadas(), importacion.getCreados(), importacion.getActualizados(),
                importacion.getErrores(), List.copyOf(importacion.getDetalleErrores()));
    }

    private List<ResultadoDeFila> procesarLote(List<FilaDelPadron> lote) {
        try {
            return transaccion.execute(estado -> lote.stream().map(this::procesarFilaDelLote).toList());
        } catch (RuntimeException e) {
            log.warn("Falló el lote de importación que empieza en la fila {} ({}); se reintenta fila por fila.",
                    lote.getFirst().numero(), e.getMessage());
            return lote.stream().map(this::procesarFilaSola).toList();
        }
    }

    private ResultadoDeFila procesarFilaDelLote(FilaDelPadron fila) {
        try {
            return ResultadoDeFila.de(procesarFilaCsv(fila));
        } catch (BusinessException e) {
            return ResultadoDeFila.error(fila, e);
        }
    }

    private ResultadoDeFila procesarFilaSola(FilaDelPadron fila) {
        try {
            return ResultadoDeFila.de(Boolean.TRUE.equals(transaccion.execute(estado -> procesarFilaCsv(fila))));
        } catch (Exception e) {
            return ResultadoDeFila.error(fila, e);
        }
    }

    private record ResultadoDeFila(boolean creado, String error) {
        static ResultadoDeFila de(boolean creado) {
            return new ResultadoDeFila(creado, null);
        }

        static ResultadoDeFila error(FilaDelPadron fila, Exception e) {
            log.warn("Error importando fila {} del CSV de donantes: {}", fila.numero(), e.getMessage());
            return new ResultadoDeFila(false, "Fila " + fila.numero() + " (" + fila.correo() + "): " + e.getMessage());
        }

        void registrarEn(ImportacionDeDonantes importacion, List<String> errores) {
            if (error != null) {
                importacion.registrarError();
                errores.add(error);
            } else if (creado) {
                importacion.registrarCreado();
            } else {
                importacion.registrarActualizado();
            }
        }
    }

    private boolean procesarFilaCsv(FilaDelPadron fila) {
        // La misma regla con la que la vista previa prometió qué entraba.
        String motivo = fila.motivoDelRechazo();
        if (motivo != null) {
            throw new BusinessException(motivo);
        }
        TipoDePersona tipoDePersona = fila.tipoDePersona().orElseThrow();
        Documento documento = new Documento(fila.tipoDeDocumento().orElseThrow(), fila.documento());
        MedioDeContacto correo = new ContactoEmail(fila.correo().toLowerCase());
        MedioDeContacto telefono = fila.telefono().isEmpty() ? null : new ContactoWhatsApp(fila.telefono());

        Optional<Donante> donanteExistente = donanteRepository.findByEmail(correo.getValor());
        if (donanteExistente.isPresent()) {
            Donante donante = donanteExistente.get();
            Documento suDocumento = donante.documentoIdentificatorio();
            if (suDocumento != null && !suDocumento.esElMismo(documento.tipo(), documento.numero())) {
                throw new BusinessException("ese correo ya es de un donante con " + suDocumento.tipo().etiqueta() + " "
                        + suDocumento.numeroFormateado() + " y el archivo trae " + documento.numeroFormateado());
            }
            actualizarDatosBasicos(donante, tipoDePersona, fila);
            agregarSiFalta(donante, correo);
            agregarSiFalta(donante, telefono);
            this.invitarSiCorresponde(donante, correo.getValor(), true);
            donanteRepository.save(donante);
            return false;
        }

        if (tipoDePersona == TipoDePersona.JURIDICA && donanteRepository.existsByDocumento(documento)) {
            throw new BusinessException("ese CUIT ya es de un donante con otro correo");
        }
        Donante nuevoDonante = construirDonante(tipoDePersona, fila, documento, correo);
        agregarSiFalta(nuevoDonante, telefono);

        Donante guardado = donanteRepository.save(nuevoDonante);
        donacionesEventPublisher.publicarDonanteRegistrado(guardado);
        this.invitarSiCorresponde(guardado, correo.getValor(), false);
        donanteRepository.save(guardado);
        return true;
    }

    @Override
    @Transactional
    public void invitar(Long id) {
        Donante donante = this.getDonanteOrThrow(id);
        String correo = donante.correo()
                .orElseThrow(() -> new BusinessException("La persona donante no tiene un correo para invitarla"));
        this.invitarSiCorresponde(donante, correo, true);
        donanteRepository.save(donante);
    }

    private void invitarSiCorresponde(Donante donante, String correo, boolean puedeTenerCuenta) {
        LocalDateTime ahora = LocalDateTime.now();
        if (!donante.puedeRecibirInvitacion(ahora) || (puedeTenerCuenta && authClient.tieneCuenta(correo))) {
            return;
        }
        donacionesEventPublisher.publicarDonanteImportado(donante, correo);
        donante.registrarInvitacion(ahora);
    }

    private void agregarSiFalta(Donante donante, MedioDeContacto medio) {
        if (medio != null && !donante.tieneMedioDeContacto(medio)) {
            donante.agregarMedioDeContacto(medio);
        }
    }

    private void actualizarDatosBasicos(Donante donante, TipoDePersona tipoDePersona, FilaDelPadron fila) {
        if (donante instanceof PersonaHumana humana && tipoDePersona == TipoDePersona.HUMANA) {
            humana.setNombre(fila.nombreDePila());
            humana.setApellido(fila.apellido());
        } else if (donante instanceof PersonaJuridica juridica && tipoDePersona == TipoDePersona.JURIDICA) {
            juridica.setRazonSocial(fila.nombre());
        } else {
            throw new BusinessException("ese documento ya es de una persona " + (donante instanceof PersonaHumana ? "humana" : "jurídica"));
        }
    }

    private Donante construirDonante(TipoDePersona tipoDePersona, FilaDelPadron fila, Documento documento,
                                     MedioDeContacto correoObligatorio) {

        return tipoDePersona == TipoDePersona.JURIDICA
                ? new PersonaJuridica(fila.nombre(), null, null, documento.numero(), correoObligatorio)
                : new PersonaHumana(fila.nombreDePila(), fila.apellido(), null, documento, null, null, correoObligatorio);
    }

    private TipoDocumento tipoDeDocumento(String tipo, TipoDocumento siNoViene) {
        return tipo == null || tipo.isBlank() ? siNoViene : this.parsearTipoDocumento(tipo);
    }

    private TipoDocumento parsearTipoDocumento(String tipoDoc) {
        return TipoDocumento.de(tipoDoc)
                .orElseThrow(() -> new BusinessException("Tipo de documento desconocido: '" + tipoDoc + "'"));
    }

    private String validarCampo(String valor, String mensajeError) {
        if (valor == null || valor.isBlank()) {
            throw new BusinessException(mensajeError);
        }
        return valor.trim();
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