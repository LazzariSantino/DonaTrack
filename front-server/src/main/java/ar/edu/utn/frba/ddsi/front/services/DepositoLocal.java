package ar.edu.utn.frba.ddsi.front.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "donatrack.fotos.deposito", havingValue = "local", matchIfMissing = true)
public class DepositoLocal implements DepositoDeFotos {
    private static final String PREFIJO_URL = "/subidas/";

    private final Path directorio;

    public DepositoLocal(@Value("${donatrack.subidas.directorio}") String directorio) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    @Override
    public String guardar(InputStream contenido, long tamanio, String ruta, String tipo) {
        try {
            Path destino = this.dentro(ruta).orElseThrow(() -> new IllegalArgumentException("Ruta inválida: " + ruta));
            Files.createDirectories(destino.getParent());
            Files.copy(contenido, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la foto", e);
        }
        return PREFIJO_URL + ruta;
    }

    @Override
    public void borrar(String url) {
        Optional<Path> archivo = this.archivoDe(url);
        if (archivo.isEmpty()) {
            return;
        }
        try {
            Files.deleteIfExists(archivo.get());
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo borrar la foto " + url, e);
        }
    }

    @Override
    public String copiar(String url, String ruta) {
        Path origen = this.archivoDe(url)
                .orElseThrow(() -> new IllegalArgumentException("La foto no es de este servidor: " + url));
        try (InputStream contenido = Files.newInputStream(origen)) {
            return this.guardar(contenido, Files.size(origen), ruta, null);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo copiar la foto", e);
        }
    }

    public Path directorio() {
        return directorio;
    }

    private Optional<Path> archivoDe(String url) {
        if (url == null || !url.startsWith(PREFIJO_URL)) {
            return Optional.empty();
        }
        return this.dentro(url.substring(PREFIJO_URL.length()));
    }

    private Optional<Path> dentro(String ruta) {
        Path archivo = directorio.resolve(ruta).normalize();
        return archivo.startsWith(directorio) ? Optional.of(archivo) : Optional.empty();
    }
}
