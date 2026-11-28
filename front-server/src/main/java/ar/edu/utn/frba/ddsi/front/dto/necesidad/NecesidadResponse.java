package ar.edu.utn.frba.ddsi.front.dto.necesidad;

import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

// Cobertura y estado los calcula donaciones-service con lo recibido en el período vigente:
// para una recurrente, desde inicioPeriodo hasta proximaRenovacion.
public record NecesidadResponse(
        Long id,
        String descripcion,
        String motivo,
        Long subcategoria,
        String subcategoriaNombre,
        String categoriaNombre,
        List<AsignacionResponse> asignaciones,
        double cantidadRequerida,
        String unidad,
        double cantidadAsignada,
        double cantidadRecibida,
        double cantidadEnCamino,
        double cantidadPendiente,
        double cantidadPorAsignar,
        int porcentajeCobertura,
        String estado,
        String tipoNecesidad,
        String frecuencia,
        Integer frecuenciaDias,
        LocalDateTime fechaInicio,
        LocalDateTime inicioPeriodo,
        LocalDateTime proximaRenovacion,
        Double cantidadRecibidaPeriodoAnterior,
        Long entidadNecesitadaId,
        String razonSocialEntidadNecesitada,
        boolean pasada,
        boolean cerrada,
        LocalDateTime fechaCierre,
        List<PeriodoResponse> periodosAnteriores) {

    public NecesidadResponse(Long id, String descripcion, String motivo, Long subcategoria, String subcategoriaNombre,
                             String categoriaNombre, List<AsignacionResponse> asignaciones, double cantidadRequerida,
                             String unidad, double cantidadAsignada, double cantidadRecibida, double cantidadEnCamino,
                             double cantidadPendiente, double cantidadPorAsignar, int porcentajeCobertura, String estado,
                             String tipoNecesidad, String frecuencia, Integer frecuenciaDias, LocalDateTime fechaInicio,
                             LocalDateTime inicioPeriodo, LocalDateTime proximaRenovacion,
                             Double cantidadRecibidaPeriodoAnterior, Long entidadNecesitadaId,
                             String razonSocialEntidadNecesitada) {
        this(id, descripcion, motivo, subcategoria, subcategoriaNombre, categoriaNombre, asignaciones,
                cantidadRequerida, unidad, cantidadAsignada, cantidadRecibida, cantidadEnCamino, cantidadPendiente,
                cantidadPorAsignar, porcentajeCobertura, estado, tipoNecesidad, frecuencia, frecuenciaDias, fechaInicio,
                inicioPeriodo, proximaRenovacion, cantidadRecibidaPeriodoAnterior, entidadNecesitadaId,
                razonSocialEntidadNecesitada, false, false, null, List.of());
    }

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public String cantidadConUnidad() {
        return conUnidad(cantidadRequerida);
    }

    // "6 de 30 unidades"
    public String recibidoDeLoPedido() {
        return numero(cantidadRecibida) + " de " + this.cantidadConUnidad();
    }

    public String cantidadAsignadaConUnidad() {
        return conUnidad(cantidadAsignada);
    }

    public String cantidadRecibidaConUnidad() {
        return conUnidad(cantidadRecibida);
    }

    public String cantidadPendienteConUnidad() {
        return conUnidad(cantidadPendiente);
    }

    public boolean tieneEnCamino() {
        return cantidadEnCamino > 0;
    }

    // "Asignado: 16 unidades (6 recibidas y 10 en camino)"
    public String detalleDeLoAsignado() {
        return "Asignado: " + this.cantidadAsignadaConUnidad() + " (" + numero(cantidadRecibida) + " recibidas y "
                + numero(cantidadEnCamino) + " en camino)";
    }

    public boolean tienePeriodoAnterior() {
        return this.esPeriodica() && cantidadRecibidaPeriodoAnterior != null && inicioPeriodo != null
                && frecuenciaDias != null;
    }

    // "Período anterior (05/11/2026 al 11/11/2026): recibió 100 de 100 paquetes · satisfecha"
    public String periodoAnterior() {
        if (!this.tienePeriodoAnterior()) {
            return "";
        }
        LocalDateTime inicioAnterior = inicioPeriodo.minusDays(frecuenciaDias);
        String balance = cantidadRecibidaPeriodoAnterior >= cantidadRequerida ? "satisfecha"
                : "faltaron " + conUnidad(cantidadRequerida - cantidadRecibidaPeriodoAnterior);
        return "Período anterior (" + inicioAnterior.format(DIA) + " al " + inicioPeriodo.minusDays(1).format(DIA)
                + "): recibió " + numero(cantidadRecibidaPeriodoAnterior) + " de " + this.cantidadConUnidad()
                + " · " + balance;
    }

    private static String numero(double cantidad) {
        return NumberFormat.getNumberInstance(Locale.forLanguageTag("es-AR")).format(cantidad);
    }

    // La subcategoría es la unidad de lo que se pide: "30 unidades de Sillas".
    public String queSePide() {
        return this.cantidadConUnidad() + (subcategoriaNombre == null ? "" : " de " + subcategoriaNombre);
    }

    private String conUnidad(double cantidad) {
        String numero = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-AR")).format(cantidad);
        return (numero + " " + (unidad == null ? "" : unidad.toLowerCase(Locale.ROOT))).trim();
    }

    public boolean esPeriodica() {
        return "RECURRENTE".equalsIgnoreCase(tipoNecesidad);
    }

    public boolean estaCubierta() {
        return "SATISFECHA".equals(estado);
    }

    public String periodicidad() {
        return frecuencia == null ? "periódica" : frecuencia.toLowerCase(Locale.ROOT);
    }

    // El criterio temporal de cada tipo, que es lo que los distingue.
    public String plazo() {
        if (!this.esPeriodica()) {
            return "Pedido único: se cierra cuando se cubre el total";
        }
        if (inicioPeriodo == null || proximaRenovacion == null) {
            return "Se renueva con periodicidad " + this.periodicidad();
        }
        return "Período actual: " + inicioPeriodo.format(DIA) + " al " + proximaRenovacion.minusDays(1).format(DIA)
                + " · vuelve a pedir " + this.cantidadConUnidad() + " el " + proximaRenovacion.format(DIA);
    }

    public String claseDelChip() {
        return switch (estado == null ? "" : estado) {
            case "SATISFECHA" -> "p-ok";
            case "PARCIALMENTE_CUBIERTA" -> "p-warn";
            default -> "p-info";
        };
    }

    public String estadoLegible() {
        return switch (estado == null ? "" : estado) {
            case "SATISFECHA" -> this.esPeriodica() ? "Satisfecha en este período" : "Satisfecha";
            case "PARCIALMENTE_CUBIERTA" -> "Parcialmente cubierta";
            default -> "Abierta";
        };
    }

    public List<PeriodoResponse> periodos() {
        return periodosAnteriores == null ? List.of() : periodosAnteriores;
    }

    public boolean tieneHistorialDePeriodos() {
        return this.esPeriodica() && !this.periodos().isEmpty();
    }

    // "3 de 4 completos"
    public String resumenDePeriodos() {
        long completos = this.periodos().stream().filter(PeriodoResponse::completo).count();
        int total = this.periodos().size();
        return completos + " de " + total + (total == 1 ? " completo" : " completos");
    }

    public String recibidoEn(PeriodoResponse periodo) {
        return numero(periodo.recibido()) + " de " + this.cantidadConUnidad();
    }

    public String faltanteEn(PeriodoResponse periodo) {
        return periodo.completo() ? "Completo" : "Faltaron " + conUnidad(cantidadRequerida - periodo.recibido());
    }

    public String comoTermino() {
        return cerrada ? "Cerrada" : "Cubierta";
    }

    public String claseDeComoTermino() {
        return cerrada ? "p-info" : "p-ok";
    }

    public String fechaDeCierre() {
        return fechaCierre == null ? "—" : fechaCierre.format(DIA);
    }
}
