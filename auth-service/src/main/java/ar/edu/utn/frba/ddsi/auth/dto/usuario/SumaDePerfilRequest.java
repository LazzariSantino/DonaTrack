package ar.edu.utn.frba.ddsi.auth.dto.usuario;

// Un perfil nuevo para una cuenta que ya existe: quien ya es donante y registra su entidad, o al revés.
public record SumaDePerfilRequest(String nombreDeUsuario, String rol, Long personaId, String email) {
}
