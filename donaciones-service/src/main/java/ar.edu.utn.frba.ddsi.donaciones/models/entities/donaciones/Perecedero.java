package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class Perecedero implements CondicionDelBien {

    @Override
    public LocalDate vencimientoDe(String valorCargado) {
        if (valorCargado == null || valorCargado.isBlank()) {
            throw new BusinessException("Este bien es perecedero: indicá la fecha de vencimiento (fechaVencimiento, AAAA-MM-DD)");
        }
        LocalDate vencimiento;
        try {
            vencimiento = LocalDate.parse(valorCargado.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException("La fechaVencimiento '" + valorCargado + "' no tiene formato AAAA-MM-DD");
        }
        if (vencimiento.isBefore(LocalDate.now())) {
            throw new BusinessException("La fecha de vencimiento ya pasó: no se puede recibir un bien vencido");
        }
        return vencimiento;
    }

    @Override
    public EstadoBien estadoFisicoDe(String valorCargado) {
        return null;
    }

    @Override
    public boolean vencidoAl(LocalDate fechaVencimiento, LocalDate limite) {
        return fechaVencimiento != null && fechaVencimiento.isBefore(limite);
    }

    @Override
    public String getCondicionNombre() {
        return "PERECEDERO";
    }
}
