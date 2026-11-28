package ar.edu.utn.frba.ddsi.auth.models.entities.usuario;

import java.util.Arrays;

public enum Rol {
    DONANTE(true),
    ENTIDAD(true),
    ADMIN(false),
    CHOFER(false);

    private final boolean registroPublico;

    Rol(boolean registroPublico) {
        this.registroPublico = registroPublico;
    }

    public boolean admiteRegistroPublico() {
        return this.registroPublico;
    }

    // Un donante o una entidad operan en nombre de una persona dada de alta en
    // donaciones-service. El administrador no representa a nadie.
    public boolean representaAUnaPersona() {
        return this != ADMIN;
    }

    public static Rol desde(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El rol es obligatorio");
        }
        try {
            return Rol.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Rol inválido: " + valor
                    + ". Valores posibles: " + Arrays.toString(Rol.values()));
        }
    }
}
