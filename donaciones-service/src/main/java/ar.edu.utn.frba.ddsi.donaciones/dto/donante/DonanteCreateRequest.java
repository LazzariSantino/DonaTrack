package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import java.util.List;

// medioDeContacto es el correo obligatorio. otrosMedios son el teléfono y el WhatsApp
// opcionales, y medioPredeterminado el tipo (EMAIL, SMS o WHATSAPP) por el que la persona
// quiere recibir los avisos; si no viene, queda el correo.
public record DonanteCreateRequest(
        String medioDeContacto,
        DetalleDonante detalle,
        List<MedioDeContactoCreateRequest> otrosMedios,
        String medioPredeterminado) {
}
