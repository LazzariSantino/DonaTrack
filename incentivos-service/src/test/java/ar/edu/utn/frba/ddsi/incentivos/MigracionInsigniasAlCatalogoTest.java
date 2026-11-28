package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.incentivos.config.MigracionInsigniasAlCatalogo;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaDonanteRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.DonanteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class MigracionInsigniasAlCatalogoTest {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TransactionTemplate transaccion;
    @Autowired
    private MigracionInsigniasAlCatalogo migracion;
    @Autowired
    private CategoriaDonanteRepository categorias;
    @Autowired
    private DonanteRepository donantes;

    private Long completarLaPrimeraMision() {
        transaccion.executeWithoutResult(estado -> {
            CategoriaDonante colaborador = categorias.findCategoriasIniciales().getFirst();
            Donante ana = new Donante(99L, "Ana", null, colaborador);
            ana.completarMisionActual(YearMonth.now());
            donantes.save(ana);
        });
        return jdbc.queryForObject("SELECT mision_id FROM misionCompletada", Long.class);
    }

    private int columnasMisionIdEnInsignia() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE UPPER(TABLE_NAME) = 'INSIGNIA' AND UPPER(COLUMN_NAME) = 'MISION_ID'", Integer.class);
    }

    @Test
    void pasaLasAsignacionesViejasALaMisionYALasMisionesCompletadas() {
        Long misionId = this.completarLaPrimeraMision();
        Long insigniaId = jdbc.queryForObject("SELECT insignia_id FROM mision WHERE id = ?", Long.class, misionId);
        jdbc.execute("ALTER TABLE insignia ADD COLUMN mision_id BIGINT");
        jdbc.update("UPDATE insignia i SET mision_id = (SELECT m.id FROM mision m WHERE m.insignia_id = i.id)");
        jdbc.execute("ALTER TABLE insignia ADD CONSTRAINT FK_INSIGNIA_VIEJA FOREIGN KEY (mision_id) REFERENCES mision (id)");
        jdbc.execute("ALTER TABLE insignia ADD CONSTRAINT UK_INSIGNIA_VIEJA UNIQUE (mision_id)");
        jdbc.update("UPDATE insignia SET imagen = 'insignias/serie.png' WHERE id = ?", insigniaId);
        jdbc.update("UPDATE misionCompletada SET insignia_id = NULL");
        jdbc.update("UPDATE mision SET insignia_id = NULL");

        migracion.migrar();

        assertEquals(insigniaId, jdbc.queryForObject("SELECT insignia_id FROM mision WHERE id = ?", Long.class, misionId));
        assertEquals(insigniaId, jdbc.queryForObject("SELECT insignia_id FROM misionCompletada", Long.class));
        assertNull(jdbc.queryForObject("SELECT imagen FROM insignia WHERE id = ?", String.class, insigniaId));
        assertEquals(0, this.columnasMisionIdEnInsignia());
        assertEquals(15, jdbc.queryForObject("SELECT COUNT(*) FROM mision WHERE insignia_id IS NOT NULL", Integer.class));
    }

    @Test
    void sinLaColumnaViejaNoTocaNada() {
        jdbc.update("UPDATE insignia SET imagen = 'https://minio.local/insignias/a.png' WHERE id = (SELECT MIN(id) FROM insignia)");

        migracion.migrar();

        assertEquals("https://minio.local/insignias/a.png",
                jdbc.queryForObject("SELECT imagen FROM insignia WHERE id = (SELECT MIN(id) FROM insignia)", String.class));
    }
}
