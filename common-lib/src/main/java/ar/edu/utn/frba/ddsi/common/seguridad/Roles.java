package ar.edu.utn.frba.ddsi.common.seguridad;

import java.util.Set;

// Nombres de los roles tal como viajan en el claim "rol" del token.
// DONANTE, ENTIDAD, CHOFER y ADMIN los emite auth-service para las personas; SERVICIO lo
// emite cada servicio para sus llamadas a otros servicios, nunca auth-service.
// El personaId de un CHOFER es su legajo en logistica-service.
public final class Roles {

    public static final String DONANTE = "DONANTE";
    public static final String ENTIDAD = "ENTIDAD";
    public static final String CHOFER = "CHOFER";
    public static final String ADMIN = "ADMIN";
    public static final String SERVICIO = "SERVICIO";

    public static final Set<String> DE_PERSONAS = Set.of(DONANTE, ENTIDAD, CHOFER, ADMIN);

    private Roles() {
    }
}
