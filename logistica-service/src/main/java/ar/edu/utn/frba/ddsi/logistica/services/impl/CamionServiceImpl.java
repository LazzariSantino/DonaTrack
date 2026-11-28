package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.UbicacionDTO;
import ar.edu.utn.frba.ddsi.logistica.events.dto.UbicacionCamionEvent;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.ReceptorUbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ubicacion;
import ar.edu.utn.frba.ddsi.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.ChoferRepository;
import ar.edu.utn.frba.ddsi.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logistica.services.CamionService;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CamionServiceImpl implements CamionService {

    private static final Logger log = LoggerFactory.getLogger(CamionServiceImpl.class);

    private final CamionRepository camionRepository;
    private final RutaRepository rutaRepository;
    private final ReceptorUbicacionCamion receptorUbicacionCamion;
    private final ChoferRepository choferRepository;

    public CamionServiceImpl(CamionRepository camionRepository, RutaRepository rutaRepository,
                              ReceptorUbicacionCamion receptorUbicacionCamion, ChoferRepository choferRepository) {
        this.camionRepository = camionRepository;
        this.rutaRepository = rutaRepository;
        this.receptorUbicacionCamion = receptorUbicacionCamion;
        this.choferRepository = choferRepository;
    }

    @Override
    public List<CamionResponse> getAll() {
        return camionRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public CamionResponse findById(String id) {
        return toResponse(getCamionOrThrow(id));
    }

    @Override
    public CamionResponse create(CamionCreateRequest request) {
        validate(request.patente(), request.capacidadVolumen(), request.altura(), request.capacidadDeCarga());
        if (camionRepository.existsByPatente(request.patente().trim())) {
            throw new ConflictException("Ya existe un camión con la patente " + request.patente().trim());
        }
        Camion camion = new Camion(request.patente().trim(), this.limpio(request.marca()), this.limpio(request.modelo()),
                request.capacidadVolumen(), request.altura(), request.capacidadDeCarga());
        return toResponse(camionRepository.save(camion));
    }

    @Override
    public CamionResponse update(String id, CamionUpdateRequest request) {
        if (request == null) throw new BusinessException("El body del camión es obligatorio");
        if (request.id() != null && !request.id().equals(id)) {
            throw new BusinessException("El id del cuerpo no coincide con el de la URL");
        }
        validate(request.patente(), request.capacidadVolumen(), request.altura(), request.capacidadDeCarga());

        Camion camion = getCamionOrThrow(id);
        String patente = request.patente().trim();
        camionRepository.findByPatente(patente)
                .filter(otro -> !otro.getIdCamion().equals(camion.getIdCamion()))
                .ifPresent(otro -> {
                    throw new ConflictException("Ya existe un camión con la patente " + patente);
                });
        camion.setPatente(patente);
        camion.setMarca(this.limpio(request.marca()));
        camion.setModelo(this.limpio(request.modelo()));
        camion.setCapacidadVolumen(request.capacidadVolumen());
        camion.setAltura(request.altura());
        camion.setCapacidadDeCarga(request.capacidadDeCarga());
        return toResponse(camionRepository.save(camion));
    }

    @Override
    public void deleteById(String id) {
        Camion camion = getCamionOrThrow(id);
        if (rutaRepository.existsEnCursoDeCamion(camion.getIdCamion())) {
            throw new ConflictException("El camión tiene una ruta en curso: se puede dar de baja cuando la termine");
        }
        choferRepository.findByCamion(camion.getIdCamion()).forEach(chofer -> {
            chofer.setCamionAsignado(null);
            choferRepository.save(chofer);
        });
        camionRepository.delete(camion);
    }

    @Override
    public void procesarUbicacion(UbicacionCamionEvent event) {
        ObjectId camionId;
        try {
            camionId = new ObjectId(event.camionId());
        } catch (IllegalArgumentException e) {
            log.warn("Ubicación recibida con un camionId inválido, se descarta. camionId={}", event.camionId());
            return;
        }

        Camion camion = camionRepository.findById(camionId).orElse(null);
        if (camion == null) {
            log.warn("Ubicación recibida para un camión inexistente, se descarta. camionId={}", event.camionId());
            return;
        }
        if (!tieneRutaEnCurso(camionId)) {
            log.info("Ubicación recibida para un camión sin ruta EN_CURSO, se descarta. camionId={}", event.camionId());
            return;
        }

        Ubicacion ubicacion = new Ubicacion(event.latitud(), event.longitud(), event.velocidad(), event.timestamp());
        receptorUbicacionCamion.recibirUbicacion(camion, ubicacion);
        camionRepository.save(camion);
    }

    private boolean tieneRutaEnCurso(ObjectId camionId) {
        return rutaRepository.existsEnCursoDeCamion(camionId);
    }

    private void validate(String patente, Double capacidadVolumen, Double altura, Double capacidadDeCarga) {
        if (patente == null || patente.isBlank()) throw new BusinessException("La patente del camión es obligatoria");
        if (capacidadVolumen == null || capacidadVolumen <= 0) throw new BusinessException("La capacidad de volumen debe ser mayor a cero");
        if (altura == null || altura <= 0) throw new BusinessException("La altura debe ser mayor a cero");
        if (capacidadDeCarga == null || capacidadDeCarga <= 0) throw new BusinessException("La capacidad de carga debe ser mayor a cero");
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

    private CamionResponse toResponse(Camion camion) {
        ObjectId rutaActualId = buscarRutaActualId(camion.getIdCamion());
        return new CamionResponse(
                camion.getIdCamion().toHexString(),
                camion.getPatente(),
                camion.getMarca(),
                camion.getModelo(),
                camion.getCapacidadVolumen(),
                camion.getAltura(),
                camion.getCapacidadDeCarga(),
                rutaActualId != null ? rutaActualId.toHexString() : null,
                toUbicacionDTO(camion.getUbicacionActual())
        );
    }

    private String limpio(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private UbicacionDTO toUbicacionDTO(Ubicacion ubicacion) {
        if (ubicacion == null) return null;
        return new UbicacionDTO(ubicacion.getLatitud(), ubicacion.getLongitud(), ubicacion.getVelocidad(), ubicacion.getTimestamp());
    }

    private ObjectId buscarRutaActualId(ObjectId camionId) {
        return rutaRepository.findActivaDeCamion(camionId).map(Ruta::getId).orElse(null);
    }
}
