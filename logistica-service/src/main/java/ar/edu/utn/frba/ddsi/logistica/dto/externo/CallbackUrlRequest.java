package ar.edu.utn.frba.ddsi.logistica.dto.externo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// El cuerpo de PATCH /groups/me y lo que responde el proveedor: la URL a la que va a
// mandar el webhook.
@JsonIgnoreProperties(ignoreUnknown = true)
public record CallbackUrlRequest(String callbackUrl) {
}
