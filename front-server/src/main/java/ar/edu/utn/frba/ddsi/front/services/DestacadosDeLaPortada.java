package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.portada.DestacadoResponse;
import ar.edu.utn.frba.ddsi.front.views.TarjetaDeDonacion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DestacadosDeLaPortada {

    private static final Duration VIGENCIA = Duration.ofMinutes(5);

    private final DonacionesApiService donacionesApi;
    private final Clock reloj;
    private volatile List<DestacadoResponse> ultimos;
    private volatile Instant pedidosEl;

    @Autowired
    public DestacadosDeLaPortada(DonacionesApiService donacionesApi) {
        this(donacionesApi, Clock.systemDefaultZone());
    }

    DestacadosDeLaPortada(DonacionesApiService donacionesApi, Clock reloj) {
        this.donacionesApi = donacionesApi;
        this.reloj = reloj;
    }

    public List<TarjetaDeDonacion> tarjetas() {
        return TarjetaDeDonacion.paraLaPortada(this.destacados());
    }

    public Map<Long, String> fotosPorDonacion() {
        return this.destacados().stream()
                .collect(Collectors.toMap(DestacadoResponse::donacionId, DestacadoResponse::foto, (una, otra) -> una));
    }

    public void olvidar() {
        this.pedidosEl = null;
    }

    private List<DestacadoResponse> destacados() {
        Instant ahora = reloj.instant();
        if (ultimos != null && pedidosEl != null && pedidosEl.plus(VIGENCIA).isAfter(ahora)) {
            return ultimos;
        }
        try {
            ultimos = donacionesApi.destacadosPublicos();
            pedidosEl = ahora;
        } catch (RuntimeException e) {
            return ultimos == null ? List.of() : ultimos;
        }
        return ultimos;
    }
}
