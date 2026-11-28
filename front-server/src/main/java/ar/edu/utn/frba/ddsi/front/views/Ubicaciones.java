package ar.edu.utn.frba.ddsi.front.views;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component("ubicaciones")
public class Ubicaciones {
    private static final String ARCHIVO = "static/datos/localidades.json";

    private final Map<String, List<String>> localidadesPorProvincia;

    public Ubicaciones() {
        try (InputStream datos = new ClassPathResource(ARCHIVO).getInputStream()) {
            this.localidadesPorProvincia = JsonMapper.builder().build()
                    .readValue(datos, new TypeReference<Map<String, List<String>>>() {
                    });
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer " + ARCHIVO, e);
        }
    }

    public Set<String> provincias() {
        return localidadesPorProvincia.keySet();
    }

    public List<String> localidadesDe(String provincia) {
        return provincia == null ? List.of() : localidadesPorProvincia.getOrDefault(provincia, List.of());
    }
}
