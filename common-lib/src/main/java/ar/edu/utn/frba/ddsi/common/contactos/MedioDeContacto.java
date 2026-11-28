package ar.edu.utn.frba.ddsi.common.contactos;

public interface MedioDeContacto {
    String getValor();
    String getTipo();
    boolean esDestinoValido(String medioDeContacto);
}