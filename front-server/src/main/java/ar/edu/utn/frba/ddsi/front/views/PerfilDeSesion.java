package ar.edu.utn.frba.ddsi.front.views;

import java.io.Serializable;

public record PerfilDeSesion(
        String rol,
        Long personaId,
        String nombre,
        String correo,
        String etiqueta,
        String claseDelRol,
        String claseDelAvatar,
        String inicio,
        String notificaciones,
        String fichaEtiqueta,
        String fichaHref) implements Serializable {

    public static PerfilDeSesion de(String rol, Long personaId, String nombre, String correo) {
        return switch (rol) {
            case "DONANTE" -> new PerfilDeSesion(rol, personaId, nombre, correo,
                    "Donante", "rol-donante", "",
                    "/panel", "/notificaciones", "Mi perfil", "/perfil");
            case "ENTIDAD" -> new PerfilDeSesion(rol, personaId, nombre, correo,
                    "Entidad beneficiaria", "rol-entidad", "ent",
                    "/panel", "/entidad/notificaciones", "Perfil de la entidad", "/entidad/perfil");
            case "ADMIN" -> new PerfilDeSesion(rol, personaId, "Administración", correo,
                    "Persona administradora", "rol-admin", "adm",
                    "/panel", "/admin/notificaciones", null, null);
            case "CHOFER" -> new PerfilDeSesion(rol, personaId, nombre, correo,
                    "Chofer", "rol-chofer", "chf",
                    "/chofer", "/chofer", null, null);
            default -> new PerfilDeSesion(rol, personaId, nombre, correo,
                    rol, "rol-donante", "", "/panel", "/notificaciones", null, null);
        };
    }

    public String iniciales() {
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length >= 2) {
            return ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase();
        }
        return nombre.substring(0, Math.min(2, nombre.length())).toUpperCase();
    }

    public boolean esDeRol(String otro) {
        return rol.equals(otro);
    }

    public boolean tieneFicha() {
        return fichaEtiqueta != null;
    }
}
