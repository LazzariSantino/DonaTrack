package ar.edu.utn.frba.ddsi.front.dto.notificacion;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public record NotificacionResponse(
        Long id,
        String medio,
        String destinatario,
        String mensaje,
        String motivo,
        Long personaId,
        String tipoPersona,
        boolean leida,
        LocalDateTime fecha,
        EstadoNotificacionResponse estadoActual,
        List<EstadoNotificacionResponse> historialNotificaciones) {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("d 'de' MMMM", ES_AR);
    private static final DateTimeFormatter DIA_CON_ANIO = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ES_AR);
    private static final int LARGO_DEL_RESUMEN = 90;
    private static final java.util.regex.Pattern FIN_DE_ORACION = java.util.regex.Pattern.compile("\\.(\\s|$)");

    public boolean esDe(String tipo, Long id) {
        return tipo != null && tipo.equalsIgnoreCase(tipoPersona) && id != null && id.equals(personaId);
    }

    // Los motivos que agrupa cada tipo de la bandeja; "general" junta el resto.
    private static final java.util.Map<String, List<String>> MOTIVOS_POR_TIPO = java.util.Map.of(
            "asignacion", List.of("DONACION_ASIGNADA", "RUTA_INICIADA"),
            "recepcion", List.of("ENTREGA_EXITOSA", "ENTREGA_FALLIDA"),
            "mision", List.of("MISION_COMPLETADA"),
            "rango", List.of("CAMBIO_CATEGORIA"),
            "inactividad", List.of("DONANTE_INACTIVO"),
            "general", List.of("INVITACION", "CANAL_DE_ENVIO", "GENERAL"));

    public String tipo() {
        return tipoDe(motivo);
    }

    public static String tipoDe(String motivo) {
        if (motivo == null) {
            return "general";
        }
        return MOTIVOS_POR_TIPO.entrySet().stream()
                .filter(e -> e.getValue().contains(motivo))
                .map(java.util.Map.Entry::getKey)
                .findFirst().orElse("general");
    }

    public static List<String> motivosDelTipo(String tipo) {
        return tipo == null || tipo.isBlank() ? List.of() : MOTIVOS_POR_TIPO.getOrDefault(tipo, List.of());
    }

    public String etiquetaDelMotivo() {
        return etiquetaDe(motivo, tipoPersona);
    }

    public static String etiquetaDe(String motivo, String tipoPersona) {
        if (motivo == null) {
            return "Novedad";
        }
        return switch (motivo) {
            case "DONACION_ASIGNADA" -> "Donación asignada";
            case "ENTREGA_EXITOSA" -> "Recepción confirmada";
            case "ENTREGA_FALLIDA" -> "Entrega fallida";
            case "MISION_COMPLETADA" -> "Misión cumplida";
            case "CAMBIO_CATEGORIA" -> "Cambio de rango";
            case "DONANTE_INACTIVO" -> "Hace rato que no donás";
            case "INVITACION" -> "Te sumamos a DonaTrack";
            case "CANAL_DE_ENVIO" -> "Canal de envío";
            case "RUTA_INICIADA" -> "ENTIDAD".equalsIgnoreCase(tipoPersona)
                    ? "Hay una entrega en camino" : "Tu donación salió del depósito";
            default -> "Novedad";
        };
    }

    public String claveDelDestinatario() {
        return tipoPersona + ":" + personaId;
    }

    public String tipoPersonaLegible() {
        return tipoPersona == null ? "" : tipoPersona.toLowerCase(ES_AR);
    }

    public String medioLegible() {
        return medio == null ? "" : medio.toLowerCase(ES_AR);
    }

    private static final java.util.regex.Pattern ENLACE = java.util.regex.Pattern.compile("https?://\\S+");

    public String enlace() {
        if (mensaje == null) {
            return null;
        }
        java.util.regex.Matcher m = ENLACE.matcher(mensaje);
        return m.find() ? m.group().replaceAll("[.,)]+$", "") : null;
    }

    public String mensajeSinEnlace() {
        String enlace = this.enlace();
        if (enlace == null) {
            return mensaje;
        }
        return mensaje.replace(enlace, "").replaceAll("\\s*:\\s*$", "").strip();
    }

    public String textoDelEnlace() {
        String enlace = this.enlace();
        if (enlace == null) {
            return null;
        }
        return enlace.contains("/seguir/") ? "Seguir la entrega en vivo"
                : enlace.endsWith("/incentivos") ? "Ver mis incentivos" : "Abrir el enlace";
    }

    public String resumen() {
        if (mensaje == null) {
            return "";
        }
        String primeraLinea = mensaje.lines()
                .map(String::strip)
                .filter(linea -> !linea.isEmpty() && !linea.endsWith(",") && !linea.endsWith(":"))
                .findFirst()
                .orElse(mensaje.strip());
        String primeraOracion = primeraOracion(primeraLinea);
        if (primeraOracion.split("\\s+").length < 3 && primeraOracion.length() < primeraLinea.length()) {
            primeraOracion = primeraOracion(primeraLinea.substring(primeraOracion.length()).strip());
        }
        return primeraOracion.length() <= LARGO_DEL_RESUMEN
                ? primeraOracion
                : primeraOracion.substring(0, LARGO_DEL_RESUMEN - 1).strip() + "…";
    }

    private static String primeraOracion(String texto) {
        java.util.regex.Matcher fin = FIN_DE_ORACION.matcher(texto);
        return fin.find() ? texto.substring(0, fin.start() + 1) : texto;
    }

    public String motivoDelFallo() {
        if (historialNotificaciones == null) {
            return null;
        }
        return historialNotificaciones.stream()
                .filter(estado -> "FALLIDA".equals(estado.tipo()))
                .map(estado -> estado.detalle() == null ? "sin detalle" : estado.detalle())
                .findFirst()
                .orElse(null);
    }

    public String cuando() {
        if (fecha == null) {
            return "";
        }
        LocalDateTime ahora = LocalDateTime.now();
        long minutos = Duration.between(fecha, ahora).toMinutes();
        if (minutos < 1) {
            return "Recién";
        }
        if (minutos < 60) {
            return minutos == 1 ? "Hace 1 minuto" : "Hace " + minutos + " minutos";
        }
        LocalDate dia = fecha.toLocalDate();
        if (dia.equals(ahora.toLocalDate())) {
            return "Hoy, " + HORA.format(fecha);
        }
        if (dia.equals(ahora.toLocalDate().minusDays(1))) {
            return "Ayer, " + HORA.format(fecha);
        }
        return (dia.getYear() == ahora.getYear() ? DIA : DIA_CON_ANIO).format(fecha);
    }

    public String claseDelIcono() {
        if (motivo == null) {
            return "ic-sky";
        }
        return switch (motivo) {
            case "ENTREGA_EXITOSA" -> "ic-teal";
            case "ENTREGA_FALLIDA" -> "ic-coral";
            case "MISION_COMPLETADA" -> "ic-coral";
            case "CAMBIO_CATEGORIA", "DONANTE_INACTIVO" -> "ic-gold";
            default -> "ic-sky";
        };
    }
}
