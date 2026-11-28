package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.incentivos.dto.donacion.DonacionRecibidaEvent;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.ProgresoCategoriaResponse;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Corre docker/demo/flujo8-incentivos.sql contra el esquema real y comprueba que deja la demo armada.
@SpringBootTest
@ActiveProfiles("test")
class DatosDeDemoFlujo8Test {

    @Autowired
    private IncentivosService incentivosService;

    @Autowired
    private JdbcTemplate jdbc;

    private void correrElSeed(long cambioDeCategoria, long pierdeLaRacha) throws Exception {
        String script = Files.readString(Path.of("..", "docker", "demo", "flujo8-incentivos.sql"))
                .replace("SET @cambio_de_categoria = 1;", "SET @cambio_de_categoria = " + cambioDeCategoria + ";")
                .replace("SET @pierde_la_racha = 2;", "SET @pierde_la_racha = " + pierdeLaRacha + ";");
        String sinComentarios = Arrays.stream(script.split("\n"))
                .filter(linea -> !linea.strip().startsWith("--"))
                .reduce("", (a, b) -> a + b + "\n");
        // Todas las sentencias van en la misma conexión para que vivan las variables @...
        jdbc.execute((java.sql.Connection conexion) -> {
            try (var sentencia = conexion.createStatement()) {
                for (String sql : sinComentarios.split(";")) {
                    if (!sql.isBlank()) {
                        sentencia.execute(sql);
                    }
                }
            }
            return null;
        });
    }

    @Test
    void elSeedDejaUnDonanteAUnaEntregaDeSubirYOtroConLaRachaVencida() throws Exception {
        incentivosService.registrarDonante(8001L, "Elena");
        incentivosService.registrarDonante(8002L, "Fabián");

        correrElSeed(8001L, 8002L);
        correrElSeed(8001L, 8002L); // se puede correr dos veces

        ProgresoCategoriaResponse elena = incentivosService.getMisionesById(8001L);
        assertEquals("Colaborador", elena.categoriaActual());
        assertEquals(3, elena.completadas().size());
        assertEquals("Primera Entrega", elena.enCurso().nombre());

        incentivosService.procesarDonacionRecibida(new DonacionRecibidaEvent(
                9001L, 8001L, "Elena", null, null, 42L, LocalDateTime.now()));
        assertEquals("Sostenedor", incentivosService.getMisionesById(8001L).categoriaActual());

        assertEquals(1, incentivosService.getMisionesById(8002L).enCurso().progreso());
        assertTrue(incentivosService.evaluarRachaPorPasoDelTiempo() >= 1);
        assertEquals(0, incentivosService.getMisionesById(8002L).enCurso().progreso());
    }
}
