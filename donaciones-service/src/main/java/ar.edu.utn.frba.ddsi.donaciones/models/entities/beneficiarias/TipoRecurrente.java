package ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.time.temporal.ChronoUnit;

public class TipoRecurrente implements TipoNecesidad {

    @Override
    public LocalDateTime inicioDelPeriodo(Necesidad necesidad) {
        Frecuencia frecuencia = necesidad.getFrecuencia();
        LocalDateTime fechaInicio = necesidad.getFechaInicio();
        long diasTotalesTranscurridos = ChronoUnit.DAYS.between(fechaInicio, LocalDateTime.now());
        long ciclosCompletados = diasTotalesTranscurridos / frecuencia.cantidadDias();
        long diasAAvanzar = ciclosCompletados * frecuencia.cantidadDias();
        return fechaInicio.plusDays(diasAAvanzar);
    }

    @Override
    public LocalDateTime proximaRenovacion(Necesidad necesidad) {
        return this.inicioDelPeriodo(necesidad).plusDays(necesidad.getFrecuencia().cantidadDias());
    }

    @Override
    public Double cantidadRecibidaEnElPeriodoAnterior(Necesidad necesidad) {
        LocalDateTime inicioActual = this.inicioDelPeriodo(necesidad);
        if (!inicioActual.isAfter(necesidad.getFechaInicio())) {
            return null;
        }
        LocalDateTime inicioAnterior = inicioActual.minusDays(necesidad.getFrecuencia().cantidadDias());
        return necesidad.getAsignaciones().stream()
                .filter(asignacion -> asignacion.fueRecibidaEntre(inicioAnterior, inicioActual))
                .mapToDouble(Asignacion::cantidadAsignada)
                .sum();
    }

    @Override
    public boolean terminoSuPedido(Necesidad necesidad) {
        return false;
    }

    // Del más reciente al más viejo: lo que llegó en cada período que ya cerró.
    @Override
    public List<PeriodoCumplido> periodosAnteriores(Necesidad necesidad) {
        int dias = necesidad.getFrecuencia().cantidadDias();
        LocalDateTime actual = this.inicioDelPeriodo(necesidad);
        List<PeriodoCumplido> periodos = new ArrayList<>();
        for (LocalDateTime fin = actual; fin.isAfter(necesidad.getFechaInicio()); fin = fin.minusDays(dias)) {
            LocalDateTime inicio = fin.minusDays(dias);
            LocalDateTime desde = inicio;
            LocalDateTime hasta = fin;
            double recibido = necesidad.getAsignaciones().stream()
                    .filter(asignacion -> asignacion.fueRecibidaEntre(desde, hasta))
                    .mapToDouble(Asignacion::cantidadAsignada)
                    .sum();
            periodos.add(new PeriodoCumplido(inicio, fin, recibido, recibido >= necesidad.getCantidadRequerida()));
        }
        return periodos;
    }

    @Override
    public double urgencia() {
        return 0.5d;
    }

    @Override
    public String getTipoNombre() {
        return "RECURRENTE";
    }
}
