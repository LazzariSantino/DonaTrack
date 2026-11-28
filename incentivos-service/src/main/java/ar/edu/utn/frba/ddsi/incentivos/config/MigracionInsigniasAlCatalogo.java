package ar.edu.utn.frba.ddsi.incentivos.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
@Order(0)
public class MigracionInsigniasAlCatalogo implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(MigracionInsigniasAlCatalogo.class);
    private static final String TABLA = "insignia";
    private static final String COLUMNA_VIEJA = "mision_id";

    private final JdbcTemplate jdbc;

    public MigracionInsigniasAlCatalogo(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        this.migrar();
    }

    @Transactional
    public void migrar() {
        Optional<ColumnaVieja> vieja = jdbc.execute((ConnectionCallback<Optional<ColumnaVieja>>) conexion ->
                buscarColumnaVieja(conexion.getMetaData(), conexion.getCatalog(), conexion.getSchema()));
        if (vieja == null || vieja.isEmpty()) {
            return;
        }

        jdbc.update("UPDATE misionCompletada SET insignia_id = "
                + "(SELECT i.id FROM insignia i WHERE i.mision_id = misionCompletada.mision_id) WHERE insignia_id IS NULL");
        int misiones = jdbc.update("UPDATE mision SET insignia_id = "
                + "(SELECT i.id FROM insignia i WHERE i.mision_id = mision.id) WHERE insignia_id IS NULL");
        jdbc.update("UPDATE insignia SET imagen = NULL WHERE imagen IS NOT NULL AND imagen NOT LIKE '/subidas/%'");

        boolean esMySql = vieja.get().motor().toLowerCase().contains("mysql");
        for (String claveForanea : vieja.get().clavesForaneas()) {
            jdbc.execute("ALTER TABLE " + vieja.get().tabla() + (esMySql ? " DROP FOREIGN KEY " : " DROP CONSTRAINT ")
                    + claveForanea);
        }
        jdbc.execute("ALTER TABLE " + vieja.get().tabla() + " DROP COLUMN " + vieja.get().columna());
        log.info("Insignias pasadas al catálogo: {} misiones apuntan ahora a su insignia", misiones);
    }

    private static Optional<ColumnaVieja> buscarColumnaVieja(DatabaseMetaData metadatos, String catalogo, String esquema)
            throws SQLException {
        String tabla = null;
        try (ResultSet tablas = metadatos.getTables(catalogo, esquema, "%", new String[]{"TABLE"})) {
            while (tablas.next() && tabla == null) {
                if (TABLA.equalsIgnoreCase(tablas.getString("TABLE_NAME"))) {
                    tabla = tablas.getString("TABLE_NAME");
                }
            }
        }
        if (tabla == null) {
            return Optional.empty();
        }

        String columna = null;
        try (ResultSet columnas = metadatos.getColumns(catalogo, esquema, tabla, "%")) {
            while (columnas.next() && columna == null) {
                if (COLUMNA_VIEJA.equalsIgnoreCase(columnas.getString("COLUMN_NAME"))) {
                    columna = columnas.getString("COLUMN_NAME");
                }
            }
        }
        if (columna == null) {
            return Optional.empty();
        }

        List<String> clavesForaneas = new ArrayList<>();
        try (ResultSet claves = metadatos.getImportedKeys(catalogo, esquema, tabla)) {
            while (claves.next()) {
                if (COLUMNA_VIEJA.equalsIgnoreCase(claves.getString("FKCOLUMN_NAME"))) {
                    clavesForaneas.add(claves.getString("FK_NAME"));
                }
            }
        }
        return Optional.of(new ColumnaVieja(metadatos.getDatabaseProductName(), tabla, columna, clavesForaneas));
    }

    private record ColumnaVieja(String motor, String tabla, String columna, List<String> clavesForaneas) {
    }
}
