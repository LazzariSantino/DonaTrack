package ar.edu.utn.frba.ddsi.donaciones.models.entities.importadores;

import ar.edu.utn.frba.ddsi.common.padron.FilaDelPadron;

import java.io.InputStream;
import java.util.List;

public interface Importador {
    List<FilaDelPadron> procesarArchivo(InputStream archivo);
}
