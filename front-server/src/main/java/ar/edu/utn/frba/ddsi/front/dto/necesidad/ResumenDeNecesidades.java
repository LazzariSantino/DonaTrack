package ar.edu.utn.frba.ddsi.front.dto.necesidad;

// Conteos que calcula donaciones-service; "abiertas" son las que todavía demandan algo.
public record ResumenDeNecesidades(long total, long abiertas, long satisfechas,
                                   long extraordinarias, long recurrentes) {

    public static final ResumenDeNecesidades VACIO = new ResumenDeNecesidades(0, 0, 0, 0, 0);
}
