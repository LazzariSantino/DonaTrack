package ar.edu.utn.frba.ddsi.common.contactos;

public class ContactoFactory {
    public static MedioDeContacto crearContacto(String medio, String destino) {
        if (medio == null) {
            throw new IllegalArgumentException("El medio de contacto no puede ser nulo.");
        }
        if (destino == null) {
            throw new IllegalArgumentException("El destino no puede ser nulo.");
        }
        return switch (medio.toUpperCase().trim()) {
            case "EMAIL", "CONTACTOEMAIL" -> new ContactoEmail(destino);
            case "SMS", "CONTACTOSMS" -> new ContactoSMS(destino);
            case "WHATSAPP", "CONTACTOWHATSAPP" -> new ContactoWhatsApp(destino);
            default -> throw new IllegalArgumentException("Medio de contacto no soportado: " + medio);
        };
    }
}