package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.config.DatosDeSesionAdvice;
import ar.edu.utn.frba.ddsi.front.config.ReglasDeFotos;
import ar.edu.utn.frba.ddsi.front.exceptions.AccesoDenegadoException;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import ar.edu.utn.frba.ddsi.front.exceptions.SesionVencidaException;
import ar.edu.utn.frba.ddsi.front.exceptions.RecursoNoEncontradoException;
import ar.edu.utn.frba.ddsi.front.exceptions.ServicioNoDisponibleException;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.ObjectProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.net.URI;

@ControllerAdvice
public class ManejadorDeErrores {
    private static final Logger log = LoggerFactory.getLogger(ManejadorDeErrores.class);

    private final DatosDeSesionAdvice datosDeSesion;
    private final ObjectProvider<Tracer> trazas;
    private final ReglasDeFotos reglasDeFotos;

    public ManejadorDeErrores(DatosDeSesionAdvice datosDeSesion, ObjectProvider<Tracer> trazas,
                              ReglasDeFotos reglasDeFotos) {
        this.datosDeSesion = datosDeSesion;
        this.trazas = trazas;
        this.reglasDeFotos = reglasDeFotos;
    }

    private void conLaSesion(HttpSession sesion, Model model) {
        model.addAttribute("codigoDeError", this.traceIdActual());
        try {
            datosDeSesion.datosDeSesion(sesion, model);
        } catch (RuntimeException e) {
            log.warn("La pantalla de aviso se muestra sin los datos de la sesión: {}", e.getMessage());
        }
    }

    // El traceId del pedido: con ese código se encuentran sus logs y su traza en todos los servicios.
    private String traceIdActual() {
        Tracer tracer = trazas.getIfAvailable();
        Span span = tracer == null ? null : tracer.currentSpan();
        return span == null ? null : span.context().traceId();
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String noEncontrado(RecursoNoEncontradoException e, HttpSession sesion, Model model) {
        this.conLaSesion(sesion, model);
        model.addAttribute("titulo", "No encontrado — DonaTrack");
        model.addAttribute("icono", "buscar");
        model.addAttribute("encabezado", "No encontramos lo que buscabas");
        model.addAttribute("detalle", e.getMessage());
        return "aviso";
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String rutaInexistente(HttpSession sesion, Model model) {
        this.conLaSesion(sesion, model);
        model.addAttribute("titulo", "No encontrado — DonaTrack");
        model.addAttribute("icono", "buscar");
        model.addAttribute("encabezado", "Esta página no existe");
        model.addAttribute("detalle", "Puede que el enlace esté viejo o que la sección haya cambiado de lugar.");
        return "aviso";
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String accesoDenegado(AccesoDenegadoException e) {
        log.warn("Un servicio rechazó el pedido por falta de permisos: {}", e.getMessage());
        return "forward:/403";
    }

    @ExceptionHandler(SesionVencidaException.class)
    public String sesionVencida(SesionVencidaException e, HttpSession sesion) {
        log.info("La sesión venció: {}", e.getMessage());
        sesion.invalidate();
        return "redirect:/login?expirada";
    }

    @ExceptionHandler(RechazoDelServicioException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String rechazado(RechazoDelServicioException e, HttpSession sesion, Model model) {
        this.conLaSesion(sesion, model);
        model.addAttribute("titulo", "No se pudo completar — DonaTrack");
        model.addAttribute("icono", "alerta");
        model.addAttribute("encabezado", "No pudimos completar lo que pediste");
        model.addAttribute("detalle", e.getMessage());
        return "aviso";
    }

    // El límite de multipart corta el pedido antes de que llegue al controller.
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    public String archivoDemasiadoGrande(HttpSession sesion, Model model) {
        this.conLaSesion(sesion, model);
        model.addAttribute("titulo", "Fotos demasiado pesadas — DonaTrack");
        model.addAttribute("icono", "alerta");
        model.addAttribute("encabezado", "Las fotos pesan más de lo permitido");
        model.addAttribute("detalle", "Cada foto puede pesar hasta " + reglasDeFotos.megas()
                + " MB. Volvé atrás y elegí fotos más livianas.");
        return "aviso";
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    public String servicioCaido(ServicioNoDisponibleException e, HttpServletRequest pedido, HttpServletResponse respuesta,
                                HttpSession sesion, Model model) {
        log.error("Un servicio de negocio no respondió: {}", e.getMessage(), e);
        String volverA = this.esUnFormulario(pedido) ? this.paginaDeOrigen(pedido) : null;
        if (volverA != null) {
            FlashMap aviso = RequestContextUtils.getOutputFlashMap(pedido);
            aviso.put("mensaje", Avisos.NO_DISPONIBLE);
            aviso.put("tipoMensaje", Avisos.Tipo.NO_DISPONIBLE);
            return "redirect:" + volverA;
        }
        respuesta.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
        this.conLaSesion(sesion, model);
        model.addAttribute("titulo", "No disponible por ahora — DonaTrack");
        model.addAttribute("icono", "pausa");
        model.addAttribute("encabezado", "Esta sección no está disponible en este momento");
        model.addAttribute("detalle", "Estamos teniendo un problema para mostrar esta información. "
                + "Tus datos están a salvo: intentá de nuevo en unos minutos.");
        model.addAttribute("reintentar", true);
        return "aviso";
    }

    private boolean esUnFormulario(HttpServletRequest pedido) {
        String acepta = pedido.getHeader("Accept");
        return "POST".equalsIgnoreCase(pedido.getMethod()) && acepta != null && acepta.contains("text/html");
    }

    private String paginaDeOrigen(HttpServletRequest pedido) {
        String referer = pedido.getHeader("Referer");
        if (referer == null || referer.isBlank()) {
            return null;
        }
        try {
            URI origen = URI.create(referer);
            if (origen.getHost() != null && !origen.getHost().equalsIgnoreCase(pedido.getServerName())) {
                return null;
            }
            String camino = origen.getRawPath();
            if (camino == null || !camino.startsWith("/") || camino.startsWith("//")) {
                return null;
            }
            return origen.getRawQuery() == null ? camino : camino + "?" + origen.getRawQuery();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
