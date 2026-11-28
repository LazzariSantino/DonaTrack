package ar.edu.utn.frba.ddsi.donaciones.models.entities.importadores;

import ar.edu.utn.frba.ddsi.common.padron.FilaDelPadron;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class ImportadorCSV implements Importador {


    @Override
    public List<FilaDelPadron> procesarArchivo(InputStream archivo) {
        try {
            return FilaDelPadron.leer(new String(archivo.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Ocurrió un error al leer el archivo CSV", e);
        }
    }
}
