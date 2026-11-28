package ar.edu.utn.frba.ddsi.auth;

import ar.edu.utn.frba.ddsi.auth.security.ClavesDeFirma;
import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuth;
import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuthHttp;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import ar.edu.utn.frba.ddsi.common.seguridad.UsuarioAutenticado;
import com.jayway.jsonpath.JsonPath;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Flujo de autenticación contra los controllers reales: registro, login y refresh. También
// comprueba que los tokens que emite auth-service los acepta (o rechaza) la validación que
// usan los demás servicios, que vive en common-lib.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlujoTests {

    private static final String LOGIN = "/auth-service/auth/login";
    private static final String REFRESH = "/auth-service/auth/refresh";
    private static final String USUARIOS = "/auth-service/usuarios";
    private static final String CONTRASENIA = "una-contrasenia-valida";

    @Autowired
    private MockMvc mockMvc;

    @Value("${jwt.secret}")
    private String secreto;

    @Autowired
    private ClavesDeFirma claves;

    @Value("${donatrack.admin.nombre-de-usuario}")
    private String nombreAdmin;

    @Value("${donatrack.admin.contrasenia}")
    private String contraseniaAdmin;

    // ---------------------------------------------------------------- claves y servicios

    @Test
    void lasClavesPublicasSonPublicasYNoTraenLaPrivada() throws Exception {
        mockMvc.perform(get(ClienteDeAuthHttp.RUTA_CLAVES_PUBLICAS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
                .andExpect(jsonPath("$.keys[0].kid").value(claves.id()))
                .andExpect(jsonPath("$.keys[0].d").doesNotExist());
    }

    @Test
    void unServicioConElSecretoEquivocadoNoRecibeToken() throws Exception {
        pedirTokenDeServicio("logistica-service", "un-secreto-que-no-es")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @Test
    void unServicioQueNoEsDeDonaTrackNoRecibeToken() throws Exception {
        pedirTokenDeServicio("servicio-intruso", secreto).andExpect(status().isUnauthorized());
    }

    @Test
    void elTokenDeServicioLoValidanLosDemasServicios() {
        UsuarioAutenticado servicio = validadorDeLosServicios().validar(validadorDeLosServicios().tokenDeServicio());

        assertEquals("front-server", servicio.nombre());
        assertEquals(Roles.SERVICIO, servicio.rol());
    }

    // ---------------------------------------------------------------- login

    @Test
    void elLoginDelAdminDevuelveAccessYRefreshToken() throws Exception {
        login(nombreAdmin, contraseniaAdmin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
    }

    @Test
    void loginConContraseniaIncorrectaSeRechazaConUn401() throws Exception {
        login(nombreAdmin, "una-contrasenia-equivocada")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("invalid_credentials"));
    }

    @Test
    void loginConUsuarioInexistenteDaElMismoErrorQueConContraseniaIncorrecta() throws Exception {
        String conUsuarioInexistente = login("no-existe-" + UUID.randomUUID(), CONTRASENIA)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String conContraseniaIncorrecta = login(nombreAdmin, "una-contrasenia-equivocada")
                .andReturn().getResponse().getContentAsString();

        // Mismo mensaje: no se puede averiguar qué usuarios existen.
        String mensajeConContraseniaIncorrecta = JsonPath.read(conContraseniaIncorrecta, "$.message");
        String mensajeConUsuarioInexistente = JsonPath.read(conUsuarioInexistente, "$.message");
        assertEquals(mensajeConContraseniaIncorrecta, mensajeConUsuarioInexistente);
    }

    @Test
    void loginSinDatosSeRechazaConUn400() throws Exception {
        mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------- registro

    @Test
    void unDonanteRegistradoPuedeIniciarSesionYSuTokenLlevaRolYPersona() throws Exception {
        String usuario = usuarioNuevo();
        registrar(usuario, "DONANTE", 42L).andExpect(status().isCreated());

        String access = tokens(login(usuario, CONTRASENIA).andExpect(status().isOk()))[0];

        UsuarioAutenticado autenticado = validadorDeLosServicios().validar(access);
        assertEquals(usuario, autenticado.nombre());
        assertEquals(Roles.DONANTE, autenticado.rol());
        assertEquals(42L, autenticado.personaId());
    }

    @Test
    void elRegistroNoPermiteCrearAdministradores() throws Exception {
        registrar(usuarioNuevo(), "ADMIN", null).andExpect(status().isBadRequest());
    }

    @Test
    void elRegistroRechazaUnNombreDeUsuarioRepetido() throws Exception {
        String usuario = usuarioNuevo();
        registrar(usuario, "ENTIDAD", 1L).andExpect(status().isCreated());

        registrar(usuario, "ENTIDAD", 2L).andExpect(status().isConflict());
    }

    @Test
    void elRegistroRechazaUnaContraseniaCorta() throws Exception {
        String usuario = usuarioNuevo();
        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + validadorDeLosServicios().tokenDeServicio())
                        .content(cuerpoDeRegistro(usuario, "corta", "DONANTE", 1L)))
                .andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------------- refresh

    @Test
    void conUnRefreshTokenValidoSeObtieneUnAccessTokenNuevoQueAceptanLosServicios() throws Exception {
        String[] tokens = tokens(login(nombreAdmin, contraseniaAdmin));

        String nuevoAccess = tokens(refrescar(tokens[1]).andExpect(status().isOk()))[0];

        assertEquals(Roles.ADMIN, validadorDeLosServicios().validar(nuevoAccess).rol());
    }

    // Dos pedidos de la misma sesión que refrescan a la vez usan el mismo refresh token: dentro
    // del margen de gracia (30 s) el segundo no se toma como un robo y la sesión sigue.
    @Test
    void dosRefreshSimultaneosConElMismoTokenNoCortanLaSesion() throws Exception {
        String refresh = tokens(login(nombreAdmin, contraseniaAdmin))[1];

        String delPrimero = tokens(refrescar(refresh).andExpect(status().isOk()))[1];
        String delSegundo = tokens(refrescar(refresh).andExpect(status().isOk()))[1];

        refrescar(delPrimero).andExpect(status().isOk());
        refrescar(delSegundo).andExpect(status().isOk());
    }

    @Test
    void unAccessTokenNoSirveParaRefrescar() throws Exception {
        String access = tokens(login(nombreAdmin, contraseniaAdmin))[0];

        refrescar(access)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("invalid_credentials"));
    }

    @Test
    void unRefreshTokenVencidoSeRechaza() throws Exception {
        String vencido = Jwts.builder()
                .subject(nombreAdmin)
                .issuer("donatrack-auth-service")
                .claim("tipo", "refresh")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .header().keyId(claves.id()).and()
                .signWith(claves.privada(), Jwts.SIG.RS256)
                .compact();

        refrescar(vencido).andExpect(status().isUnauthorized());
    }

    @Test
    void unRefreshTokenFirmadoConOtraClaveSeRechaza() throws Exception {
        SecretKey otraClave = Keys.hmacShaKeyFor(
                "otra-clave-distinta-de-al-menos-32-bytes!!".getBytes(StandardCharsets.UTF_8));
        String ajeno = Jwts.builder()
                .subject(nombreAdmin)
                .issuer("donatrack-auth-service")
                .claim("tipo", "refresh")
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(otraClave, Jwts.SIG.HS256)
                .compact();

        refrescar(ajeno).andExpect(status().isUnauthorized());
    }

    @Test
    void unTextoCualquieraNoSirveComoRefreshToken() throws Exception {
        refrescar("esto-no-es-un-jwt").andExpect(status().isUnauthorized());
    }

    @Test
    void sinRefreshTokenSeRechazaConUn400() throws Exception {
        mockMvc.perform(post(REFRESH).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------ lo que ven los demás servicios

    @Test
    void unRefreshTokenNoSirveComoAccessTokenEnLosServicios() throws Exception {
        String refresh = tokens(login(nombreAdmin, contraseniaAdmin))[1];

        assertThrows(JwtException.class, () -> validadorDeLosServicios().validar(refresh));
    }

    @Test
    void elAccessTokenDelAdminLoAceptanLosServiciosSinPersonaAsociada() throws Exception {
        String access = tokens(login(nombreAdmin, contraseniaAdmin))[0];

        UsuarioAutenticado admin = validadorDeLosServicios().validar(access);

        assertEquals(Roles.ADMIN, admin.rol());
        assertEquals(null, admin.personaId());
    }

    // -------------------------------------------------------------- helpers

    private ResultActions login(String usuario, String contrasenia) throws Exception {
        return mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombreDeUsuario\":\"" + usuario + "\",\"contrasenia\":\"" + contrasenia + "\"}"));
    }

    private ResultActions refrescar(String refreshToken) throws Exception {
        return mockMvc.perform(post(REFRESH).contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    private ResultActions registrar(String usuario, String rol, Long personaId) throws Exception {
        // El registro lo pide el front con su token de servicio.
        return mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + validadorDeLosServicios().tokenDeServicio())
                .content(cuerpoDeRegistro(usuario, CONTRASENIA, rol, personaId)));
    }

    private String cuerpoDeRegistro(String usuario, String contrasenia, String rol, Long personaId) {
        return "{\"nombreDeUsuario\":\"" + usuario + "\",\"email\":\"" + usuario + "@donatrack.org\","
                + "\"contrasenia\":\"" + contrasenia + "\",\"rol\":\"" + rol + "\","
                + "\"personaId\":" + personaId + "}";
    }

    // Devuelve {accessToken, refreshToken} de una respuesta de login o de refresh.
    private String[] tokens(ResultActions respuesta) throws Exception {
        String cuerpo = respuesta.andReturn().getResponse().getContentAsString();
        return new String[]{JsonPath.read(cuerpo, "$.accessToken"), JsonPath.read(cuerpo, "$.refreshToken")};
    }

    private String usuarioNuevo() {
        return "usuario-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // La misma validación que corre en donaciones, incentivos, logística y notificaciones:
    // descarga las claves públicas de auth-service y le pide el token de servicio.
    private JwtTokens validadorDeLosServicios() {
        return new JwtTokens(secreto, "front-server", new ClienteDeAuth() {
            @Override
            public String clavesPublicas() {
                try {
                    return mockMvc.perform(get(ClienteDeAuthHttp.RUTA_CLAVES_PUBLICAS))
                            .andReturn().getResponse().getContentAsString();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }

            @Override
            public TokenEmitido tokenDeServicio(String servicio, String secretoDelServicio) {
                try {
                    String cuerpo = pedirTokenDeServicio(servicio, secretoDelServicio)
                            .andReturn().getResponse().getContentAsString();
                    Number expira = JsonPath.read(cuerpo, "$.expiraEnSegundos");
                    return new TokenEmitido(JsonPath.read(cuerpo, "$.accessToken"), expira.longValue());
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
        });
    }

    private ResultActions pedirTokenDeServicio(String servicio, String secretoDelServicio) throws Exception {
        return mockMvc.perform(post(ClienteDeAuthHttp.RUTA_TOKEN_DE_SERVICIO).contentType(MediaType.APPLICATION_JSON)
                .content("{\"servicio\":\"" + servicio + "\",\"secreto\":\"" + secretoDelServicio + "\"}"));
    }
}
