package ar.edu.utn.frba.ddsi.auth.models.entities.usuario;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Entity
@Table(name = "usuario")
@Getter
public class Usuario extends Persistente {
    private static final Pattern FORMATO_NOMBRE_DE_USUARIO = Pattern.compile("^[a-z0-9._-]{3,30}$");
    private static final Pattern FORMATO_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    // Con esto se inicia sesión, y es el nombre que se muestra en público junto a la categoría del donante.
    @Column(name = "nombreDeUsuario", length = 30, nullable = false, unique = true)
    private String nombreDeUsuario;

    // Dato de contacto: a esta casilla se mandan las credenciales.
    @Column(name = "email", length = 255, nullable = false, unique = true)
    private String email;

    // Hash BCrypt, que siempre mide 60 caracteres. La contraseña en texto plano no se guarda.
    @Column(name = "contraseniaHash", length = 60, nullable = false)
    private String contraseniaHash;

    @Column(name = "googleId", length = 255, unique = true)
    private String googleId;

    @Column(name = "correoDeGoogle", length = 255)
    private String correoDeGoogle;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "usuario_id", nullable = false)
    private List<Perfil> perfiles = new ArrayList<>();

    protected Usuario() {
    }

    public Usuario(String nombreDeUsuario, String email, String contraseniaHash) {
        this.nombreDeUsuario = normalizarNombreDeUsuario(nombreDeUsuario);
        if (this.nombreDeUsuario == null || !FORMATO_NOMBRE_DE_USUARIO.matcher(this.nombreDeUsuario).matches()) {
            throw new IllegalArgumentException("El nombre de usuario debe tener entre 3 y 30 caracteres: "
                    + "letras, números, punto, guion o guion bajo");
        }
        this.email = normalizarEmail(email);
        if (this.email == null || !FORMATO_EMAIL.matcher(this.email).matches()) {
            throw new IllegalArgumentException("El email es obligatorio y debe tener un formato válido");
        }
        this.contraseniaHash = contraseniaHash;
    }

    public void agregarPerfil(Perfil perfil) {
        if (perfil == null) {
            throw new IllegalArgumentException("El perfil es obligatorio");
        }
        if (this.tienePerfilDe(perfil.getRol())) {
            throw new IllegalArgumentException("El usuario ya tiene un perfil de " + perfil.getRol());
        }
        if (this.esCuentaInterna()) {
            throw new IllegalArgumentException("Las cuentas de administración y de chofer no suman otros perfiles");
        }
        this.perfiles.add(perfil);
    }

    public boolean esCuentaInterna() {
        return this.perfiles.stream().anyMatch(perfil -> !perfil.getRol().admiteRegistroPublico());
    }

    public void quitarPerfil(Rol rol, Long personaId) {
        this.perfiles.removeIf(perfil -> perfil.esDeRol(rol) && java.util.Objects.equals(perfil.getPersonaId(), personaId));
    }

    public void vincularGoogle(String googleId, String correoDeGoogle) {
        if (googleId == null || googleId.isBlank()) {
            throw new IllegalArgumentException("Falta el identificador de la cuenta de Google");
        }
        this.googleId = googleId;
        this.correoDeGoogle = normalizarEmail(correoDeGoogle);
    }

    public void desvincularGoogle() {
        this.googleId = null;
        this.correoDeGoogle = null;
    }

    public boolean tieneGoogleVinculado() {
        return this.googleId != null;
    }

    public boolean tienePerfilDe(Rol rol) {
        return this.perfiles.stream().anyMatch(perfil -> perfil.esDeRol(rol));
    }

    public Optional<Perfil> buscarPerfil(Rol rol) {
        return this.perfiles.stream().filter(perfil -> perfil.esDeRol(rol)).findFirst();
    }

    public Perfil perfilPredeterminado() {
        if (this.perfiles.isEmpty()) {
            throw new IllegalStateException("El usuario " + this.nombreDeUsuario + " no tiene ningún perfil");
        }
        return this.perfiles.getFirst();
    }

    public boolean tieneVariosPerfiles() {
        return this.perfiles.size() > 1;
    }

    // Se comparan sin espacios y sin distinguir mayúsculas: "Ana" y "ana" son el mismo usuario.
    public static String normalizarNombreDeUsuario(String nombreDeUsuario) {
        return nombreDeUsuario == null ? null : nombreDeUsuario.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
