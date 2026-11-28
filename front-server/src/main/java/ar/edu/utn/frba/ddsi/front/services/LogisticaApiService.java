package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionForm;
import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.ChoferResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.RutaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EstadoDelPlanificador;
import ar.edu.utn.frba.ddsi.front.dto.logistica.SolicitudPlanificacionResponse;
import ar.edu.utn.frba.ddsi.front.services.internal.WebApiCallerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class LogisticaApiService {
    private final WebApiCallerService api;
    private final String baseUrl;

    public LogisticaApiService(WebApiCallerService api,
                              @Value("${gateway.url}") String baseUrl) {
        this.api = api;
        this.baseUrl = baseUrl + "/logistica-service";
    }

    public List<EntregaResponse> entregas() {
        return api.getLista(baseUrl + "/entregas", EntregaResponse.class);
    }

    public List<EntregaResponse> entregasDe(Long entidadId) {
        return api.getLista(baseUrl + "/entregas/por-entidad/" + entidadId, EntregaResponse.class);
    }

    public EntregaResponse entregaDeLaDonacion(Long donacionId) {
        return api.get(baseUrl + "/entregas/por-donacion/" + donacionId, EntregaResponse.class);
    }

    public EntregaResponse confirmar(String entregaId, List<String> urlsDeFotos) {
        return api.post(baseUrl + "/entregas/" + entregaId + "/confirmar", Map.of("fotos", urlsDeFotos),
                EntregaResponse.class);
    }

    public EntregaResponse marcarNoRecibida(String entregaId, Object motivo) {
        return api.post(baseUrl + "/entregas/" + entregaId + "/no-recibida", motivo, EntregaResponse.class);
    }

    public List<EntregaResponse> entregasNoRecibidas() {
        return api.getLista(baseUrl + "/entregas?estado=NO_RECIBIDA", EntregaResponse.class);
    }

    // Las dos salidas de una entrega fallida. Pasan por logística para que la entrega quede cerrada
    // en su base: logística le avisa a donaciones, y ahí las donaciones cambian de estado.
    public EntregaResponse devolverADeposito(String entregaId) {
        return api.post(baseUrl + "/entregas/" + entregaId + "/volver-a-deposito", EntregaResponse.class);
    }

    public EntregaResponse reprogramar(String entregaId) {
        return api.post(baseUrl + "/entregas/" + entregaId + "/reprogramar", EntregaResponse.class);
    }

    public List<CamionResponse> camiones() {
        return api.getLista(baseUrl + "/camiones", CamionResponse.class);
    }

    public CamionResponse camion(String id) {
        return api.get(baseUrl + "/camiones/" + id, CamionResponse.class);
    }

    public List<RutaResponse> rutas() {
        return api.getLista(baseUrl + "/rutas", RutaResponse.class);
    }

    public RutaResponse ruta(String id) {
        return api.get(baseUrl + "/rutas/" + id, RutaResponse.class);
    }

    public void planificarAhora() {
        api.post(baseUrl + "/rutas/planificar-ahora", Void.class);
    }

    public RutaResponse iniciarRuta(String rutaId) {
        return api.post(baseUrl + "/rutas/" + rutaId + "/iniciar", RutaResponse.class);
    }

    public EstadoDelPlanificador estadoDelPlanificador() {
        return api.get(baseUrl + "/rutas/planificador", EstadoDelPlanificador.class);
    }

    public List<SolicitudPlanificacionResponse> solicitudesDePlanificacion() {
        return api.getLista(baseUrl + "/rutas/solicitudes-planificacion", SolicitudPlanificacionResponse.class);
    }

    public CamionResponse crearCamion(CamionForm form) {
        return api.post(baseUrl + "/camiones", this.cuerpoDelCamion(form), CamionResponse.class);
    }

    public CamionResponse editarCamion(String id, CamionForm form) {
        return api.put(baseUrl + "/camiones/" + id, this.cuerpoDelCamion(form), CamionResponse.class);
    }

    public void descartarRuta(String id) {
        api.delete(baseUrl + "/rutas/" + id);
    }

    public void borrarCamion(String id) {
        api.delete(baseUrl + "/camiones/" + id);
    }

    public List<RutaResponse> historialDeCamion(String camionId) {
        return api.getLista(baseUrl + "/rutas/por-camion/" + camionId, RutaResponse.class);
    }

    private Map<String, Object> cuerpoDelCamion(CamionForm form) {
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("patente", form.getPatente());
        cuerpo.put("marca", form.getMarca());
        cuerpo.put("modelo", form.getModelo());
        cuerpo.put("capacidadVolumen", form.getCapacidadVolumen());
        cuerpo.put("capacidadDeCarga", form.getCapacidadDeCarga());
        cuerpo.put("altura", form.getAlturaEnMetros());
        return cuerpo;
    }

    public List<ChoferResponse> choferes() {
        return api.getLista(baseUrl + "/choferes", ChoferResponse.class);
    }

    public ChoferResponse chofer(Long legajo) {
        return api.get(baseUrl + "/choferes/" + legajo, ChoferResponse.class);
    }

    public ChoferResponse choferDeLaCuenta(Long legajo) {
        return api.getConTokenDelFront(baseUrl + "/choferes/" + legajo, ChoferResponse.class);
    }

    public ChoferResponse crearChofer(String nombre, String apellido) {
        return api.post(baseUrl + "/choferes", Map.of("nombre", nombre, "apellido", apellido), ChoferResponse.class);
    }

    public ChoferResponse asignarCamion(Long legajo, String camionId) {
        return api.put(baseUrl + "/choferes/" + legajo + "/camion?camionId=" + camionId, ChoferResponse.class);
    }

    public void borrarChofer(Long legajo) {
        api.delete(baseUrl + "/choferes/" + legajo);
    }

    public RutaResponse rutaDelChofer(Long legajo) {
        return api.get(baseUrl + "/choferes/" + legajo + "/ruta", RutaResponse.class);
    }

    public EntregaResponse seguimientoPublico(String token) {
        return api.getConTokenDelFront(baseUrl + "/entregas/seguimiento/" + token, EntregaResponse.class);
    }

    public CamionResponse camionPublico(String id) {
        return api.getConTokenDelFront(baseUrl + "/camiones/" + id, CamionResponse.class);
    }

    public Map<String, CamionResponse> camionesDe(List<EntregaResponse> entregas) {
        Map<String, CamionResponse> camiones = new HashMap<>();
        entregas.stream().map(EntregaResponse::camionId).filter(Objects::nonNull).distinct().forEach(id -> {
            try {
                camiones.put(id, this.camionPublico(id));
            } catch (RuntimeException e) {
            }
        });
        return camiones;
    }
}
