package ar.edu.utn.frba.ddsi.front.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

// Cuántas fotos y de qué tamaño se aceptan. Las mismas reglas valen en el navegador (la
// zona de fotos las recibe como data-*) y en el servidor (FotosService), que es el que
// manda: lo del navegador sólo evita viajes inútiles.
// Por bien se acepta una sola foto porque donaciones-service guarda una por bien.
@ConfigurationProperties(prefix = "donatrack.fotos")
public record ReglasDeFotos(@DefaultValue("5MB") DataSize tamanioMaximo,
                            @DefaultValue("5") int maximoPorEntrega,
                            @DefaultValue("1") int maximoPorBien) {

    public long megas() {
        return tamanioMaximo.toMegabytes();
    }
}
