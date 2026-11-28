package ar.edu.utn.frba.ddsi.incentivos.dto.insignia;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InsigniaDifusionDTOTest {

    @Test
    void llevaLaUrlDeLaImagenDeLaInsignia() {
        Insignia insignia = new Insignia("Serie", "Por diez entregas.", "https://x/fotos/insignias/a.jpg");

        InsigniaDifusionDTO difusion = InsigniaDifusionDTO.de("Ana", "Oro", insignia);

        assertEquals("https://x/fotos/insignias/a.jpg", difusion.imagenInsignia());
        assertTrue(difusion.texto().startsWith("¡Ana (Oro) obtuvo la insignia «Serie»"));
    }
}
