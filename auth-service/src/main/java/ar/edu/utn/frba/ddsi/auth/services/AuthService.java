package ar.edu.utn.frba.ddsi.auth.services;

import ar.edu.utn.frba.ddsi.auth.dto.auth.CambioPerfilRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.IngresoConGoogleRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.IngresoConGoogleResponse;
import ar.edu.utn.frba.ddsi.auth.dto.auth.LoginRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.LogoutRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.RefreshRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.TokenResponse;

public interface AuthService {
    TokenResponse login(LoginRequest request);

    IngresoConGoogleResponse loginConGoogle(IngresoConGoogleRequest request);

    TokenResponse refresh(RefreshRequest request);

    TokenResponse cambiarPerfil(CambioPerfilRequest request);

    void logout(LogoutRequest request);
}
