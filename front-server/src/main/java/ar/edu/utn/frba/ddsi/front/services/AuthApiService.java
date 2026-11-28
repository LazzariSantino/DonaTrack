package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.IngresoConGoogleResponse;
import ar.edu.utn.frba.ddsi.front.dto.LoginRequest;
import ar.edu.utn.frba.ddsi.front.dto.TokenResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;

@Service
public class AuthApiService {
    private final WebClient webClient;
    private final String baseUrl;

    public AuthApiService(@Value("${gateway.url}") String baseUrl, WebClient.Builder webClientBuilder) {
        this.baseUrl = baseUrl;
        this.webClient = webClientBuilder.build();
    }

    public TokenResponse login(String nombreDeUsuario, String contrasenia) {
        return webClient.post()
                .uri(baseUrl + "/auth-service/auth/login")
                .bodyValue(new LoginRequest(nombreDeUsuario, contrasenia))
                .retrieve()
                .bodyToMono(TokenResponse.class)
                .block(Duration.ofSeconds(10));
    }

    public IngresoConGoogleResponse loginConGoogle(String idToken) {
        return webClient.post()
                .uri(baseUrl + "/auth-service/auth/login/google")
                .bodyValue(new IngresoConGoogleRequest(idToken))
                .retrieve()
                .bodyToMono(IngresoConGoogleResponse.class)
                .block(Duration.ofSeconds(10));
    }

    private record IngresoConGoogleRequest(String idToken) {
    }

    public TokenResponse refresh(String refreshToken, String rolActivo) {
        return webClient.post()
                .uri(baseUrl + "/auth-service/auth/refresh")
                .bodyValue(new RefreshRequest(refreshToken, rolActivo))
                .retrieve()
                .bodyToMono(TokenResponse.class)
                .block(Duration.ofSeconds(10));
    }

    public TokenResponse cambiarPerfil(String refreshToken, String rol) {
        return webClient.post()
                .uri(baseUrl + "/auth-service/auth/perfil")
                .bodyValue(new CambioPerfilRequest(refreshToken, rol))
                .retrieve()
                .bodyToMono(TokenResponse.class)
                .block(Duration.ofSeconds(10));
    }

    // Revoca en auth-service el refresh token de la sesión que se cierra.
    public void logout(String refreshToken) {
        webClient.post()
                .uri(baseUrl + "/auth-service/auth/logout")
                .bodyValue(new LogoutRequest(refreshToken))
                .retrieve()
                .toBodilessEntity()
                .block(Duration.ofSeconds(5));
    }

    private record LogoutRequest(String refreshToken) {
    }

    private record RefreshRequest(String refreshToken, String rol) {
    }

    private record CambioPerfilRequest(String refreshToken, String rol) {
    }
}
