package ar.edu.utn.frba.ddsi.front.dto.logistica;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public record EntregaResponse(
        String id,
        Long entidadBeneficiariaId,
        String camionId,
        String estado,
        String motivoFallo,
        List<Long> donacionIds,
        UbicacionResponse ubicacionCamion,
        List<FotoEntregaResponse> fotos,
        String tokenDeSeguimiento,
        LocalDateTime fechaDelEstado) {

    private static final DateTimeFormatter DIA_Y_HORA = DateTimeFormatter.ofPattern("dd/MM 'a las' HH:mm");


    public String estadoLegible() {
        if (estado == null) {
            return "—";
        }
        return switch (estado) {
            case "PENDIENTE" -> "Pendiente";
            case "EN_TRASLADO" -> "En camino";
            case "ENTREGADA" -> "Entregada";
            case "NO_RECIBIDA" -> "No recibida";
            case "FALLIDA" -> "Entrega fallida";
            case "DEVUELTA_A_DEPOSITO" -> "Devuelta a depósito";
            case "CANCELADA" -> "Reprogramada";
            default -> estado;
        };
    }

    public boolean noFueRecibida() {
        return "NO_RECIBIDA".equals(estado);
    }

    public String cuandoPaso() {
        return fechaDelEstado == null ? "—" : DIA_Y_HORA.format(fechaDelEstado);
    }

    public String codigosDeLasDonaciones() {
        return donacionIds == null || donacionIds.isEmpty() ? "—"
                : String.join(", ", donacionIds.stream().sorted().map(DonacionResponse::codigoDe).toList());
    }

    public String claseDelChip() {
        if (estado == null) {
            return "p-info";
        }
        return switch (estado) {
            case "ENTREGADA" -> "p-ok";
            case "EN_TRASLADO" -> "p-info";
            case "NO_RECIBIDA", "FALLIDA" -> "p-danger";
            default -> "p-warn";
        };
    }

    public boolean fueEntregada() {
        return "ENTREGADA".equals(estado);
    }

    public boolean estaEnCamino() {
        return "EN_TRASLADO".equals(estado);
    }

    public boolean esperaConfirmacion() {
        return "ENTREGADA".equals(estado) || "EN_TRASLADO".equals(estado);
    }

    public int cuantasDonaciones() {
        return donacionIds == null ? 0 : donacionIds.size();
    }

    public String alConfirmar() {
        return this.cuantasDonaciones() > 1
                ? "Esta entrega incluye " + this.codigos() + ": al confirmar, pasan todas a Entregada y se les avisa a quienes donaron."
                : "Al confirmar, la donación pasa a Entregada y se le avisa a la persona donante.";
    }

    public String alRechazar() {
        return this.cuantasDonaciones() > 1
                ? "Esta entrega incluye " + this.codigos() + ": todas quedan como no recibidas y el caso pasa a revisión de administración."
                : "La donación queda como no recibida y el caso pasa a revisión de administración. Si vuelve al depósito, la entrega se replanifica.";
    }

    private String codigos() {
        List<String> codigos = donacionIds.stream().sorted().map(DonacionResponse::codigoDe).toList();
        return String.join(", ", codigos.subList(0, codigos.size() - 1)) + " y " + codigos.getLast();
    }

    public String marcha() {
        return UbicacionResponse.marchaDe(ubicacionCamion);
    }

    public String claseDeLaMarcha() {
        return UbicacionResponse.claseDeLaMarchaDe(ubicacionCamion);
    }

    public String ultimoReporte() {
        return UbicacionResponse.reporteDe(ubicacionCamion);
    }

    public String horaDelUltimoReporte() {
        return UbicacionResponse.horaDe(ubicacionCamion);
    }

    public String etiquetaDeLaUltimaPosicion() {
        return ubicacionCamion != null && ubicacionCamion.dejoDeReportar()
                ? "Última posición · sin señal desde entonces" : "Última posición";
    }

    public boolean muestraElCamion() {
        return this.estaEnCamino() && ubicacionCamion != null && ubicacionCamion.latitud() != null;
    }

    public String tituloDelSeguimiento() {
        return switch (estado == null ? "" : estado) {
            case "PENDIENTE" -> "La entrega todavía no salió";
            case "ENTREGADA" -> "La entrega llegó a destino";
            case "NO_RECIBIDA", "FALLIDA" -> "La entrega no se pudo completar";
            case "DEVUELTA_A_DEPOSITO" -> "La entrega volvió al depósito";
            case "CANCELADA" -> "La entrega se va a reprogramar";
            default -> "Seguimiento de la entrega";
        };
    }

    public String bajadaDelSeguimiento() {
        String cuando = fechaDelEstado == null ? "" : " el " + DIA_Y_HORA.format(fechaDelEstado);
        return switch (estado == null ? "" : estado) {
            case "PENDIENTE" -> "Está en el depósito, esperando la ruta que la lleva. Cuando el camión salga, vas a poder seguirlo desde acá.";
            case "ENTREGADA" -> "La entidad la recibió" + cuando + ". El recorrido terminó, así que ya no hay un camión que seguir.";
            case "NO_RECIBIDA", "FALLIDA" -> "La entidad no la recibió" + cuando + ". Administración revisa el caso para volver a programarla.";
            case "DEVUELTA_A_DEPOSITO" -> "Volvió al depósito" + cuando + " y se va a programar de nuevo.";
            case "CANCELADA" -> "Administración la sacó de la ruta" + cuando + ". Va a salir en una ruta nueva.";
            default -> "Dónde está el camión y a dónde va. Se actualiza cada vez que el camión informa su posición.";
        };
    }

    public String verboDelDestino() {
        return switch (estado == null ? "" : estado) {
            case "ENTREGADA" -> "Llegó a";
            case "NO_RECIBIDA", "FALLIDA", "DEVUELTA_A_DEPOSITO", "CANCELADA" -> "Iba a";
            default -> "Va a";
        };
    }

    public String fechaDelEstadoCorta() {
        return fechaDelEstado == null ? "—" : DIA_Y_HORA.format(fechaDelEstado);
    }
}
