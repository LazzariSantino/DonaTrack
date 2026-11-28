package ar.edu.utn.frba.ddsi.donaciones;

import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

// Corre un seed de docker/demo como lo correría el mysql del contenedor: sentencia por sentencia,
// en la misma conexión para que vivan las variables @..., y con los ids que se le indiquen.
final class DatosDeDemo {
    private DatosDeDemo() {
    }

    static void correr(JdbcTemplate jdbc, String archivo, Map<String, Long> ids) throws Exception {
        String script = Files.readString(Path.of("..", "docker", "demo", archivo));
        for (Map.Entry<String, Long> id : ids.entrySet()) {
            script = script.replaceFirst("SET @" + id.getKey() + " = \\d+;", "SET @" + id.getKey() + " = " + id.getValue() + ";");
        }
        String sinComentarios = Arrays.stream(script.split("\\R"))
                .filter(linea -> !linea.strip().startsWith("--"))
                .collect(Collectors.joining("\n"));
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
}
