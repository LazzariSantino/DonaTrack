package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.exceptions.RecursoNoEncontradoException;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Qué hace administración con una entrega que no se pudo hacer. La entrega vive en logística y las
 * donaciones en donaciones: si el front le cambiara el estado a la donación por su cuenta, la entrega
 * quedaría NO_RECIBIDA para siempre. Por eso, cuando la donación tiene una entrega sin recibir, la
 * decisión se toma sobre la entrega; logística le avisa a donaciones y las donaciones cambian solas.
 */
@Service
public class RevisionDeEntregasFallidas {

    private final LogisticaApiService logisticaApi;
    private final DonacionesApiService donacionesApi;

    public RevisionDeEntregasFallidas(LogisticaApiService logisticaApi, DonacionesApiService donacionesApi) {
        this.logisticaApi = logisticaApi;
        this.donacionesApi = donacionesApi;
    }

    /**
     * Devuelve la donación al depósito. Una entrega lleva todas las donaciones de una entidad: al
     * devolverla vuelven juntas, así que las entregas que ya se devolvieron en esta tanda se saltean.
     */
    public void volverADeposito(Long donacionId, String observaciones, Set<String> entregasYaDevueltas) {
        EntregaResponse entrega = this.entregaSinRecibirDe(donacionId);
        if (entrega == null) {
            donacionesApi.volverADeposito(donacionId, observaciones);
        } else if (entregasYaDevueltas.add(entrega.id())) {
            logisticaApi.devolverADeposito(entrega.id());
        }
    }

    private EntregaResponse entregaSinRecibirDe(Long donacionId) {
        try {
            EntregaResponse entrega = logisticaApi.entregaDeLaDonacion(donacionId);
            return entrega != null && entrega.noFueRecibida() ? entrega : null;
        } catch (RecursoNoEncontradoException e) {
            // Una donación que nunca salió en una entrega (por ejemplo, la marcó a mano el admin).
            return null;
        }
    }
}
