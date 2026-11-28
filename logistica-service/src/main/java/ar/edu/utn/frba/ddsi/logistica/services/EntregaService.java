package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;

import java.util.List;

public interface EntregaService {

    List<EntregaResponse> getAll();

    List<EntregaResponse> getAll(String estado);

    EntregaResponse findById(String id);

    EntregaResponse findByDonacionId(Long donacionId);

    List<EntregaResponse> findByEntidadBeneficiariaId(Long entidadBeneficiariaId);

    EntregaResponse findByTokenDeSeguimiento(String token);

    EntregaResponse confirmarRecepcion(String id, List<String> urlsDeFotos);

    EntregaResponse marcarComoNoRecibida(String id, String motivo);

    EntregaResponse devolverADeposito(String id);

    EntregaResponse reprogramar(String id);

    EntregaResponse agregarFoto(String id, String url);
}
