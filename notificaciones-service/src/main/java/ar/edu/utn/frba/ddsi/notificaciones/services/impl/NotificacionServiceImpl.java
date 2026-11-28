package ar.edu.utn.frba.ddsi.notificaciones.services.impl;

import ar.edu.utn.frba.ddsi.common.contactos.*;
import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ConteoNotificacionesResponse;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.FiltroNotificaciones;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.EntidadConContactoResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionCreateRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.ResumenNotificacionesResponse;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaExitosaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CambioCategoriaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.CargaRegistradaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonacionAsignadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteImportadoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteInactivoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.MisionCompletadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import ar.edu.utn.frba.ddsi.notificaciones.services.canales.CanalesDeEnvio;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.DestinatarioInvalidoException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.CanalNoDisponibleException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.IntegracionException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.notificaciones.mappers.NotificacionMapper;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.MotivoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificacion.TipoPersona;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores.Notificador;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.NotificacionRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionService;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import ar.edu.utn.frba.ddsi.notificaciones.dto.notificacion.DonacionConContactoResponse;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.RutaIniciadaEvent;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import java.util.Collections;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class NotificacionServiceImpl implements NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionServiceImpl.class);
    private static final int MAXIMO_DE_ULTIMAS = 20;
    private static final int REINTENTOS_POR_VUELTA = 100;

    private final NotificacionRepository notificacionRepository;
    private final NotificacionMapper mapper;
    /** Un notificador por medio. Si dos declararan el mismo, la app no arranca. */
    private final Map<String, Notificador> notificadoresPorMedio;

    private final RestTemplate restTemplate;
    private final String donacionesUrl;
    private final String urlPublica;
    private final String medioDeAdministracion;
    private final String destinoDeAdministracion;
    private final Duration esperaEntreIntentos;
    private final Duration esperaMaxima;
    private final Duration vigenciaDeUnAviso;
    private final CanalesDeEnvio canales;

    public NotificacionServiceImpl(NotificacionRepository notificacionRepository,
                                   NotificacionMapper mapper,
                                   List<Notificador> notificadores,
                                   @Qualifier("restTemplateDeServicios") RestTemplate restTemplate,
                                   @Value("${donaciones.service.url}") String donacionesUrl,
                                   @Value("${donatrack.url-publica}") String urlPublica,
                                   @Value("${donatrack.admin.contacto.medio}") String medioDeAdministracion,
                                   @Value("${donatrack.admin.contacto.destinatario}") String destinoDeAdministracion,
                                   @Value("${donatrack.notificaciones.reintentos.espera}") Duration esperaEntreIntentos,
                                   @Value("${donatrack.notificaciones.reintentos.espera-maxima}") Duration esperaMaxima,
                                   @Value("${donatrack.notificaciones.reintentos.vigencia}") Duration vigenciaDeUnAviso,
                                   CanalesDeEnvio canales) {
        this.esperaEntreIntentos = esperaEntreIntentos;
        this.esperaMaxima = esperaMaxima;
        this.vigenciaDeUnAviso = vigenciaDeUnAviso;
        this.canales = canales;
        this.notificacionRepository = notificacionRepository;
        this.mapper = mapper;
        this.notificadoresPorMedio = notificadores.stream()
                .collect(Collectors.toMap(
                        notificador -> notificador.medio().trim().toUpperCase(),
                        Function.identity()));
        this.restTemplate = restTemplate;
        this.donacionesUrl = donacionesUrl;
        this.urlPublica = urlPublica;
        this.medioDeAdministracion = medioDeAdministracion;
        this.destinoDeAdministracion = destinoDeAdministracion;
        this.notificadoresPorMedio.keySet().forEach(medio -> canales.alCambiarDeEstado(medio, this::avisarCambioDelCanal));
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<NotificacionResponse> buscar(String tipoPersona, Long personaId, List<String> motivos,
                                               Pageable pagina) {
        String tipo = this.bandejaPedida(tipoPersona, personaId);
        List<MotivoNotificacion> motivosBuscados = motivos == null ? List.of() : motivos.stream()
                .map(this::motivoValido)
                .toList();
        Page<Notificacion> encontradas = notificacionRepository.buscar(
                new FiltroNotificaciones(tipo, personaId, motivosBuscados), pagina);
        return Pagina.de(encontradas.getContent(), encontradas.getNumber(), encontradas.getSize(),
                encontradas.getTotalElements()).map(mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ConteoNotificacionesResponse contar(String tipoPersona, Long personaId) {
        String tipo = this.bandejaPedida(tipoPersona, personaId);
        Map<String, Long> porMotivo = notificacionRepository.contarPorMotivo(tipo, personaId);
        long total = porMotivo.values().stream().mapToLong(Long::longValue).sum();
        return new ConteoNotificacionesResponse(total, notificacionRepository.contarNoLeidas(tipo, personaId), porMotivo);
    }

    // Sin tipoPersona ni personaId se consultan todas las bandejas.
    private String bandejaPedida(String tipoPersona, Long personaId) {
        if (tipoPersona == null && personaId == null) {
            return null;
        }
        return validarPersona(tipoPersona, personaId);
    }

    private MotivoNotificacion motivoValido(String motivo) {
        if (!MotivoNotificacion.esValido(motivo)) {
            throw new BusinessException("El motivo '" + motivo + "' no es válido");
        }
        return MotivoNotificacion.valueOf(motivo.trim().toUpperCase());
    }

    @Override
    public ResumenNotificacionesResponse resumenDe(String tipoPersona, Long personaId, int ultimas) {
        String tipo = validarPersona(tipoPersona, personaId);
        if (ultimas < 1 || ultimas > MAXIMO_DE_ULTIMAS) {
            throw new BusinessException("La cantidad de notificaciones recientes debe estar entre 1 y " + MAXIMO_DE_ULTIMAS);
        }
        return mapper.toResumen(
                notificacionRepository.contarNoLeidas(tipo, personaId),
                notificacionRepository.findUltimasDePersona(personaId, tipo, ultimas));
    }

    @Override
    public NotificacionResponse findById(Long id) {
        return mapper.toResponse(getNotificacionOrThrow(id));
    }

    @Override
    public NotificacionResponse create(NotificacionCreateRequest request) {
        validateCreateRequest(request);
        Notificacion notificacionGuardada = enviarYRegistrar(request.medio(), request.destinatario(), request.mensaje(),
                request.personaId(), request.tipoPersona(), MotivoNotificacion.desde(request.motivo()));
        return mapper.toResponse(notificacionGuardada);
    }

    @Override
    public NotificacionResponse marcarComoLeida(Long id) {
        Notificacion notificacion = getNotificacionOrThrow(id);
        notificacion.marcarComoLeida();
        return mapper.toResponse(notificacionRepository.save(notificacion));
    }

    @Override
    @Transactional
    public void marcarTodasComoLeidas(String tipoPersona, Long personaId) {
        String tipo = validarPersona(tipoPersona, personaId);
        for (Notificacion notificacion : notificacionRepository.findNoLeidasDePersona(personaId, tipo)) {
            notificacion.marcarComoLeida();
            notificacionRepository.save(notificacion);
        }
    }

    @Override
    public void deleteById(Long id) {
        Notificacion notificacion = getNotificacionOrThrow(id);
        notificacionRepository.delete(notificacion);
    }

    @Override
    public void procesarDonacionAsignada(DonacionAsignadaEvent evento, boolean esParaEntidad) {
        String medio = esParaEntidad ? evento.medioContactoEntidad() : evento.medioContactoDonante();
        String destinatario = esParaEntidad ? evento.valorContactoEntidad() : evento.valorContactoDonante();

        if (destinatario == null || destinatario.isBlank()) {
            throw new BusinessException("El destino de contacto para la notificación de asignación es obligatorio");
        }

        String mensaje = esParaEntidad
                ? "¡Tienen una nueva donación asignada! Los bienes están listos para cubrir la necesidad: " + evento.descripcionNecesidad()
                : "¡Buenas noticias! Tu donación ha sido asignada con éxito a la entidad: " + evento.nombreEntidad();

        Long personaId = esParaEntidad ? evento.idEntidad() : evento.idDonante();
        String tipoPersona = esParaEntidad ? TipoPersona.ENTIDAD : TipoPersona.DONANTE;

        this.enviarYRegistrar(medio, destinatario, mensaje, personaId, tipoPersona, MotivoNotificacion.DONACION_ASIGNADA);
        if (esParaEntidad) {
            this.copiarARepresentantes(evento.correosRepresentantesEntidad(), destinatario, mensaje,
                    MotivoNotificacion.DONACION_ASIGNADA, "asignación " + evento.idDonacion());
        }
    }

    @Override
    public void procesarDonanteInactivo(DonanteInactivoEvent evento) {
        if (evento.diasInactivo() <= 0) {
            throw new BusinessException("La cantidad de días de inactividad evaluada debe ser mayor a cero");
        }
        if (evento.valorContacto() == null || evento.valorContacto().isBlank()) {
            throw new BusinessException("El donante no posee un destino de contacto válido para enviar alerta");
        }

        String mensaje = "¡Te extrañamos! Hace más de " + evento.diasInactivo() +
                " días que no registramos una donación tuya. Tu ayuda sigue siendo fundamental.";

        this.enviarYRegistrar(evento.medioContacto(), evento.valorContacto(), mensaje,
                evento.idDonante(), TipoPersona.DONANTE, MotivoNotificacion.DONANTE_INACTIVO);
    }

    @Override
    public void procesarDonanteImportado(DonanteImportadoEvent evento) {
        if (evento.valorContacto() == null || evento.valorContacto().isBlank()) {
            throw new BusinessException("El donante importado no tiene un medio de contacto para invitarlo");
        }
        if (evento.invitacion() == null || evento.invitacion().isBlank()) {
            throw new BusinessException("Falta la invitación para que el donante cree su cuenta");
        }

        String mensaje = "¡Hola, " + evento.nombre() + "! UTN Solidaria te sumó a DonaTrack, donde vas a poder "
                + "seguir cada donación que hagas hasta que llega a la entidad que la recibe.\n\n"
                + "Para entrar, elegí un nombre de usuario y una contraseña en este enlace (vale por "
                + JwtTokens.DURACION_INVITACION.toDays() + " días):\n"
                + urlPublica + "/activar-cuenta?token=" + evento.invitacion();
        if (notificacionRepository.yaSeRegistro(evento.idDonante(), TipoPersona.DONANTE, MotivoNotificacion.INVITACION, mensaje.trim())) {
            log.info("La invitación del donante {} ya se había recibido, no se manda de nuevo.", evento.idDonante());
            return;
        }

        this.enviarYRegistrar(evento.medioContacto(), evento.valorContacto(), mensaje,
                evento.idDonante(), TipoPersona.DONANTE, MotivoNotificacion.INVITACION);
    }

    @Override
    public void procesarLoteRecibido(CargaRegistradaEvent evento) {
        if (evento.contactoDonante() == null || evento.contactoDonante().isBlank()) {
            throw new BusinessException("El donante no posee un destino de contacto válido para avisarle que recibimos su donación");
        }

        List<String> bienes = evento.detalleDeBienes() == null ? List.of() : evento.detalleDeBienes();
        int donaciones = evento.cantidadDeDonaciones() == null ? 0 : evento.cantidadDeDonaciones();
        StringBuilder mensaje = new StringBuilder("¡Gracias, " + evento.nombreDonante() + "! Recibimos tu donación en el depósito");
        mensaje.append(bienes.isEmpty() ? "." : ":\n" + String.join("\n", bienes.stream().map(bien -> "- " + bien).toList()));
        if (donaciones > 0) {
            mensaje.append("\n\nQuedó registrada como ").append(donaciones).append(donaciones == 1 ? " donación." : " donaciones.");
        }
        mensaje.append("\n\nPodés seguir cada una hasta que llegue a destino en Mis donaciones: ")
                .append(urlPublica).append("/mis-donaciones");

        this.enviarYRegistrar(evento.medio(), evento.contactoDonante(), mensaje.toString(),
                evento.donanteId(), TipoPersona.DONANTE, MotivoNotificacion.LOTE_RECIBIDO);
    }

    @Override
    public void procesarMisionCompletada(MisionCompletadaEvent evento) {
        if (evento.valorContacto() == null || evento.valorContacto().isBlank()) {
            throw new BusinessException("El donante no posee un destino de contacto válido para enviar felicitación de misión");
        }

        // El mensaje sale por email, SMS o WhatsApp: tiene que mandar a una pantalla de la
        // aplicación, no al archivo de la imagen.
        String mensaje = "¡Felicitaciones! Completaste la misión " + evento.nombreMision()
                + " y ganaste la insignia " + evento.nombreInsignia()
                + ". Podés verla en tus incentivos: " + urlPublica + "/incentivos";

        this.enviarYRegistrar(evento.medioContacto(), evento.valorContacto(), mensaje,
                evento.idDonante(), TipoPersona.DONANTE, MotivoNotificacion.MISION_COMPLETADA);
    }

    @Override
    public void procesarCambioCategoria(CambioCategoriaEvent evento) {
        if (evento.valorContacto() == null || evento.valorContacto().isBlank()) {
            throw new BusinessException("El donante no posee un destino de contacto válido para enviar alerta de categoría");
        }

        String mensaje = "¡Increíble noticia! Acabás de subir de nivel. " +
                "Pasaste de la categoría '" + evento.nombreCategoriaAnterior() +
                "' a tu nueva categoría: '" + evento.nombreCategoriaNueva() + "'. " +
                "¡Tu impacto en la comunidad sigue creciendo!";

        this.enviarYRegistrar(evento.medioContacto(), evento.valorContacto(), mensaje,
                evento.idDonante(), TipoPersona.DONANTE, MotivoNotificacion.CAMBIO_CATEGORIA);
    }

    // No es @Transactional a propósito: si falla el envío, el save() del catch tiene que
    // sobrevivir para auditar el fallo, y en una transacción propia se perdería en el rollback.
    private Notificacion enviarYRegistrar(String medio, String destinatario, String mensaje,
                                          Long personaId, String tipoPersona, MotivoNotificacion motivo) {
        String medioNormalizado = medio.trim().toUpperCase();

        Notificador estrategiaNotificador = notificadoresPorMedio.get(medioNormalizado);
        if (estrategiaNotificador == null) {
            throw new BusinessException("El medio de notificación '" + medio + "' no está soportado en la plataforma actualmente.");
        }

        MedioDeContacto contactoObj = estrategiaNotificador.contactoPara(destinatario.trim());

        // El orden de los parámetros importa: son todos String y el compilador no lo va a avisar.
        Notificacion nuevaNotificacion = new Notificacion(
                mensaje.trim(),
                contactoObj.getValor(),
                contactoObj.getTipo(),
                personaId,
                tipoPersona,
                motivo
        );

        return this.intentarEnvio(estrategiaNotificador, nuevaNotificacion, contactoObj);
    }

    private Notificacion intentarEnvio(Notificador notificador, Notificacion notificacion, MedioDeContacto contacto) {
        LocalDateTime ahora = LocalDateTime.now();
        try {
            canales.enviar(notificador, notificacion, contacto);
            notificacion.registrarEnvio();
        } catch (CanalNoDisponibleException e) {
            log.warn("El envío por {} no está disponible; la notificación queda en espera: {}", notificador.medio(), e.getMessage());
            if (e.sinIntentar()) {
                notificacion.esperarSinIntentar(ahora.plus(esperaEntreIntentos));
            } else {
                notificacion.esperarAlCanal(e.getMessage(), ahora, esperaEntreIntentos, esperaMaxima);
            }
        } catch (DestinatarioInvalidoException e) {
            notificacion.rechazarDestinatario(e.getMessage());
            notificacionRepository.save(notificacion);
            throw new BusinessException("El destinatario " + notificacion.getDestinatario() + " no es válido: " + e.getMessage(), e);
        }
        return notificacionRepository.save(notificacion);
    }

    @Override
    public int reintentarPendientes() {
        LocalDateTime ahora = LocalDateTime.now();
        int enviadas = 0;
        for (Notificacion notificacion : notificacionRepository.paraReintentar(ahora, REINTENTOS_POR_VUELTA)) {
            if (notificacion.vencio(ahora, vigenciaDeUnAviso)) {
                notificacion.vencer();
                notificacionRepository.save(notificacion);
                continue;
            }
            Notificador notificador = notificadoresPorMedio.get(notificacion.getMedio());
            try {
                this.intentarEnvio(notificador, notificacion, notificador.contactoPara(notificacion.getDestinatario()));
                if (notificacion.getProximoIntento() == null) {
                    enviadas++;
                }
            } catch (BusinessException e) {
                log.info("La notificación {} no se reintenta más: {}", notificacion.getId(), e.getMessage());
            }
        }
        return enviadas;
    }

    private void avisarCambioDelCanal(String medio, CircuitBreaker.StateTransition cambio) {
        String hora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        String mensaje = switch (cambio) {
            case CLOSED_TO_OPEN -> "El envío por " + medio + " no está funcionando desde las " + hora
                    + ". Los avisos quedan en espera y se mandan solos cuando vuelva.";
            case HALF_OPEN_TO_CLOSED -> "El envío por " + medio + " volvió a funcionar a las " + hora
                    + ". Se están mandando los avisos que quedaron en espera.";
            default -> null;
        };
        if (mensaje != null) {
            log.warn(mensaje);
            this.notificarSinCortar(new NotificacionCreateRequest(medioDeAdministracion, destinoDeAdministracion, mensaje,
                    TipoPersona.ADMINISTRACION, TipoPersona.ADMIN, MotivoNotificacion.CANAL_DE_ENVIO.name()), "canal " + medio);
        }
    }

    private Notificacion getNotificacionOrThrow(Long id) {
        return notificacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notificación no encontrada con ID: " + id));
    }

    private void validateCreateRequest(NotificacionCreateRequest request) {
        if (request == null) throw new BusinessException("El cuerpo de la notificación es obligatorio");
        if (request.medio() == null) throw new BusinessException("El medio (EMAIL, SMS, WHATSAPP o PLATAFORMA) es obligatorio");
        if (request.destinatario() == null || request.destinatario().isBlank()) {
            throw new BusinessException("El campo destinatario es obligatorio");
        }
        if (request.mensaje() == null || request.mensaje().isBlank()) {
            throw new BusinessException("El contenido del mensaje no puede estar vacío");
        }
        if (request.tipoPersona() != null && !TipoPersona.esValido(request.tipoPersona())) {
            throw new BusinessException("El tipoPersona '" + request.tipoPersona() + "' no es válido. Valores admitidos: "
                    + TipoPersona.admitidos());
        }
        if (request.motivo() != null && !MotivoNotificacion.esValido(request.motivo())) {
            throw new BusinessException("El motivo '" + request.motivo() + "' no es válido. Valores admitidos: "
                    + List.of(MotivoNotificacion.values()));
        }
    }

    private String validarPersona(String tipoPersona, Long personaId) {
        if (personaId == null) {
            throw new BusinessException("El personaId es obligatorio para consultar la bandeja de una persona");
        }
        if (!TipoPersona.esValido(tipoPersona)) {
            throw new BusinessException("El tipoPersona '" + tipoPersona + "' no es válido. Valores admitidos: "
                    + TipoPersona.admitidos());
        }
        return TipoPersona.normalizar(tipoPersona);
    }

    @Override
    public void procesarRutaIniciada(RutaIniciadaEvent event) {
        if (event.entregas() == null) {
            return;
        }

        Map<RutaIniciadaEvent.EntregaEnCamino, List<DonacionConContactoResponse>> donantesPorEntrega = new LinkedHashMap<>();
        Map<RutaIniciadaEvent.EntregaEnCamino, List<EntidadConContactoResponse>> entidadesPorEntrega = new LinkedHashMap<>();
        for (RutaIniciadaEvent.EntregaEnCamino entrega : event.entregas()) {
            donantesPorEntrega.put(entrega, entrega.donacionIds() != null && !entrega.donacionIds().isEmpty()
                    ? obtenerDatosDeDonaciones(entrega.donacionIds()) : List.of());
            entidadesPorEntrega.put(entrega, entrega.entidadBeneficiariaId() != null
                    ? obtenerDatosDeEntidades(List.of(entrega.entidadBeneficiariaId())) : List.of());
        }

        for (RutaIniciadaEvent.EntregaEnCamino entrega : event.entregas()) {
            String enlace = urlPublica + "/seguir/" + entrega.tokenDeSeguimiento();
            notificarDonantes(event.idRuta(), donantesPorEntrega.get(entrega), enlace);
            notificarEntidades(event.idRuta(), entidadesPorEntrega.get(entrega), enlace);
        }
    }

    private void notificarDonantes(String idRuta, List<DonacionConContactoResponse> contactos, String enlace) {
        for (DonacionConContactoResponse contacto : contactos) {
            StringBuilder detalleBienes = new StringBuilder();
            if (contacto.bienes() != null) {
                contacto.bienes().forEach(bien ->
                        detalleBienes.append("- ")
                                .append(bien.cantidad()).append(" ")
                                .append(bien.unidad()).append(" de ")
                                .append(bien.descripcion()).append("\n")
                );
            }

            String mensaje = String.format(
                    "¡Hola! Tu donación registrada el %s ya está en camino a la entidad beneficiaria.\n\n" +
                            "Detalle:\n%s\n" +
                            "Seguí la entrega en vivo: %s",
                    contacto.fechaDonacion(),
                    detalleBienes.toString(),
                    enlace
            );

            notificarSinCortar(new NotificacionCreateRequest(contacto.medioDeContacto(), contacto.destinatario(), mensaje,
                    contacto.donanteId(), TipoPersona.DONANTE, MotivoNotificacion.RUTA_INICIADA.name()), "ruta iniciada " + idRuta);
        }
    }

    private void notificarEntidades(String idRuta, List<EntidadConContactoResponse> contactos, String enlace) {
        for (EntidadConContactoResponse contacto : contactos) {
            String mensaje = String.format(
                    "Estimados miembros de %s,\n\n" +
                            "Les informamos que un transporte ha iniciado su ruta y se dirige hacia su sede con nuevas donaciones.\n" +
                            "Sigan la entrega en vivo: %s",
                    contacto.nombreEntidad(),
                    enlace
            );

            notificarSinCortar(new NotificacionCreateRequest(contacto.medioDeContacto(), contacto.destinatario(), mensaje,
                    contacto.entidadId(), TipoPersona.ENTIDAD, MotivoNotificacion.RUTA_INICIADA.name()), "ruta iniciada " + idRuta);
            this.copiarARepresentantes(contacto.correosRepresentantes(), contacto.destinatario(), mensaje,
                    MotivoNotificacion.RUTA_INICIADA, "ruta iniciada " + idRuta);
        }
    }

    private void copiarARepresentantes(List<String> correos, String principal, String mensaje,
                                       MotivoNotificacion motivo, String contexto) {
        if (correos == null) {
            return;
        }
        correos.stream()
                .filter(correo -> correo != null && !correo.isBlank() && !correo.trim().equalsIgnoreCase(principal))
                .map(correo -> correo.trim().toLowerCase())
                .distinct()
                .forEach(correo -> notificarSinCortar(new NotificacionCreateRequest("EMAIL", correo, mensaje,
                        null, TipoPersona.ENTIDAD, motivo.name()), contexto + " (representante)"));
    }

    private void notificarSinCortar(NotificacionCreateRequest request, String contexto) {
        try {
            this.create(request);
        } catch (Exception e) {
            log.error("No se pudo notificar a {} ({}) [{}]: {}", request.destinatario(), request.medio(), contexto, e.getMessage());
        }
    }

    private List<DonacionConContactoResponse> obtenerDatosDeDonaciones(List<Long> donacionesIds) {
        String url = donacionesUrl + "/donaciones-service/donaciones/contactos-batch";
        try {
            HttpEntity<List<Long>> request = new HttpEntity<>(donacionesIds);
            ResponseEntity<List<DonacionConContactoResponse>> response = restTemplate.exchange(
                    url, HttpMethod.POST, request, new ParameterizedTypeReference<List<DonacionConContactoResponse>>() {}
            );
            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (RestClientException e) {
            throw new IntegracionException("No se pudieron obtener los contactos de las donaciones " + donacionesIds
                    + " desde donaciones-service (" + url + "): " + e.getMessage(), e);
        }
    }

    private List<EntidadConContactoResponse> obtenerDatosDeEntidades(List<Long> entidadesIds) {
        String url = donacionesUrl + "/donaciones-service/entidades/contactos-batch";
        try {
            HttpEntity<List<Long>> request = new HttpEntity<>(entidadesIds);
            ResponseEntity<List<EntidadConContactoResponse>> response = restTemplate.exchange(
                    url, HttpMethod.POST, request, new ParameterizedTypeReference<List<EntidadConContactoResponse>>() {}
            );
            return response.getBody() != null ? response.getBody() : Collections.emptyList();
        } catch (RestClientException e) {
            throw new IntegracionException("No se pudieron obtener los contactos de las entidades " + entidadesIds
                    + " desde donaciones-service (" + url + "): " + e.getMessage(), e);
        }
    }
    @Override
    public void procesarEntregaExitosa(EntregaExitosaEvent event) {
        if (event.entregaId() == null || event.entidadBeneficiariaId() == null
                || event.donacionIds() == null || event.donacionIds().isEmpty()) {
            return;
        }

        String fechaFormateada = event.fechaHora() != null ? event.fechaHora().toLocalDate().toString() : "-";
        String horaFormateada = event.fechaHora() != null ? event.fechaHora().toLocalTime().toString() : "-";

        List<DonacionConContactoResponse> donantes = obtenerDatosDeDonaciones(event.donacionIds());
        List<EntidadConContactoResponse> entidades = obtenerDatosDeEntidades(List.of(event.entidadBeneficiariaId()));
        for (DonacionConContactoResponse donante : donantes) {
            String mensajeDonante = String.format(
                    "¡Excelente noticia! Tu donación registrada el %s ha sido entregada con éxito a la entidad.\n\n" +
                            "--- COMPROBANTE DE ENTREGA ---\n" +
                            "Fecha: %s\n" +
                            "Hora: %s\n" +
                            "Transporte: %s\n" +
                            "------------------------------\n" +
                            "¡Gracias por tu compromiso!",
                    donante.fechaDonacion(), fechaFormateada, horaFormateada, event.camionPatente()
            );
            notificarSinCortar(new NotificacionCreateRequest(donante.medioDeContacto(), donante.destinatario(), mensajeDonante,
                    donante.donanteId(), TipoPersona.DONANTE, MotivoNotificacion.ENTREGA_EXITOSA.name()), "entrega " + event.entregaId());
        }

        if (!entidades.isEmpty()) {
            EntidadConContactoResponse entidad = entidades.get(0);
            String mensajeEntidad = String.format(
                    "Estimados miembros de %s:\n\n" +
                            "Se ha registrado exitosamente la recepción de las donaciones en sus instalaciones.\n\n" +
                            "--- COMPROBANTE DE RECEPCIÓN ---\n" +
                            "Fecha: %s\n" +
                            "Hora: %s\n" +
                            "Transporte responsable: %s\n" +
                            "--------------------------------\n" +
                            "El estado de la donación ha sido actualizado en el sistema.",
                    entidad.nombreEntidad(), fechaFormateada, horaFormateada, event.camionPatente()
            );
            notificarSinCortar(new NotificacionCreateRequest(entidad.medioDeContacto(), entidad.destinatario(), mensajeEntidad,
                    entidad.entidadId(), TipoPersona.ENTIDAD, MotivoNotificacion.ENTREGA_EXITOSA.name()), "entrega " + event.entregaId());
            this.copiarARepresentantes(entidad.correosRepresentantes(), entidad.destinatario(), mensajeEntidad,
                    MotivoNotificacion.ENTREGA_EXITOSA, "entrega " + event.entregaId());
        }
    }

    @Override
    public void procesarEntregaFallida(EntregaFallidaEvent event) {
        if (event.entregaId() == null || event.entidadBeneficiariaId() == null
                || event.donacionIds() == null || event.donacionIds().isEmpty()) {
            return;
        }

        List<EntidadConContactoResponse> entidades = this.entidadesONada(event.entidadBeneficiariaId());
        this.avisarAAdministracion(event, entidades.isEmpty() ? null : entidades.getFirst().nombreEntidad());

        List<DonacionConContactoResponse> donantes = obtenerDatosDeDonaciones(event.donacionIds());
        for (DonacionConContactoResponse donante : donantes) {
            String mensajeDonante = String.format(
                    "Hola. Lamentamos informarte que la entrega de tu donación del %s no pudo concretarse.\n" +
                            "Motivo reportado: %s\n\n" +
                            "El caso está siendo revisado por el equipo de administración.\n" +
                            "Agradecemos tu comprensión y apoyo constante.",
                    donante.fechaDonacion(), event.motivo()
            );
            notificarSinCortar(new NotificacionCreateRequest(donante.medioDeContacto(), donante.destinatario(), mensajeDonante,
                    donante.donanteId(), TipoPersona.DONANTE, MotivoNotificacion.ENTREGA_FALLIDA.name()), "entrega " + event.entregaId());
        }

        if (!entidades.isEmpty()) {
            EntidadConContactoResponse entidad = entidades.get(0);
            String mensajeEntidad = String.format(
                    "Estimados miembros de %s:\n\n" +
                            "Les informamos que el transporte designado no ha podido concretar la entrega de las donaciones.\n" +
                            "Motivo registrado: %s\n\n" +
                            "El caso está siendo revisado por el equipo de administración.\n" +
                            "Nos mantendremos en contacto ante cualquier novedad.",
                    entidad.nombreEntidad(), event.motivo()
            );
            notificarSinCortar(new NotificacionCreateRequest(entidad.medioDeContacto(), entidad.destinatario(), mensajeEntidad,
                    entidad.entidadId(), TipoPersona.ENTIDAD, MotivoNotificacion.ENTREGA_FALLIDA.name()), "entrega " + event.entregaId());
            this.copiarARepresentantes(entidad.correosRepresentantes(), entidad.destinatario(), mensajeEntidad,
                    MotivoNotificacion.ENTREGA_FALLIDA, "entrega " + event.entregaId());
        }
    }

    private void avisarAAdministracion(EntregaFallidaEvent event, String nombreEntidad) {
        String mensaje = "La entrega de " + codigosDe(event.donacionIds())
                + " a " + (nombreEntidad == null ? "la entidad " + event.entidadBeneficiariaId() : nombreEntidad)
                + " no se pudo hacer"
                + (event.motivo() == null || event.motivo().isBlank() ? "" : ": " + event.motivo().strip())
                + ". Hay que reprogramarla.";
        notificarSinCortar(new NotificacionCreateRequest(medioDeAdministracion, destinoDeAdministracion, mensaje,
                TipoPersona.ADMINISTRACION, TipoPersona.ADMIN, MotivoNotificacion.ENTREGA_FALLIDA.name()),
                "entrega " + event.entregaId());
    }

    private static String codigosDe(List<Long> donacionIds) {
        List<String> codigos = donacionIds.stream().map(id -> "DON-" + id).toList();
        if (codigos.size() == 1) {
            return codigos.getFirst();
        }
        return String.join(", ", codigos.subList(0, codigos.size() - 1)) + " y " + codigos.getLast();
    }

    private List<EntidadConContactoResponse> entidadesONada(Long entidadId) {
        try {
            return obtenerDatosDeEntidades(List.of(entidadId));
        } catch (IntegracionException e) {
            log.warn("Se avisa la entrega fallida sin los datos de la entidad {}: {}", entidadId, e.getMessage());
            return List.of();
        }
    }
}
