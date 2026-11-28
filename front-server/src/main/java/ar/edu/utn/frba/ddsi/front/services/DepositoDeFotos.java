package ar.edu.utn.frba.ddsi.front.services;

import java.io.InputStream;

public interface DepositoDeFotos {

    String guardar(InputStream contenido, long tamanio, String ruta, String tipo);

    void borrar(String url);

    String copiar(String url, String ruta);
}
