package ar.edu.utn.frba.ddsi.incentivos.events;

import ar.edu.utn.frba.ddsi.incentivos.dto.donante.DonanteDadoDeBajaEvent;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

// Cierra la ficha de un donante que donaciones-service dio de baja, por ejemplo un registro
// que se deshizo porque no se pudo crear la cuenta.
@Component
public class DonanteDadoDeBajaListener {
    private static final Logger log = LoggerFactory.getLogger(DonanteDadoDeBajaListener.class);

    private final IncentivosService incentivosService;

    public DonanteDadoDeBajaListener(IncentivosService incentivosService) {
        this.incentivosService = incentivosService;
    }

    public void onDonanteDadoDeBaja(DonanteDadoDeBajaEvent event) {
        if (event == null || event.idDonante() == null) {
            log.warn("DonanteDadoDeBaja recibido sin idDonante, se descarta.");
            return;
        }
        incentivosService.darDeBajaDonante(event.idDonante());
    }
}
