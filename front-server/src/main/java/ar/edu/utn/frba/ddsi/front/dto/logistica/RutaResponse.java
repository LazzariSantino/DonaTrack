package ar.edu.utn.frba.ddsi.front.dto.logistica;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public record RutaResponse(
        String id,
        String camionId,
        LocalDate fecha,
        String estado,
        List<DestinoResponse> destinosPendientes,
        List<DestinoResponse> destinosEntregados,
        List<DestinoResponse> destinosFallidos) {

    public boolean estaActiva() {
        return "PLANIFICADA".equals(estado) || "EN_CURSO".equals(estado);
    }

    public boolean esDeUnDiaAnterior() {
        return "PLANIFICADA".equals(estado) && fecha != null && fecha.isBefore(LocalDate.now());
    }

    public int paradas() {
        return this.cuantos(destinosPendientes) + this.cuantos(destinosEntregados) + this.cuantos(destinosFallidos);
    }

    public int entregadas() {
        return this.cuantos(destinosEntregados);
    }

    public int pendientes() {
        return this.cuantos(destinosPendientes);
    }

    public int fallidas() {
        return this.cuantos(destinosFallidos);
    }

    public List<Long> idsDeEntidades() {
        return this.destinos().stream()
                .filter(destino -> destino.entrega() != null)
                .map(destino -> destino.entrega().entidadBeneficiariaId())
                .toList();
    }

    public List<DestinoResponse> destinos() {
        List<DestinoResponse> todos = new ArrayList<>();
        if (destinosEntregados != null) {
            todos.addAll(destinosEntregados);
        }
        if (destinosFallidos != null) {
            todos.addAll(destinosFallidos);
        }
        if (destinosPendientes != null) {
            todos.addAll(destinosPendientes);
        }
        return todos;
    }

    public String resumen() {
        return this.fechaCorta() + " · " + this.detalleDeParadas();
    }

    public String fechaCorta() {
        return fecha == null ? "Sin fecha" : fecha.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    public String detalleDeParadas() {
        return contar(this.entregadas(), "entregada", "entregadas")
                + ", " + contar(this.fallidas(), "fallida", "fallidas")
                + ", " + contar(this.pendientes(), "pendiente", "pendientes");
    }

    public String paradasYDonaciones() {
        return contar(this.paradas(), "parada", "paradas") + " · " + contar(this.donaciones(), "donación", "donaciones");
    }

    public String avanceEnPalabras() {
        return (this.entregadas() + this.fallidas()) + " de " + contar(this.paradas(), "entrega", "entregas");
    }

    public String proximaParada() {
        if (destinosPendientes == null || destinosPendientes.isEmpty()
                || destinosPendientes.getFirst().direccion() == null) {
            return "Sin paradas pendientes";
        }
        return "Próxima parada: " + destinosPendientes.getFirst().direccion().enUnaLinea();
    }

    private static String contar(int n, String singular, String plural) {
        return n + " " + (n == 1 ? singular : plural);
    }

    public int donaciones() {
        return this.destinos().stream()
                .mapToInt(d -> d.entrega() == null ? 0 : d.entrega().cuantasDonaciones())
                .sum();
    }

    public int porcentajeAvance() {
        int total = this.paradas();
        if (total == 0) {
            return 0;
        }
        return (int) Math.round((this.entregadas() + this.fallidas()) * 100.0 / total);
    }

    public boolean puedeIniciarse() {
        return "PLANIFICADA".equals(estado);
    }

    public boolean estaEnCurso() {
        return "EN_CURSO".equals(estado);
    }

    public String estadoLegible() {
        if (estado == null) {
            return "—";
        }
        return switch (estado) {
            case "PLANIFICADA" -> "Planificada";
            case "EN_CURSO" -> "En curso";
            case "COMPLETADA" -> "Completada";
            default -> estado;
        };
    }

    public String claseDelChip() {
        if ("EN_CURSO".equals(estado)) {
            return "p-info";
        }
        return "COMPLETADA".equals(estado) ? "p-ok" : "p-warn";
    }

    private int cuantos(List<DestinoResponse> destinos) {
        return destinos == null ? 0 : destinos.size();
    }
}
