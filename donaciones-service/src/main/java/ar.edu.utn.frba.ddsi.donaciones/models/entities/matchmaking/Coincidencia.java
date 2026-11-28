package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;

// Sin tabla: es una necesidad que quedó en el ranking de todos los algoritmos de una
// ejecución, con el promedio de sus scores. Se deriva de las filas de scoreNecesidad.
public record Coincidencia(
        Necesidad necesidad,
        double score) {
}
