package ar.edu.utn.frba.ddsi.logistica.repositories.morphia;

import ar.edu.utn.frba.ddsi.common.mensajeria.FuenteDeMensajesSalientes;
import ar.edu.utn.frba.ddsi.common.mensajeria.MensajeDeEvento;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria.ConMensajesPendientes;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mensajeria.MensajePendiente;
import ar.edu.utn.frba.ddsi.logistica.models.entities.traslado.Ruta;
import dev.morphia.Datastore;
import dev.morphia.UpdateOptions;
import dev.morphia.query.filters.Filters;
import dev.morphia.query.updates.UpdateOperators;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Repository
public class MensajesPendientesDeLogistica implements FuenteDeMensajesSalientes {

    private static final String CAMPO = "mensajesPendientes";
    private static final List<Class<? extends ConMensajesPendientes>> DOCUMENTOS = List.of(Entrega.class, Ruta.class);

    private final Datastore datastore;

    public MensajesPendientesDeLogistica(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public List<MensajeDeEvento> pendientes(int maximo) {
        return DOCUMENTOS.stream()
                .flatMap(this::pendientesDe)
                .sorted(Comparator.comparing(MensajePendiente::getCreado))
                .limit(maximo)
                .map(MensajePendiente::comoMensajeDeEvento)
                .toList();
    }

    public long cantidadPendiente() {
        return DOCUMENTOS.stream().flatMap(this::pendientesDe).count();
    }

    @Override
    public void marcarPublicados(List<MensajeDeEvento> mensajes) {
        if (mensajes.isEmpty()) {
            return;
        }
        List<String> ids = mensajes.stream().map(MensajeDeEvento::id).toList();
        for (Class<? extends ConMensajesPendientes> documento : DOCUMENTOS) {
            datastore.find(documento)
                    .filter(Filters.in(CAMPO + ".idMensaje", ids))
                    .update(new UpdateOptions().multi(true), UpdateOperators.pull(CAMPO, Filters.in("idMensaje", ids)));
        }
    }

    @Override
    public void registrarFallo(MensajeDeEvento mensaje, String error) {
    }

    private Stream<MensajePendiente> pendientesDe(Class<? extends ConMensajesPendientes> documento) {
        return datastore.find(documento)
                .filter(Filters.exists(CAMPO + ".0"))
                .stream()
                .flatMap(conPendientes -> conPendientes.getMensajesPendientes().stream());
    }
}
