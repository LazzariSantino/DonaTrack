package ar.edu.utn.frba.ddsi.auth.controllers;

import ar.edu.utn.frba.ddsi.auth.dto.auth.CambioPerfilRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.IngresoConGoogleRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.IngresoConGoogleResponse;
import ar.edu.utn.frba.ddsi.auth.dto.auth.LoginRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.LogoutRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.RefreshRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.TokenDeServicioRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.TokenDeServicioResponse;
import ar.edu.utn.frba.ddsi.auth.dto.auth.TokenResponse;
import ar.edu.utn.frba.ddsi.auth.security.CredencialesDeServicios;
import ar.edu.utn.frba.ddsi.auth.security.JwtUtil;
import ar.edu.utn.frba.ddsi.auth.services.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth-service/auth")
public class AuthController {

    private final AuthService service;
    private final CredencialesDeServicios credenciales;
    private final JwtUtil jwtUtil;

    public AuthController(AuthService service, CredencialesDeServicios credenciales, JwtUtil jwtUtil) {
        this.service = service;
        this.credenciales = credenciales;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/token-de-servicio")
    public TokenDeServicioResponse tokenDeServicio(@RequestBody TokenDeServicioRequest request) {
        credenciales.verificar(request.servicio(), request.secreto());
        return new TokenDeServicioResponse(jwtUtil.generarTokenDeServicio(request.servicio()),
                jwtUtil.segundosDeUnTokenDeServicio());
    }

    @PostMapping("/login")
    public TokenResponse login(@RequestBody LoginRequest request) {
        return service.login(request);
    }

    @PostMapping("/login/google")
    public IngresoConGoogleResponse loginConGoogle(@RequestBody IngresoConGoogleRequest request) {
        return service.loginConGoogle(request);
    }

    // Devuelve un access token nuevo y también un refresh token nuevo: el anterior deja de servir.
    @PostMapping("/refresh")
    public TokenResponse refresh(@RequestBody RefreshRequest request) {
        return service.refresh(request);
    }

    // Cambia el perfil activo sin volver a pedir credenciales
    @PostMapping("/perfil")
    public TokenResponse cambiarPerfil(@RequestBody CambioPerfilRequest request) {
        return service.cambiarPerfil(request);
    }

    // Cierra la sesión en el servidor: el refresh token (y los que salieron de él) dejan de servir.
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestBody(required = false) LogoutRequest request) {
        service.logout(request);
    }
}
