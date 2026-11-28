package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

// EMAIL, SMS o WHATSAPP, y el correo o el número.
public record MedioDeContactoCreateRequest(String tipo, String valor) {
}
