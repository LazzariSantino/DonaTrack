package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.portada.DestacadoRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.portada.DestacadoResponse;
import ar.edu.utn.frba.ddsi.donaciones.services.PortadaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/donaciones-service/destacados")
public class PortadaController {

    private final PortadaService portadaService;

    public PortadaController(PortadaService portadaService) {
        this.portadaService = portadaService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
    public List<DestacadoResponse> destacados() {
        return portadaService.destacados();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public DestacadoResponse destacar(@RequestBody DestacadoRequest request) {
        return portadaService.destacar(request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public DestacadoResponse quitar(@PathVariable Long id) {
        return portadaService.quitar(id);
    }
}
