package ar.edu.utn.frba.ddsi.incentivos.events;

import ar.edu.utn.frba.ddsi.incentivos.dto.donante.DonanteRegistradoEvent;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

// Adelanta el alta de la ficha, no la reemplaza: si el mensaje no llega, la
// sincronización periódica la crea igual.
@Component
public class DonanteRegistradoListener {
    private static final Logger log = LoggerFactory.getLogger(DonanteRegistradoListener.class);

    private final IncentivosService incentivosService;

    public DonanteRegistradoListener(IncentivosService incentivosService) {
        this.incentivosService = incentivosService;
    }

    public void onDonanteRegistrado(DonanteRegistradoEvent event) {
        if (event == null || event.idDonante() == null) {
            log.warn("DonanteRegistrado recibido sin idDonante, se descarta.");
            return;
        }

        incentivosService.registrarDonante(event.idDonante(), event.nombre());
        log.info("Ficha abierta por evento de alta. donanteId={}", event.idDonante());
    }
}
