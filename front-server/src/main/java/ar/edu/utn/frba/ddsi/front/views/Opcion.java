package ar.edu.utn.frba.ddsi.front.views;

import java.util.List;

public record Opcion(String codigo, String etiqueta) {

    public static final List<Opcion> GENEROS = List.of(
            new Opcion("FEMENINO", "Femenino"),
            new Opcion("MASCULINO", "Masculino"),
            new Opcion("OTRO", "Otro"));

    public static final List<Opcion> TIPOS_DE_ORGANIZACION = List.of(
            new Opcion("GUBERNAMENTAL", "Gubernamental"),
            new Opcion("ONG", "ONG"),
            new Opcion("EMPRESA", "Empresa"),
            new Opcion("INSTITUCION", "Institución"));

    public static final List<Opcion> TIPOS_DE_ENTIDAD = List.of(
            new Opcion("COMEDOR_COMUNITARIO", "Comedor comunitario"),
            new Opcion("MERENDERO", "Merendero"),
            new Opcion("ESCUELA", "Escuela"),
            new Opcion("HOSPITAL_PUBLICO", "Hospital público"),
            new Opcion("ONG_ASOCIADA", "ONG asociada"));

    public static final List<Opcion> UNIDADES = List.of(
            new Opcion("UNIDADES", "Unidades"),
            new Opcion("KILOGRAMOS", "Kilogramos"),
            new Opcion("GRAMOS", "Gramos"),
            new Opcion("LITROS", "Litros"));

    public static final List<Opcion> CONDICIONES = List.of(
            new Opcion("DURABLE", "Durable (nuevo o usado)"),
            new Opcion("PERECEDERO", "Perecedero (con vencimiento)"));

    public static final List<Opcion> MEDIOS_DE_CONTACTO = List.of(
            new Opcion("EMAIL", "Correo"),
            new Opcion("WHATSAPP", "WhatsApp"),
            new Opcion("SMS", "SMS"));
}
