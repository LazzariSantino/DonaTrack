package ar.edu.utn.frba.ddsi.logistica.controllers;

import ar.edu.utn.frba.ddsi.logistica.dto.chofer.ChoferCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.chofer.ChoferResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;
import ar.edu.utn.frba.ddsi.logistica.services.ChoferService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/logistica-service/choferes")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class ChoferController {

    private final ChoferService choferService;

    public ChoferController(ChoferService choferService) {
        this.choferService = choferService;
    }

    @GetMapping
    public List<ChoferResponse> getAll() {
        return choferService.getAll();
    }

    @GetMapping("/{legajo}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esChofer(#legajo)")
    public ChoferResponse getByLegajo(@PathVariable Long legajo) {
        return choferService.findByLegajo(legajo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChoferResponse create(@RequestBody ChoferCreateRequest request) {
        return choferService.create(request);
    }

    @PutMapping("/{legajo}/camion")
    public ChoferResponse asignarCamion(@PathVariable Long legajo, @RequestParam String camionId) {
        return choferService.asignarCamion(legajo, camionId);
    }

    @DeleteMapping("/{legajo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long legajo) {
        choferService.deleteByLegajo(legajo);
    }

    @GetMapping("/{legajo}/ruta")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esChofer(#legajo)")
    public ResponseEntity<RutaResponse> rutaEnCurso(@PathVariable Long legajo) {
        return choferService.rutaEnCurso(legajo)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
