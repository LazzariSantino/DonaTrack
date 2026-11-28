package ar.edu.utn.frba.ddsi.auth.services.impl;

import ar.edu.utn.frba.ddsi.auth.dto.usuario.DisponibilidadResponse;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.SumaDePerfilRequest;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.UsuarioCreateRequest;
import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.auth.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.auth.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.auth.mappers.UsuarioMapper;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Perfil;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Rol;
import ar.edu.utn.frba.ddsi.auth.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.auth.dto.usuario.VinculoConGoogleResponse;
import ar.edu.utn.frba.ddsi.auth.exceptions.CredencialesInvalidasException;
import ar.edu.utn.frba.ddsi.auth.exceptions.NoAutenticadoException;
import ar.edu.utn.frba.ddsi.auth.repositories.UsuarioRepository;
import ar.edu.utn.frba.ddsi.auth.security.IdentidadDeGoogle;
import ar.edu.utn.frba.ddsi.auth.security.IdentidadesDeGoogle;
import ar.edu.utn.frba.ddsi.auth.services.UsuarioService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private static final int LARGO_MINIMO_CONTRASENIA = 8;
    // BCrypt solo usa los primeros 72 bytes, y el encoder rechaza las contraseñas más largas.
    private static final int BYTES_MAXIMOS_CONTRASENIA = 72;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioMapper mapper;
    private final IdentidadesDeGoogle google;

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository,
                              PasswordEncoder passwordEncoder,
                              UsuarioMapper mapper,
                              IdentidadesDeGoogle google) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
        this.google = google;
    }

    @Override
    @Transactional
    public UsuarioResponse registrar(UsuarioCreateRequest request) {
        if (request == null) {
            throw new BusinessException("Faltan los datos del usuario");
        }

        Rol rol = Rol.desde(request.rol());
        if (!rol.admiteRegistroPublico()) {
            throw new BusinessException("El registro es solo para donantes y entidades beneficiarias");
        }
        IdentidadDeGoogle identidad = request.idTokenDeGoogle() == null || request.idTokenDeGoogle().isBlank()
                ? null : this.identidadLibre(request.idTokenDeGoogle());
        return this.crear(request, rol, identidad);
    }

    @Override
    @Transactional(readOnly = true)
    public VinculoConGoogleResponse vinculoConGoogle(String nombreDeUsuario) {
        return this.vinculoDe(this.usuario(nombreDeUsuario));
    }

    @Override
    @Transactional
    public VinculoConGoogleResponse vincularGoogle(String nombreDeUsuario, String idToken) {
        Usuario usuario = this.usuario(nombreDeUsuario);
        IdentidadDeGoogle identidad = this.verificarGoogle(idToken);
        usuarioRepository.findByGoogleId(identidad.id())
                .filter(otro -> !otro.getNombreDeUsuario().equals(usuario.getNombreDeUsuario()))
                .ifPresent(otro -> {
                    throw new ConflictException("Esa cuenta de Google ya está vinculada a otra cuenta de DonaTrack");
                });
        usuario.vincularGoogle(identidad.id(), identidad.correo());
        return this.vinculoDe(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public void desvincularGoogle(String nombreDeUsuario) {
        Usuario usuario = this.usuario(nombreDeUsuario);
        usuario.desvincularGoogle();
        usuarioRepository.save(usuario);
    }

    private IdentidadDeGoogle verificarGoogle(String idToken) {
        try {
            return google.verificar(idToken);
        } catch (CredencialesInvalidasException e) {
            throw new BusinessException(e.getMessage() + ". Volvé a entrar con Google e intentá de nuevo.");
        }
    }

    private IdentidadDeGoogle identidadLibre(String idToken) {
        IdentidadDeGoogle identidad = this.verificarGoogle(idToken);
        if (usuarioRepository.findByGoogleId(identidad.id()).isPresent()) {
            throw new ConflictException("Esa cuenta de Google ya está vinculada a otra cuenta de DonaTrack");
        }
        return identidad;
    }

    private Usuario usuario(String nombreDeUsuario) {
        return usuarioRepository.findByNombreDeUsuario(Usuario.normalizarNombreDeUsuario(nombreDeUsuario))
                .orElseThrow(() -> new NoAutenticadoException("La cuenta de la sesión ya no existe"));
    }

    private VinculoConGoogleResponse vinculoDe(Usuario usuario) {
        return new VinculoConGoogleResponse(usuario.tieneGoogleVinculado(), usuario.getCorreoDeGoogle());
    }

    @Override
    @Transactional
    public UsuarioResponse darDeAltaDesdeAdministracion(UsuarioCreateRequest request) {
        if (request == null) {
            throw new BusinessException("Faltan los datos del usuario");
        }
        Rol rol = Rol.desde(request.rol());
        if (!rol.representaAUnaPersona() || request.personaId() == null) {
            throw new BusinessException("El usuario tiene que representar a una persona dada de alta");
        }
        return this.crear(request, rol, null);
    }

    @Override
    @Transactional(readOnly = true)
    public DisponibilidadResponse disponibilidad(String nombreDeUsuario, String email) {
        String nombre = Usuario.normalizarNombreDeUsuario(nombreDeUsuario);
        String correo = Usuario.normalizarEmail(email);
        return new DisponibilidadResponse(
                nombre == null || !usuarioRepository.existsByNombreDeUsuario(nombre),
                correo == null || !usuarioRepository.existsByEmail(correo));
    }

    @Override
    @Transactional
    public UsuarioResponse sumarPerfil(SumaDePerfilRequest request) {
        if (request == null || request.personaId() == null) {
            throw new BusinessException("Faltan los datos del perfil");
        }
        Rol rol = Rol.desde(request.rol());
        if (!rol.admiteRegistroPublico()) {
            throw new BusinessException("Desde la cuenta solo se suman perfiles de donante o de entidad beneficiaria");
        }
        Usuario usuario = usuarioRepository.findByNombreDeUsuario(Usuario.normalizarNombreDeUsuario(request.nombreDeUsuario()))
                .orElseThrow(() -> new BusinessException("No existe la cuenta " + request.nombreDeUsuario()));
        if (request.email() != null && !usuario.getEmail().equals(Usuario.normalizarEmail(request.email()))) {
            throw new BusinessException("Esa cuenta no es la del correo de la invitación");
        }
        if (usuario.esCuentaInterna()) {
            throw new BusinessException("Las cuentas de administración y de chofer no suman otros perfiles");
        }
        if (usuario.tienePerfilDe(rol)) {
            throw new ConflictException("Tu cuenta ya tiene un perfil de " + rol.name().toLowerCase());
        }
        this.verificarQueLaPersonaNoTengaCuenta(rol, request.personaId());
        usuario.agregarPerfil(new Perfil(rol, request.personaId()));
        return mapper.toResponse(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public void quitarPerfilAdministrado(String rol, Long personaId) {
        Rol elRol = Enums.valorDe(Rol.class, rol, "rol");
        if (elRol.admiteRegistroPublico()) {
            throw new BusinessException("Los perfiles de donante y de entidad los maneja cada persona desde su cuenta");
        }
        usuarioRepository.findByPerfil(elRol, personaId).ifPresent(usuario -> {
            usuario.quitarPerfil(elRol, personaId);
            if (usuario.getPerfiles().isEmpty()) {
                usuarioRepository.delete(usuario);
            } else {
                usuarioRepository.save(usuario);
            }
        });
    }

    private UsuarioResponse crear(UsuarioCreateRequest request, Rol rol, IdentidadDeGoogle google) {
        validarContrasenia(request.contrasenia());

        String nombreDeUsuario = Usuario.normalizarNombreDeUsuario(request.nombreDeUsuario());
        if (nombreDeUsuario != null && usuarioRepository.existsByNombreDeUsuario(nombreDeUsuario)) {
            throw new ConflictException("El nombre de usuario " + nombreDeUsuario + " ya está en uso");
        }

        String email = Usuario.normalizarEmail(request.email());
        if (email != null && usuarioRepository.existsByEmail(email)) {
            throw new ConflictException("Ya existe un usuario con el email " + email);
        }

        this.verificarQueLaPersonaNoTengaCuenta(rol, request.personaId());

        Usuario usuario = new Usuario(
                request.nombreDeUsuario(),
                request.email(),
                passwordEncoder.encode(request.contrasenia()));
        usuario.agregarPerfil(new Perfil(rol, request.personaId()));
        if (google != null) {
            usuario.vincularGoogle(google.id(), google.correo());
        }

        return mapper.toResponse(usuarioRepository.save(usuario));
    }

    // Una persona de donaciones-service (o un chofer) se representa desde una sola cuenta.
    private void verificarQueLaPersonaNoTengaCuenta(Rol rol, Long personaId) {
        if (personaId != null && usuarioRepository.findByPerfil(rol, personaId).isPresent()) {
            throw new ConflictException("Esa persona ya está asociada a otra cuenta");
        }
    }

    private void validarContrasenia(String contrasenia) {
        if (contrasenia == null || contrasenia.length() < LARGO_MINIMO_CONTRASENIA) {
            throw new BusinessException("La contraseña debe tener al menos " + LARGO_MINIMO_CONTRASENIA + " caracteres");
        }
        if (contrasenia.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS_CONTRASENIA) {
            throw new BusinessException("La contraseña es demasiado larga");
        }
    }
}
