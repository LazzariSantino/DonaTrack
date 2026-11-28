package ar.edu.utn.frba.ddsi.front.dto;

import java.util.List;

public record TokenResponse(
        String accessToken,
        String refreshToken,
        String rolActivo,
        Long personaIdActiva,
        List<PerfilResponse> perfiles
) {
}
