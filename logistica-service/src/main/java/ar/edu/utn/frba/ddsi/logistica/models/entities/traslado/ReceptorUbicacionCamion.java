package ar.edu.utn.frba.ddsi.logistica.models.entities.traslado;

import org.springframework.stereotype.Component;

// Valida lo que manda el GPS antes de mover el camión. Ver docs/contrato-gps.md.
@Component
public class ReceptorUbicacionCamion {

    public void recibirUbicacion(Camion camion, Ubicacion ubicacion) {
        if (ubicacion.getLatitud() == null || ubicacion.getLongitud() == null) {
            throw new IllegalArgumentException("La latitud y la longitud son obligatorias");
        }
        if (ubicacion.getTimestamp() == null) {
            throw new IllegalArgumentException("El momento en que se tomó la posición es obligatorio");
        }
        if (ubicacion.getLatitud() < -90 || ubicacion.getLatitud() > 90) {
            throw new IllegalArgumentException("La latitud debe estar entre -90 y 90 grados");
        }
        if (ubicacion.getLongitud() < -180 || ubicacion.getLongitud() > 180) {
            throw new IllegalArgumentException("La longitud debe estar entre -180 y 180 grados");
        }
        if (ubicacion.getVelocidad() != null && ubicacion.getVelocidad() < 0) {
            throw new IllegalArgumentException("La velocidad no puede ser negativa");
        }
        if (ubicacion.esDelFuturo()) {
            throw new IllegalArgumentException("La posición tiene un momento en el futuro");
        }
        camion.actualizarUbicacion(ubicacion);
    }
}
