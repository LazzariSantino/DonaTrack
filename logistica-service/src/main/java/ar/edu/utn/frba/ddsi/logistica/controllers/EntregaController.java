package ar.edu.utn.frba.ddsi.logistica.controllers;

import ar.edu.utn.frba.ddsi.logistica.dto.entrega.ConfirmacionDeRecepcionRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaNoRecibidaRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.FotoEntregaRequest;
import ar.edu.utn.frba.ddsi.logistica.services.EntregaService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/logistica-service/entregas")
@PreAuthorize("hasAnyRole('ADMIN','SERVICIO')")
public class EntregaController {

    private final EntregaService entregaService;

    public EntregaController(EntregaService entregaService) {
        this.entregaService = entregaService;
    }

    @GetMapping
    public List<EntregaResponse> getAll(@RequestParam(required = false) String estado) {
        return entregaService.getAll(estado);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosLogistica.esEntidadDeEntrega(#id)")
    public EntregaResponse getById(@PathVariable String id) {
        return entregaService.findById(id);
    }

    @GetMapping("/por-donacion/{donacionId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosLogistica.esDonanteDeLaDonacion(#donacionId)")
    public EntregaResponse getByDonacionId(@PathVariable Long donacionId) {
        return entregaService.findByDonacionId(donacionId);
    }

    @GetMapping("/seguimiento/{token}")
    public EntregaResponse getBySeguimiento(@PathVariable String token) {
        return entregaService.findByTokenDeSeguimiento(token);
    }

    @GetMapping("/por-entidad/{entidadBeneficiariaId}")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisos.esEntidad(#entidadBeneficiariaId)")
    public List<EntregaResponse> getByEntidadBeneficiariaId(@PathVariable Long entidadBeneficiariaId) {
        return entregaService.findByEntidadBeneficiariaId(entidadBeneficiariaId);
    }

    @PostMapping("/{id}/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosLogistica.esEntidadDeEntrega(#id)")
    public EntregaResponse confirmar(@PathVariable String id,
                                     @RequestBody(required = false) ConfirmacionDeRecepcionRequest request) {
        return entregaService.confirmarRecepcion(id, request == null ? null : request.fotos());
    }

    @PostMapping("/{id}/no-recibida")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosLogistica.esEntidadDeEntrega(#id)"
            + " or @permisosLogistica.esChoferDeLaEntrega(#id)")
    public EntregaResponse marcarNoRecibida(@PathVariable String id, @RequestBody EntregaNoRecibidaRequest request) {
        return entregaService.marcarComoNoRecibida(id, request.motivo());
    }

    @PostMapping("/{id}/volver-a-deposito")
    public EntregaResponse volverADeposito(@PathVariable String id) {
        return entregaService.devolverADeposito(id);
    }

    @PostMapping("/{id}/reprogramar")
    public EntregaResponse reprogramar(@PathVariable String id) {
        return entregaService.reprogramar(id);
    }

    @PostMapping("/{id}/fotos")
    @PreAuthorize("hasAnyRole('ADMIN','SERVICIO') or @permisosLogistica.esEntidadDeEntrega(#id)")
    public EntregaResponse agregarFoto(@PathVariable String id, @RequestBody FotoEntregaRequest request) {
        return entregaService.agregarFoto(id, request.url());
    }
}
