package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.chofer.ChoferCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.chofer.ChoferResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;

import java.util.List;
import java.util.Optional;

public interface ChoferService {
    List<ChoferResponse> getAll();
    ChoferResponse findByLegajo(Long legajo);
    ChoferResponse create(ChoferCreateRequest request);
    ChoferResponse asignarCamion(Long legajo, String camionId);
    void deleteByLegajo(Long legajo);
    Optional<RutaResponse> rutaEnCurso(Long legajo);
}
