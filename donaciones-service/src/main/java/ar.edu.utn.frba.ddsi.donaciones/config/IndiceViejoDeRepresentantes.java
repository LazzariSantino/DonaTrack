package ar.edu.utn.frba.ddsi.donaciones.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.DatabaseMetaData;
import java.util.List;

// Antes el correo de un representante era único en todo el sistema (un índice único sólo sobre
// correoRepresentante.email). Ahora es único por entidad (uk_correo_por_entidad), pero
// ddl-auto=update agrega índices y nunca los borra: en una base que ya existía, el índice viejo
// seguiría impidiendo que dos entidades compartan un representante. Este paso lo borra al
// arrancar. Es idempotente: si no está, no hace nada. Sólo aplica a MySQL (en los tests, con H2,
// el esquema se crea de cero).
@Component
public class IndiceViejoDeRepresentantes implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(IndiceViejoDeRepresentantes.class);

    private static final String INDICES_UNICOS_SOLO_DEL_EMAIL = """
            SELECT INDEX_NAME FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'correoRepresentante' AND NON_UNIQUE = 0
            GROUP BY INDEX_NAME
            HAVING COUNT(*) = 1 AND MAX(COLUMN_NAME) = 'email'
            """;

    private final JdbcTemplate jdbc;

    public IndiceViejoDeRepresentantes(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!this.esMySql()) {
                return;
            }
            List<String> indices = jdbc.queryForList(INDICES_UNICOS_SOLO_DEL_EMAIL, String.class);
            for (String indice : indices) {
                jdbc.execute("ALTER TABLE correoRepresentante DROP INDEX `" + indice.replace("`", "") + "`");
                log.info("Se borró el índice único viejo {} de correoRepresentante.email", indice);
            }
        } catch (RuntimeException e) {
            // No impide arrancar: en el peor caso sigue la restricción vieja, como hasta ahora.
            log.warn("No se pudo revisar el índice viejo de correoRepresentante: {}", e.getMessage());
        }
    }

    private boolean esMySql() {
        String motor = jdbc.execute((ConnectionCallback<String>) conexion -> {
            DatabaseMetaData datos = conexion.getMetaData();
            return datos.getDatabaseProductName();
        });
        return motor != null && motor.toLowerCase().contains("mysql");
    }
}
