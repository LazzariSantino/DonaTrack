package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.ConteoDeNotificaciones;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.NotificacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.notificacion.ResumenNotificacionesResponse;
import ar.edu.utn.frba.ddsi.front.services.internal.WebApiCallerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;
import java.util.List;

@Service
public class NotificacionesApiService {
    public static final int POR_PAGINA = 10;
    // El resumen se pide en todas las páginas, para la campana: no puede demorarlas.
    private static final Duration ESPERA_DEL_RESUMEN = Duration.ofSeconds(2);

    private final WebApiCallerService api;
    private final String baseUrl;

    public NotificacionesApiService(WebApiCallerService api,
                                    @Value("${gateway.url}") String baseUrl) {
        this.api = api;
        this.baseUrl = baseUrl + "/notificaciones-service/notificaciones";
    }

    public static final Long ADMINISTRACION = 0L;

    public boolean tieneBandeja(String rol) {
        return "DONANTE".equals(rol) || "ENTIDAD".equals(rol) || "ADMIN".equals(rol);
    }

    public Long personaDeLaBandeja(String rol, Long personaIdActiva) {
        return "ADMIN".equals(rol) ? ADMINISTRACION : personaIdActiva;
    }

    // pagina se cuenta desde 0. motivos vacío: de cualquier motivo.
    public Pagina<NotificacionResponse> de(String tipoPersona, Long personaId, List<String> motivos, int pagina) {
        UriComponentsBuilder url = UriComponentsBuilder.fromUriString(baseUrl)
                .queryParam("tipoPersona", tipoPersona)
                .queryParam("personaId", personaId);
        return api.getPagina(this.paginada(url, motivos, pagina), NotificacionResponse.class);
    }

    public Pagina<NotificacionResponse> todas(List<String> motivos, int pagina) {
        return api.getPagina(this.paginada(UriComponentsBuilder.fromUriString(baseUrl), motivos, pagina),
                NotificacionResponse.class);
    }

    public ConteoDeNotificaciones conteoDe(String tipoPersona, Long personaId) {
        String url = UriComponentsBuilder.fromUriString(baseUrl + "/conteos")
                .queryParam("tipoPersona", tipoPersona)
                .queryParam("personaId", personaId)
                .toUriString();
        return api.get(url, ConteoDeNotificaciones.class);
    }

    public ConteoDeNotificaciones conteoDeTodas() {
        return api.get(baseUrl + "/conteos", ConteoDeNotificaciones.class);
    }

    private String paginada(UriComponentsBuilder url, List<String> motivos, int pagina) {
        url.queryParam("page", Math.max(0, pagina)).queryParam("size", POR_PAGINA);
        motivos.forEach(m -> url.queryParam("motivo", m));
        return url.toUriString();
    }

    public ResumenNotificacionesResponse resumenDe(String tipoPersona, Long personaId, int ultimas) {
        String url = UriComponentsBuilder.fromUriString(baseUrl + "/resumen")
                .queryParam("tipoPersona", tipoPersona)
                .queryParam("personaId", personaId)
                .queryParam("ultimas", ultimas)
                .toUriString();
        return api.get(url, ResumenNotificacionesResponse.class, ESPERA_DEL_RESUMEN);
    }

    public NotificacionResponse notificacion(Long id) {
        return api.get(baseUrl + "/" + id, NotificacionResponse.class);
    }

    public void marcarComoLeida(Long id) {
        api.post(baseUrl + "/" + id + "/leida", NotificacionResponse.class);
    }

    public void marcarTodasComoLeidas(String tipoPersona, Long personaId) {
        String url = UriComponentsBuilder.fromUriString(baseUrl + "/leidas")
                .queryParam("tipoPersona", tipoPersona)
                .queryParam("personaId", personaId)
                .toUriString();
        api.post(url, Void.class);
    }
}
