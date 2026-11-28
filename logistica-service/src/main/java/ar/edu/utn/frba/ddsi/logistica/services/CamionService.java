package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.logistica.events.dto.UbicacionCamionEvent;

import java.util.List;

public interface CamionService {

    List<CamionResponse> getAll();

    CamionResponse findById(String id);

    CamionResponse create(CamionCreateRequest request);

    CamionResponse update(String id, CamionUpdateRequest request);

    void deleteById(String id);

    void procesarUbicacion(UbicacionCamionEvent event);
}
