package ar.edu.utn.frba.ddsi.incentivos.dto.insignia;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;

// Contrato con el workflow de n8n: publica en Instagram "imagenInsignia" con "texto" como descripción.
public record InsigniaDifusionDTO(
        String nombreDonante,
        String categoria,
        String insignia,
        String descripcionInsignia,
        String texto,
        String imagenInsignia
) {
    public static InsigniaDifusionDTO de(String nombreDonante, String categoria, Insignia insignia) {
        String texto = "¡" + nombreDonante + " (" + categoria + ") obtuvo la insignia «" + insignia.getNombre()
                + "» en DonaTrack! " + (insignia.getDescripcion() == null ? "" : insignia.getDescripcion());
        return new InsigniaDifusionDTO(nombreDonante, categoria, insignia.getNombre(),
                insignia.getDescripcion(), texto.strip(), insignia.getImagen());
    }
}
