package ar.edu.utn.frba.ddsi.auth.services.impl;

import ar.edu.utn.frba.ddsi.auth.dto.auth.CambioPerfilRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.IngresoConGoogleRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.IngresoConGoogleResponse;
import ar.edu.utn.frba.ddsi.auth.dto.auth.LogoutRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.PerfilResponse;
import ar.edu.utn.frba.ddsi.auth.dto.auth.LoginRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.RefreshRequest;
import ar.edu.utn.frba.ddsi.auth.dto.auth.TokenResponse;
import ar.edu.utn.frba.ddsi.auth.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.auth.exceptions.CredencialesInvalidasException;
import ar.edu.utn.frba.ddsi.auth.exceptions.CuentaDeGoogleSinVincularException;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Perfil;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Rol;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.auth.repositories.UsuarioRepository;
import ar.edu.utn.frba.ddsi.auth.security.IdentidadDeGoogle;
import ar.edu.utn.frba.ddsi.auth.security.IdentidadesDeGoogle;
import ar.edu.utn.frba.ddsi.auth.security.JwtUtil;
import ar.edu.utn.frba.ddsi.auth.security.SesionesDeRefresco;
import ar.edu.utn.frba.ddsi.auth.services.AuthService;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class AuthServiceImpl implements AuthService {

    // Mismo mensaje si el usuario no existe o si la contraseña no coincide: así no se
    // puede averiguar qué nombres de usuario existen.
    private static final String CREDENCIALES_INVALIDAS = "Nombre de usuario o contraseña incorrectos";
    private static final String REFRESH_INVALIDO = "El refresh token es inválido o está vencido";

    private static final String HASH_DE_DESCARTE = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final SesionesDeRefresco sesiones;
    private final MeterRegistry metricas;
    private final IdentidadesDeGoogle google;

    public AuthServiceImpl(UsuarioRepository usuarioRepository,
                           PasswordEncoder passwordEncoder,
                           JwtUtil jwtUtil,
                           SesionesDeRefresco sesiones,
                           MeterRegistry metricas,
                           IdentidadesDeGoogle google) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.sesiones = sesiones;
        this.metricas = metricas;
        this.google = google;
    }

    // Un pico de ingresos rechazados es la señal de un ataque de fuerza bruta.
    private void contarIngreso(String resultado) {
        metricas.counter("donatrack.auth.ingresos", "resultado", resultado).increment();
    }

    @Override
    @Transactional
    public TokenResponse login(LoginRequest request) {
        if (request == null || esVacio(request.nombreDeUsuario()) || esVacio(request.contrasenia())) {
            throw new BusinessException("El nombre de usuario y la contraseña son obligatorios");
        }

        Usuario usuario = usuarioRepository.findByNombreDeUsuario(Usuario.normalizarNombreDeUsuario(request.nombreDeUsuario()))
                .orElse(null);


        boolean valida = passwordEncoder.matches(request.contrasenia(),
                usuario != null ? usuario.getContraseniaHash() : HASH_DE_DESCARTE);
        if (usuario == null || !valida) {
            this.contarIngreso("rechazado");
            throw new CredencialesInvalidasException(CREDENCIALES_INVALIDAS);
        }

        this.contarIngreso("exitoso");
        return this.tokensPara(usuario, usuario.perfilPredeterminado(), sesiones.abrir(usuario.getNombreDeUsuario()));
    }

    @Override
    @Transactional
    public IngresoConGoogleResponse loginConGoogle(IngresoConGoogleRequest request) {
        IdentidadDeGoogle identidad = google.verificar(request == null ? null : request.idToken());
        Usuario usuario = usuarioRepository.findByGoogleId(identidad.id()).orElse(null);
        if (usuario == null) {
            this.contarIngreso("rechazado");
            throw new CuentaDeGoogleSinVincularException("La cuenta de Google " + identidad.correo()
                    + " no está vinculada a ninguna cuenta de DonaTrack");
        }
        this.contarIngreso("exitoso");
        return new IngresoConGoogleResponse(usuario.getNombreDeUsuario(),
                this.tokensPara(usuario, usuario.perfilPredeterminado(), sesiones.abrir(usuario.getNombreDeUsuario())));
    }

    // Si el refresh token ya se había usado, la revocación de su familia tiene que quedar
    // guardada aunque se responda 401: por eso no se deshace ante CredencialesInvalidasException.
    @Override
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public TokenResponse refresh(RefreshRequest request) {
        if (request == null || esVacio(request.refreshToken())) {
            throw new BusinessException("El refresh token es obligatorio");
        }

        SesionesDeRefresco.Rotacion rotacion = sesiones.rotar(request.refreshToken());
        Usuario usuario = this.usuarioDe(rotacion);

        // El front indica con qué perfil seguir; si no lo manda, se usa el predeterminado.
        Perfil perfil = Optional.ofNullable(request.rol())
                .filter(rol -> !rol.isBlank())
                .flatMap(rol -> usuario.buscarPerfil(Rol.desde(rol)))
                .orElseGet(usuario::perfilPredeterminado);

        return this.tokensPara(usuario, perfil, rotacion.token());
    }

    // Si el usuario no tiene el perfil pedido, la rotación se deshace y el refresh token
    // anterior sigue valiendo.
    @Override
    @Transactional(noRollbackFor = CredencialesInvalidasException.class)
    public TokenResponse cambiarPerfil(CambioPerfilRequest request) {
        if (request == null || esVacio(request.refreshToken()) || esVacio(request.rol())) {
            throw new BusinessException("El refresh token y el rol son obligatorios");
        }

        SesionesDeRefresco.Rotacion rotacion = sesiones.rotar(request.refreshToken());
        Usuario usuario = this.usuarioDe(rotacion);

        Rol pedido = Rol.desde(request.rol());
        Perfil perfil = usuario.buscarPerfil(pedido)
                .orElseThrow(() -> new BusinessException(
                        "El usuario no tiene un perfil de " + pedido));

        return this.tokensPara(usuario, perfil, rotacion.token());
    }

    @Override
    @Transactional
    public void logout(LogoutRequest request) {
        sesiones.cerrar(request == null ? null : request.refreshToken());
    }

    private Usuario usuarioDe(SesionesDeRefresco.Rotacion rotacion) {
        return usuarioRepository.findByNombreDeUsuario(rotacion.nombreDeUsuario())
                .orElseThrow(() -> new CredencialesInvalidasException(REFRESH_INVALIDO));
    }

    private TokenResponse tokensPara(Usuario usuario, Perfil activo, String refreshToken) {
        List<PerfilResponse> perfiles = usuario.getPerfiles().stream()
                .map(perfil -> new PerfilResponse(perfil.getRol().name(), perfil.getPersonaId()))
                .toList();

        return new TokenResponse(
                jwtUtil.generarAccessToken(usuario, activo),
                refreshToken,
                activo.getRol().name(),
                activo.getPersonaId(),
                perfiles);
    }

    private boolean esVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
