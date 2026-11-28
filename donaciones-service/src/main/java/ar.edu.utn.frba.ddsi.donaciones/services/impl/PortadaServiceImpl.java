package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.donaciones.dto.portada.DestacadoRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.portada.DestacadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.portada.Destacado;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DestacadoRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.PortadaService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PortadaServiceImpl implements PortadaService {

    private final DestacadoRepository destacadoRepository;
    private final DonacionRepository donacionRepository;

    public PortadaServiceImpl(DestacadoRepository destacadoRepository, DonacionRepository donacionRepository) {
        this.destacadoRepository = destacadoRepository;
        this.donacionRepository = donacionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DestacadoResponse> destacados() {
        return destacadoRepository.todos().stream().map(PortadaServiceImpl::toResponse).toList();
    }

    @Override
    @Transactional
    public DestacadoResponse destacar(DestacadoRequest request) {
        if (request == null || request.donacionId() == null) {
            throw new BusinessException("donacionId", "Falta la donación que se destaca");
        }
        Donacion donacion = donacionRepository.findById(request.donacionId())
                .orElseThrow(() -> new ResourceNotFoundException("Donación no encontrada con ID: " + request.donacionId()));
        if (destacadoRepository.existsDeLaDonacion(donacion.getId())) {
            throw new ConflictException("Esa entrega ya está destacada en la portada");
        }
        return toResponse(destacadoRepository.save(new Destacado(donacion, request.titulo(), request.descripcion(),
                request.lugar(), request.foto(), LocalDateTime.now())));
    }

    @Override
    @Transactional
    public DestacadoResponse quitar(Long id) {
        Destacado destacado = destacadoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el destacado " + id));
        DestacadoResponse respuesta = toResponse(destacado);
        destacadoRepository.delete(destacado);
        return respuesta;
    }

    private static DestacadoResponse toResponse(Destacado destacado) {
        return new DestacadoResponse(destacado.getId(), destacado.getDonacion().getId(), destacado.getTitulo(),
                destacado.getDescripcion(), destacado.getLugar(), destacado.getFoto(), destacado.getFechaDeEntrega(),
                destacado.getFechaDestacado());
    }
}
