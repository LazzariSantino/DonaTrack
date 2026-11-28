package ar.edu.utn.frba.ddsi.auth.dto.auth;

public record TokenDeServicioResponse(String accessToken, long expiraEnSegundos) {
}
