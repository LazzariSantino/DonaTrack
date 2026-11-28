package ar.edu.utn.frba.ddsi.auth.security;

import ar.edu.utn.frba.ddsi.auth.exceptions.CredencialesInvalidasException;
import ar.edu.utn.frba.ddsi.auth.models.entities.sesion.SesionDeRefresco;
import ar.edu.utn.frba.ddsi.auth.repositories.SesionDeRefrescoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

// Refresh tokens revocables. A diferencia del access token (un JWT que cada servicio valida
// solo, sin preguntarle a nadie), el refresh token es un valor al azar que sólo auth-service
// conoce: así se puede rotar en cada uso, cerrar la sesión en el servidor y detectar un robo.
//
// El access token sigue siendo stateless: después de un logout vale hasta que vence (15 min).
// Es el precio de que los servicios no consulten a auth en cada pedido.
@Component
public class SesionesDeRefresco {

    private static final String REFRESH_INVALIDO = "El refresh token es inválido o está vencido";
    private static final int BYTES_DEL_TOKEN = 32;

    private final SesionDeRefrescoRepository repositorio;
    private final Duration duracion;
    private final Duration gracia;
    private final SecureRandom azar = new SecureRandom();

    public SesionesDeRefresco(SesionDeRefrescoRepository repositorio,
                              @Value("${jwt.refresh-token.dias}") long dias,
                              @Value("${donatrack.sesiones.gracia-segundos:30}") long graciaEnSegundos) {
        this.repositorio = repositorio;
        this.duracion = Duration.ofDays(dias);
        this.gracia = Duration.ofSeconds(graciaEnSegundos);
    }

    // Un login abre una familia nueva. De paso se borran las sesiones vencidas del usuario.
    public String abrir(String nombreDeUsuario) {
        Instant ahora = Instant.now();
        repositorio.borrarVencidas(nombreDeUsuario, ahora);
        return this.emitir(nombreDeUsuario, UUID.randomUUID().toString(), ahora);
    }

    // Cambia el refresh token por uno nuevo de la misma familia. Si el que llega ya se había
    // rotado (fuera del margen de gracia), se revoca toda la familia. Quien llame tiene que
    // dejar confirmada esa revocación aunque después responda 401.
    public Rotacion rotar(String token) {
        SesionDeRefresco sesion = this.buscar(token);
        Instant ahora = Instant.now();
        if (!sesion.sirve(ahora)) {
            throw new CredencialesInvalidasException(REFRESH_INVALIDO);
        }
        if (sesion.fueRotada()) {
            if (!sesion.rotadaHaceMenosDe(gracia, ahora)) {
                repositorio.revocarFamilia(sesion.getFamilia(), ahora);
                throw new CredencialesInvalidasException(REFRESH_INVALIDO);
            }
        } else {
            sesion.rotar(ahora);
            repositorio.save(sesion);
        }
        return new Rotacion(sesion.getNombreDeUsuario(),
                this.emitir(sesion.getNombreDeUsuario(), sesion.getFamilia(), ahora));
    }

    // Logout: revoca la familia entera. Si el token no existe no se dice nada, para no dar
    // pistas a quien prueba tokens.
    public void cerrar(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        repositorio.findByHashDelToken(hash(token))
                .ifPresent(sesion -> repositorio.revocarFamilia(sesion.getFamilia(), Instant.now()));
    }

    private SesionDeRefresco buscar(String token) {
        if (token == null || token.isBlank()) {
            throw new CredencialesInvalidasException(REFRESH_INVALIDO);
        }
        return repositorio.findByHashDelToken(hash(token))
                .orElseThrow(() -> new CredencialesInvalidasException(REFRESH_INVALIDO));
    }

    private String emitir(String nombreDeUsuario, String familia, Instant ahora) {
        byte[] bytes = new byte[BYTES_DEL_TOKEN];
        azar.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repositorio.save(new SesionDeRefresco(hash(token), familia, nombreDeUsuario, ahora, ahora.plus(duracion)));
        return token;
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("La JVM no tiene SHA-256", e);
        }
    }

    public record Rotacion(String nombreDeUsuario, String token) {
    }
}
