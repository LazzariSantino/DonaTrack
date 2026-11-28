package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.dto.chofer.ChoferCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.chofer.ChoferResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Chofer;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.ChoferRepository;
import ar.edu.utn.frba.ddsi.logistica.services.ChoferService;
import ar.edu.utn.frba.ddsi.logistica.services.RutaService;
import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ChoferServiceImpl implements ChoferService {

    private final ChoferRepository choferRepository;
    private final CamionRepository camionRepository;
    private final RutaService rutaService;

    public ChoferServiceImpl(ChoferRepository choferRepository, CamionRepository camionRepository,
                             RutaService rutaService) {
        this.choferRepository = choferRepository;
        this.camionRepository = camionRepository;
        this.rutaService = rutaService;
    }

    @Override
    public List<ChoferResponse> getAll() {
        return choferRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public ChoferResponse findByLegajo(Long legajo) {
        return this.toResponse(this.getChoferOrThrow(legajo));
    }

    @Override
    public ChoferResponse create(ChoferCreateRequest request) {
        if (request == null || request.nombre() == null || request.nombre().isBlank()) {
            throw new BusinessException("El nombre del chofer es obligatorio");
        }
        if (request.apellido() == null || request.apellido().isBlank()) {
            throw new BusinessException("El apellido del chofer es obligatorio");
        }
        Chofer chofer = new Chofer(choferRepository.proximoLegajo(), request.nombre().trim(), request.apellido().trim());
        return this.toResponse(choferRepository.save(chofer));
    }

    @Override
    public ChoferResponse asignarCamion(Long legajo, String camionId) {
        Chofer chofer = this.getChoferOrThrow(legajo);
        Camion camion = this.getCamionOrThrow(camionId);
        chofer.setCamionAsignado(camion.getIdCamion());
        return this.toResponse(choferRepository.save(chofer));
    }

    @Override
    public void deleteByLegajo(Long legajo) {
        choferRepository.delete(this.getChoferOrThrow(legajo));
    }

    @Override
    public Optional<RutaResponse> rutaEnCurso(Long legajo) {
        Chofer chofer = this.getChoferOrThrow(legajo);
        if (!chofer.tieneCamion()) {
            return Optional.empty();
        }
        return rutaService.activaDeCamion(chofer.getCamionAsignado().toHexString());
    }

    private ChoferResponse toResponse(Chofer chofer) {
        Camion camion = chofer.tieneCamion() ? camionRepository.findById(chofer.getCamionAsignado()).orElse(null) : null;
        return new ChoferResponse(
                chofer.getLegajo(),
                chofer.getNombre(),
                chofer.getApellido(),
                camion != null ? camion.getIdCamion().toHexString() : null,
                camion != null ? camion.getPatente() : null
        );
    }

    private Chofer getChoferOrThrow(Long legajo) {
        return choferRepository.findByLegajo(legajo)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró chofer con legajo " + legajo));
    }

    private Camion getCamionOrThrow(String id) {
        ObjectId objectId;
        try {
            objectId = new ObjectId(id);
        } catch (IllegalArgumentException e) {
            throw new ResourceNotFoundException("No se encontró camión con id " + id);
        }
        return camionRepository.findById(objectId)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró camión con id " + id));
    }
}
