package ar.edu.utn.frba.ddsi.common.mensajeria;

import java.util.List;

public interface FuenteDeMensajesSalientes {

    List<MensajeDeEvento> pendientes(int maximo);

    void marcarPublicados(List<MensajeDeEvento> mensajes);

    void registrarFallo(MensajeDeEvento mensaje, String error);
}
