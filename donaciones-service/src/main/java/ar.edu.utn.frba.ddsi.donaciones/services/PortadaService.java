package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.portada.DestacadoRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.portada.DestacadoResponse;

import java.util.List;

public interface PortadaService {
    List<DestacadoResponse> destacados();

    DestacadoResponse destacar(DestacadoRequest request);

    DestacadoResponse quitar(Long id);
}
