package ar.edu.utn.frba.ddsi.donaciones.events;

import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.donaciones.events.dto.DonacionAsignadaEvent;
import ar.edu.utn.frba.ddsi.donaciones.events.dto.DonanteInactivoEvent;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeSalida;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mensajeria.MensajeSalienteDeDonaciones;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DonacionesEventPublisher {

    private static final org.slf4j.Logger log = LoggerFactory.getLogger(DonacionesEventPublisher.class);

    private final BandejaDeSalida<MensajeSalienteDeDonaciones> bandejaDeSalida;
    private final String routingKeyAsignacion;
    private final String routingKeyInactivo;
    private final String routingKeyRegistrado;
    private final String routingKeyDadoDeBaja;
    private final String routingKeyCargaRegistrada;
    private final String routingKeyDonacionRecibida;
    private final String routingKeyImportacionPedida;
    private final String routingKeyImportado;
    private final JwtTokens jwtTokens;

    public DonacionesEventPublisher(
            BandejaDeSalida<MensajeSalienteDeDonaciones> bandejaDeSalida,
            @Value("${donatrack.events.routing-keys.donacion-asignada}") String routingKeyAsignacion,
            @Value("${donatrack.events.routing-keys.donante-inactivo}") String routingKeyInactivo,
            @Value("${donatrack.events.routing-keys.donante-registrado}") String routingKeyRegistrado,
            @Value("${donatrack.events.routing-keys.donante-dado-de-baja}") String routingKeyDadoDeBaja,
            @Value("${donatrack.events.routing-keys.carga-registrada}") String routingKeyCargaRegistrada,
            @Value("${donatrack.events.routing-keys.donacion-recibida}") String routingKeyDonacionRecibida,
            @Value("${donatrack.events.routing-keys.importacion-pedida}") String routingKeyImportacionPedida,
            @Value("${donatrack.events.routing-keys.donante-importado}") String routingKeyImportado,
            JwtTokens jwtTokens
    ) {
        this.bandejaDeSalida = bandejaDeSalida;
        this.routingKeyAsignacion = routingKeyAsignacion;
        this.routingKeyInactivo = routingKeyInactivo;
        this.routingKeyRegistrado = routingKeyRegistrado;
        this.routingKeyDadoDeBaja = routingKeyDadoDeBaja;
        this.routingKeyCargaRegistrada = routingKeyCargaRegistrada;
        this.routingKeyDonacionRecibida = routingKeyDonacionRecibida;
        this.routingKeyImportacionPedida = routingKeyImportacionPedida;
        this.routingKeyImportado = routingKeyImportado;
        this.jwtTokens = jwtTokens;
    }

    public void publicarImportacionPedida(Long idImportacion, String contenido) {
        bandejaDeSalida.guardar(routingKeyImportacionPedida, new ImportacionPedidaEvent(idImportacion, contenido));
        log.info("Evento ImportacionPedida guardado en la bandeja de salida: importacionId={}", idImportacion);
    }

    public void publicarDonacionAsignada(Donacion donacion, Necesidad necesidad) {
        DonacionAsignadaEvent event = toDonacionAsignadaEvent(donacion, necesidad);
        bandejaDeSalida.guardar(routingKeyAsignacion, event);
        log.info("Evento DonacionAsignada guardado en la bandeja de salida: donacionId={} entidadId={}", event.idDonacion(), event.idEntidad());
    }

    // Adelanta el alta en incentivos; si el mensaje se pierde no pasa nada, la sincronización lo recupera.
    public void publicarDonanteRegistrado(Donante donante) {
        DonanteRegistradoEvent event = new DonanteRegistradoEvent(
                donante.getId(),
                donante.nombreParaMostrar());
        bandejaDeSalida.guardar(routingKeyRegistrado, event);
        log.info("Evento DonanteRegistrado guardado en la bandeja de salida: donanteId={}", event.idDonante());
    }

    public void publicarDonanteImportado(Donante donante, String email) {
        DonanteImportadoEvent event = new DonanteImportadoEvent(
                donante.getId(),
                donante.nombreParaMostrar(),
                donante.getMedioPredeterminado().getTipo(),
                donante.getMedioPredeterminado().getValor(),
                jwtTokens.invitacion(donante.getId(), email));
        bandejaDeSalida.guardar(routingKeyImportado, event);
        log.info("Evento DonanteImportado guardado en la bandeja de salida: donanteId={}", event.idDonante());
    }

    // Si el mensaje se pierde, la ficha de incentivos queda sin donante pero no traba nada.
    public void publicarDonanteDadoDeBaja(Long idDonante) {
        bandejaDeSalida.guardar(routingKeyDadoDeBaja, new DonanteDadoDeBajaEvent(idDonante));
        log.info("Evento DonanteDadoDeBaja guardado en la bandeja de salida: donanteId={}", idDonante);
    }

    public void publicarDonanteInactivo(Donante donante, int diasInactivo) {
        DonanteInactivoEvent event = toDonanteInactivoEvent(donante, diasInactivo);
        bandejaDeSalida.guardar(routingKeyInactivo, event);
        log.info("Evento DonanteInactivo guardado en la bandeja de salida: donanteId={}", event.idDonante());
    }

    public void publicarCargaRegistrada(CargaDonacionRegistradaEvent event) {
        bandejaDeSalida.guardar(routingKeyCargaRegistrada, event);
        log.info("Evento CargaDonacionRegistrada guardado en la bandeja de salida: cargaId={} donanteId={}",
                event.cargaId(), event.donanteId());
    }

    public void publicarDonacionRecibida(DonacionRecibidaEvent event) {
        bandejaDeSalida.guardar(routingKeyDonacionRecibida, event);
        log.info("Evento DonacionRecibida guardado en la bandeja de salida: donanteId={} entidadId={}",
                event.donanteId(), event.entidadBeneficiariaId());
    }

    private DonacionAsignadaEvent toDonacionAsignadaEvent(Donacion donacion, Necesidad necesidad) {
        return new DonacionAsignadaEvent(
                donacion.getId(),
                necesidad.getEntidadNecesitada().getId(),
                donacion.getDonante().getId(),
                necesidad.getEntidadNecesitada().getRazonSocial(),
                necesidad.getDescripcion(),
                donacion.getDonante().getMedioPredeterminado().getTipo(),
                donacion.getDonante().getMedioPredeterminado().getValor(),
                necesidad.getEntidadNecesitada().getMedioDeContacto().getTipo(),
                necesidad.getEntidadNecesitada().getMedioDeContacto().getValor(),
                LocalDateTime.now(),
                List.copyOf(necesidad.getEntidadNecesitada().getCorreosPersonasRepresentantes())
        );
    }

    private DonanteInactivoEvent toDonanteInactivoEvent(Donante donante, int diasInactivo) {
        return new DonanteInactivoEvent(
                donante.getId(),
                donante.getMedioPredeterminado().getTipo(),
                donante.getMedioPredeterminado().getValor(),
                diasInactivo,
                LocalDateTime.now()
        );
    }
}