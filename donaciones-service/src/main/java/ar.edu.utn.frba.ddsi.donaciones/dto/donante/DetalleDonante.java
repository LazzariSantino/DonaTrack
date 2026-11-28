package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = DetallePersonaHumana.class, name = "humana"),
        @JsonSubTypes.Type(value = DetallePersonaJuridica.class, name = "juridica")
})
public interface DetalleDonante {
}
