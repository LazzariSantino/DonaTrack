package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

// El mapa público necesita todas las donaciones entregadas y sus entidades. Se piden una vez
// cada pocos minutos y no en cada visita: son cientos de donaciones en varias páginas de la API.
@Service
public class EntregasDelMapa {

    private static final Duration VIGENCIA = Duration.ofMinutes(2);

    public record Datos(List<DonacionResponse> entregadas, List<EntidadResponse> entidades) {
        static final Datos VACIOS = new Datos(List.of(), List.of());
    }

    private final DonacionesApiService donacionesApi;
    private final Clock reloj;
    private volatile Datos ultimos;
    private volatile Instant pedidosEl;

    @Autowired
    public EntregasDelMapa(DonacionesApiService donacionesApi) {
        this(donacionesApi, Clock.systemDefaultZone());
    }

    EntregasDelMapa(DonacionesApiService donacionesApi, Clock reloj) {
        this.donacionesApi = donacionesApi;
        this.reloj = reloj;
    }

    public Datos datos() {
        Instant ahora = reloj.instant();
        Datos vigentes = ultimos;
        if (vigentes != null && pedidosEl != null && pedidosEl.plus(VIGENCIA).isAfter(ahora)) {
            return vigentes;
        }
        try {
            List<DonacionResponse> entregadas = DonacionesApiService.todasLasPaginas(
                    ConsultaDeDonaciones.todas().enEstado("ENTREGADA").asignadas(true),
                    donacionesApi::donacionesPublicas);
            List<EntidadResponse> entidades = entregadas.isEmpty() ? List.of()
                    : donacionesApi.entidadesPorId(entregadas.stream().map(DonacionResponse::entidadBeneficiariaId).toList())
                    .values().stream()
                    .sorted(Comparator.comparing(EntidadResponse::razonSocial, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            ultimos = new Datos(entregadas, entidades);
            pedidosEl = ahora;
            return ultimos;
        } catch (RuntimeException e) {
            return vigentes == null ? Datos.VACIOS : vigentes;
        }
    }
}
