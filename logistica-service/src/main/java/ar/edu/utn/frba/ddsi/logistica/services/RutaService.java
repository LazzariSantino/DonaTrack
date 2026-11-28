package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionCallbackRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;

import java.util.List;
import java.util.Optional;

public interface RutaService {

    List<RutaResponse> getAll();

    RutaResponse findById(String id);

    void recibirPlanificacion(RutaPlanificacionCallbackRequest request);

    void descartar(String id);

    RutaResponse iniciarRuta(String id);
    List<RutaResponse> historialDeCamion(String camionId);
    Optional<RutaResponse> activaDeCamion(String camionId);
}