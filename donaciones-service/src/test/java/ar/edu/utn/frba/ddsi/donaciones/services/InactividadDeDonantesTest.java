package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuth;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import ar.edu.utn.frba.ddsi.donaciones.AuthDePrueba;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// E2: a quien pasa más de 20 días sin donar se le avisa una sola vez por ese período. Los días
// se cuentan desde la última donación o, si todavía no donó, desde el alta: un donante recién
// registrado (o importado del padrón) no está inactivo de entrada.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class InactividadDeDonantesTest {

    private static final AtomicInteger DNI = new AtomicInteger(40_100_000);

    @Autowired
    private DonanteService donanteService;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private DonacionesEventPublisher publicador;
    @MockitoBean
    private ClienteDeAuth auth;

    @BeforeEach
    void clavesDeAuth() {
        AuthDePrueba.configurar(auth);
    }

    @Test
    void unDonanteRecienRegistradoNoEstaInactivo() {
        Donante nuevo = this.donante(LocalDateTime.now(), null);

        donanteService.verificarInactividadDonante();

        verify(publicador, never()).publicarDonanteInactivo(this.elDonante(nuevo), eq(Donante.DIAS_PARA_INACTIVIDAD));
        assertNull(nuevo.getUltimoAvisoDeInactividad());
    }

    @Test
    void quienSeRegistroHaceMasDe20DiasYNoDonoRecibeUnSoloAviso() {
        Donante sinDonar = this.donante(LocalDateTime.now().minusDays(25), null);

        donanteService.verificarInactividadDonante();
        donanteService.verificarInactividadDonante();

        verify(publicador, times(1)).publicarDonanteInactivo(this.elDonante(sinDonar), eq(Donante.DIAS_PARA_INACTIVIDAD));
        assertNotNull(sinDonar.getUltimoAvisoDeInactividad());
    }

    @Test
    void quienDonoHacePocoNoEstaInactivo() {
        Donante activo = this.donante(LocalDateTime.now().minusDays(90), LocalDateTime.now().minusDays(5));

        donanteService.verificarInactividadDonante();

        verify(publicador, never()).publicarDonanteInactivo(this.elDonante(activo), eq(Donante.DIAS_PARA_INACTIVIDAD));
    }

    // Se le había avisado, después volvió a donar y otra vez pasaron más de 20 días: es un
    // período nuevo y corresponde otro aviso.
    @Test
    void despuesDeVolverADonarYOtroPeriodoSinActividadSeLeAvisaDeNuevo() {
        Donante volvio = this.donante(LocalDateTime.now().minusDays(90), LocalDateTime.now().minusDays(25));
        volvio.registrarAvisoDeInactividad(LocalDateTime.now().minusDays(40));
        donanteRepository.save(volvio);

        donanteService.verificarInactividadDonante();

        verify(publicador, times(1)).publicarDonanteInactivo(this.elDonante(volvio), eq(Donante.DIAS_PARA_INACTIVIDAD));
    }

    @Test
    void elAdminPuedeDispararElControlAMano() throws Exception {
        this.donante(LocalDateTime.now().minusDays(30), null);

        mockMvc.perform(post("/donaciones-service/donantes/inactividad")
                        .header("Authorization", "Bearer " + this.token(Roles.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avisados").isNumber());
    }

    @Test
    void unDonanteNoPuedeDispararElControl() throws Exception {
        mockMvc.perform(post("/donaciones-service/donantes/inactividad")
                        .header("Authorization", "Bearer " + this.token(Roles.DONANTE)))
                .andExpect(status().isForbidden());
    }

    private Donante donante(LocalDateTime alta, LocalDateTime ultimaActividad) {
        String dni = String.valueOf(DNI.incrementAndGet());
        PersonaHumana donante = new PersonaHumana("Ana", "Suárez", null, new Documento(TipoDocumento.DNI, dni),
                null, null, new ContactoEmail("ana" + dni + "@example.com"));
        donante.setFechaDeAlta(alta);
        donante.setFechaUltimaActividad(ultimaActividad);
        return donanteRepository.save(donante);
    }

    private Donante elDonante(Donante esperado) {
        return argThat(donante -> donante != null && esperado.getId().equals(donante.getId()));
    }

    private String token(String rol) {
        return AuthDePrueba.firmar(Jwts.builder()
                .subject("admin-de-prueba")
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, rol)
                .claim(JwtTokens.CLAIM_PERSONA_ID, 1)
                .expiration(Date.from(Instant.now().plusSeconds(60))));
    }
}
