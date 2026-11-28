package ar.edu.utn.frba.ddsi.incentivos.events;

import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.DonacionRecibidaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.CargaDonacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class DonacionesListener {
    private static final Logger log = LoggerFactory.getLogger(DonacionesListener.class);

    private final IncentivosService incentivosService;

    public DonacionesListener(IncentivosService incentivosService) {
        this.incentivosService = incentivosService;
    }

    public void onCargaRegistrada(CargaDonacionRegistradaEvent event) {
        if (event == null || event.donanteId() == null) {
            log.warn("CargaDonacionRegistrada recibida sin donanteId, se descarta.");
            return;
        }

        incentivosService.procesarNuevaDonacion(event);
        log.info("Carga registrada en incentivos. cargaId={} donanteId={}", event.cargaId(), event.donanteId());
    }

    public void onDonacionRecibida(DonacionRecibidaEvent event) {
        if (event == null || event.donanteId() == null) {
            log.warn("DonacionRecibida recibida sin donanteId, se descarta.");
            return;
        }

        incentivosService.procesarDonacionRecibida(event);
        log.info("Recepción registrada en incentivos. donanteId={} entidadId={}",
                event.donanteId(), event.entidadBeneficiariaId());
    }
}
