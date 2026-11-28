package ar.edu.utn.frba.ddsi.donaciones.events;

import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ImportacionListener {

    private final DonanteService donanteService;

    public ImportacionListener(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    @RabbitListener(queues = "${donatrack.donaciones.queues.importacion-pedida}")
    public void onImportacionPedida(ImportacionPedidaEvent event) {
        donanteService.procesarImportacion(event.idImportacion(), event.contenido());
    }
}
