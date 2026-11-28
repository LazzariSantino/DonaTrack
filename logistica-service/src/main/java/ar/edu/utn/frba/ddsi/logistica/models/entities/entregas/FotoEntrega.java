package ar.edu.utn.frba.ddsi.logistica.models.entities.entregas;

import dev.morphia.annotations.Embedded;
import lombok.Getter;

import java.time.LocalDateTime;

@Embedded
@Getter
public class FotoEntrega {
    private final String url;
    private final LocalDateTime fechaSubida;

    protected FotoEntrega() {
        this.url = null;
        this.fechaSubida = null;
    }

    public FotoEntrega(String url, LocalDateTime fechaSubida) {
        this.url = url;
        this.fechaSubida = fechaSubida;
    }
}
