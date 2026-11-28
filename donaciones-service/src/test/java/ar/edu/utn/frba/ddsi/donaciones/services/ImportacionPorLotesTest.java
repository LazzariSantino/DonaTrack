package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.dto.importaciones.ImportacionCsvResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:importacion-por-lotes;MODE=MySQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class ImportacionPorLotesTest {

    private static final int FILAS = 150;
    private static final String CORREO_QUE_FALLA = "lote50@mail.com";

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
    void unaFilaQueRompeSuLoteNoSeLlevaALasDemasNiDejaEventosDeMas() {
        doThrow(new IllegalStateException("se cortó la conexión"))
                .when(eventos).publicarDonanteImportado(any(), eq(CORREO_QUE_FALLA));
        String padron = "TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono\n"
                + IntStream.rangeClosed(1, FILAS)
                .mapToObj(i -> "HUMANA,DNI," + (41000000 + i) + ",Persona Lote" + i + ",lote" + i + "@mail.com,")
                .collect(Collectors.joining("\n")) + "\n";
        ImportacionCsvResponse pedida = donanteService.importarDesdeCsv(
                new MockMultipartFile("archivo", "padron.csv", "text/csv", padron.getBytes(StandardCharsets.UTF_8)));

        donanteService.procesarImportacion(pedida.id(), padron);

        ImportacionCsvResponse terminada = donanteService.ultimaImportacion();
        assertEquals(FILAS, terminada.filasProcesadas());
        assertEquals(FILAS - 1, terminada.creados());
        assertEquals(1, terminada.errores());
        assertTrue(terminada.detalleErrores().getFirst().contains(CORREO_QUE_FALLA));
        assertFalse(donanteRepository.findByEmail(CORREO_QUE_FALLA).isPresent());
        assertTrue(donanteRepository.findByEmail("lote49@mail.com").isPresent());
        assertEquals(FILAS - 1, eventosCon("donante.registrado"));
        assertEquals(FILAS - 1, eventosCon("donante.importado"));
    }

    private long eventosCon(String routingKey) {
        return jdbc.queryForObject("select count(*) from bandeja_de_salida where routing_key = ?", Long.class, routingKey);
    }
}
