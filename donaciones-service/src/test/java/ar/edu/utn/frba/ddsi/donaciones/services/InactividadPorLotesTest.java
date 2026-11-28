package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:inactividad-por-lotes;MODE=MySQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class InactividadPorLotesTest {

    private static final int DONANTES = 150;

    @Autowired
    private DonanteService donanteService;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoSpyBean
    private DonacionesEventPublisher eventos;
    @MockitoBean
    private AuthClient authClient;

    @Test
    void unAvisoQueFallaSoloDejaSinAvisarASuLoteYLaCorridaSiguienteLoCompleta() {
        List<Long> ids = IntStream.rangeClosed(1, DONANTES).mapToObj(this::inactivo).toList();
        Long queFalla = ids.get(10);
        doThrow(new IllegalStateException("se cortó la conexión"))
                .when(eventos).publicarDonanteInactivo(argThat(d -> d != null && queFalla.equals(d.getId())), anyInt());

        assertEquals(DONANTES - 100, donanteService.verificarInactividadDonante());
        assertEquals(DONANTES - 100, this.avisados());
        assertEquals(DONANTES - 100, this.eventosDeInactividad());

        Mockito.reset(eventos);

        assertEquals(100, donanteService.verificarInactividadDonante());
        assertEquals(DONANTES, this.avisados());
        assertEquals(DONANTES, this.eventosDeInactividad());
        assertEquals(0, donanteService.verificarInactividadDonante());
    }

    private Long inactivo(int i) {
        PersonaHumana donante = new PersonaHumana("Inactivo", "Lote" + i, null,
                new Documento(TipoDocumento.DNI, String.valueOf(42_000_000 + i)), null, null,
                new ContactoEmail("inactivo" + i + "@mail.com"));
        donante.setFechaDeAlta(LocalDateTime.now().minusDays(Donante.DIAS_PARA_INACTIVIDAD + 5));
        return donanteRepository.save(donante).getId();
    }

    private long avisados() {
        return jdbc.queryForObject("select count(*) from donante where ultimoAvisoDeInactividad is not null", Long.class);
    }

    private long eventosDeInactividad() {
        return jdbc.queryForObject("select count(*) from bandeja_de_salida where routing_key = 'donante.inactivo'",
                Long.class);
    }
}
