package ar.edu.utn.frba.ddsi.front.dto.logistica;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record SolicitudPlanificacionResponse(
        String requestId,
        LocalDateTime fechaCreacion,
        String estado,
        String motivoFallo,
        LocalDate fechaPlanificada,
        List<String> codigosNoAsignados) {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");
    private static final DateTimeFormatter JORNADA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES_AR);
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM", ES_AR);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm", ES_AR);

    public String jornada() {
        return fechaPlanificada == null ? "Planificación sin fecha" : "Planificación del " + JORNADA.format(fechaPlanificada);
    }

    public String detalle() {
        String cuando = fechaCreacion == null ? "Generada" :
                "Generada el " + DIA.format(fechaCreacion) + " a las " + HORA.format(fechaCreacion);
        String resultado = "FALLIDA".equals(estado) && motivoFallo != null ? " Falló: " + motivoFallo : "";
        return cuando + "." + resultado;
    }

    public List<String> noAsignados() {
        return codigosNoAsignados == null ? List.of() : codigosNoAsignados;
    }

    public static List<SolicitudPlanificacionResponse> sinTerminar(List<SolicitudPlanificacionResponse> solicitudes) {
        LocalDateTime ultimaCompletada = solicitudes.stream()
                .filter(s -> "COMPLETADA".equals(s.estado()) && s.fechaCreacion() != null)
                .map(SolicitudPlanificacionResponse::fechaCreacion)
                .max(Comparator.naturalOrder())
                .orElse(LocalDateTime.MIN);
        return solicitudes.stream()
                .filter(s -> s.fechaCreacion() != null && s.fechaCreacion().isAfter(ultimaCompletada))
                .sorted(Comparator.comparing(SolicitudPlanificacionResponse::fechaCreacion).reversed())
                .toList();
    }

    public boolean estaEnCurso() {
        return "PENDIENTE".equals(estado);
    }

    public String estadoLegible() {
        return ESTADOS.getOrDefault(estado, estado == null ? "—" : estado);
    }

    private static final Map<String, String> ESTADOS = Map.of(
            "PENDIENTE", "En curso",
            "COMPLETADA", "Completada",
            "FALLIDA", "Falló");

    public String pedidaEl() {
        return fechaCreacion == null ? "—" : DIA.format(fechaCreacion) + " a las " + HORA.format(fechaCreacion);
    }

    public String paraElDia() {
        return fechaPlanificada == null ? "—" : DateTimeFormatter.ofPattern("dd/MM/yyyy").format(fechaPlanificada);
    }

    public boolean tieneMotivo() {
        return motivoFallo != null && !motivoFallo.isBlank();
    }

    public String claseDelChip() {
        if (estado == null) {
            return "p-info";
        }
        return switch (estado) {
            case "COMPLETADA" -> "p-ok";
            case "FALLIDA" -> "p-danger";
            default -> "p-warn";
        };
    }
}
