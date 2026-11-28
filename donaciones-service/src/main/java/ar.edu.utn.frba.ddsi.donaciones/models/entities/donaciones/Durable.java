package ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones;

import ar.edu.utn.frba.ddsi.common.Enums;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;

import java.time.LocalDate;

public class Durable implements CondicionDelBien {

    // Una silla no vence: pedir una fecha obligaba a inventarla.
    @Override
    public LocalDate vencimientoDe(String valorCargado) {
        return null;
    }

    @Override
    public EstadoBien estadoFisicoDe(String valorCargado) {
        if (valorCargado == null || valorCargado.isBlank()) {
            throw new BusinessException("Este bien es durable: indicá si es nuevo o usado (estadoFisico)");
        }
        return Enums.valorDe(EstadoBien.class, valorCargado, "estadoFisico");
    }

    @Override
    public boolean vencidoAl(LocalDate fechaVencimiento, LocalDate limite) {
        return false;
    }

    @Override
    public String getCondicionNombre() {
        return "DURABLE";
    }
}
