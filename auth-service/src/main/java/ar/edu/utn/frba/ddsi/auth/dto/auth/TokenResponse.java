package ar.edu.utn.frba.ddsi.auth.dto.auth;

import java.util.List;

// Además de los tokens viaja el perfil con el que se entró
public record TokenResponse(
        String accessToken,
        String refreshToken,
        String rolActivo,
        Long personaIdActiva,
        List<PerfilResponse> perfiles
) {
}
