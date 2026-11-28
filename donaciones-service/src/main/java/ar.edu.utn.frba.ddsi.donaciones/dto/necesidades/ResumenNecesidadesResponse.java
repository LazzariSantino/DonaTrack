package ar.edu.utn.frba.ddsi.donaciones.dto.necesidades;

// Conteos para los paneles, sin traer las necesidades. "abiertas" son las que todavía
// demandan algo en su período vigente (ABIERTA o PARCIALMENTE_CUBIERTA).
public record ResumenNecesidadesResponse(long total, long abiertas, long satisfechas,
                                         long extraordinarias, long recurrentes) {
}
