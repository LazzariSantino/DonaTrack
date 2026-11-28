package ar.edu.utn.frba.ddsi.notificaciones.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MotivoComoTexto implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(MotivoComoTexto.class);

    private static final String TIPO_DEL_MOTIVO = """
            SELECT DATA_TYPE FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notificacion' AND COLUMN_NAME = 'motivo'
            """;

    private final JdbcTemplate jdbc;

    public MotivoComoTexto(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!this.esMySql()) {
                return;
            }
            List<String> tipo = jdbc.queryForList(TIPO_DEL_MOTIVO, String.class);
            if (!tipo.isEmpty() && "enum".equalsIgnoreCase(tipo.getFirst())) {
                jdbc.execute("ALTER TABLE notificacion MODIFY motivo VARCHAR(30)");
                log.info("La columna notificacion.motivo pasó de ENUM a VARCHAR(30)");
            }
        } catch (RuntimeException e) {
            log.warn("No se pudo revisar el tipo de notificacion.motivo: {}", e.getMessage());
        }
    }

    private boolean esMySql() {
        String motor = jdbc.execute((ConnectionCallback<String>) conexion -> conexion.getMetaData().getDatabaseProductName());
        return motor != null && motor.toLowerCase().contains("mysql");
    }
}
