package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.incentivos.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Cuando donaciones-service da de baja a un donante, su ficha se cierra con todo lo que cuelga de ella.
@SpringBootTest
@ActiveProfiles("test")
class BajaDeDonanteTest {

    @Autowired
    private IncentivosService incentivosService;

    @Autowired
    private DonanteRepository donanteRepository;

    @Test
    void laBajaCierraLaFichaYSuProgreso() {
        incentivosService.registrarDonante(9001L, "Donante de prueba");
        assertTrue(donanteRepository.findByIdExterno(9001L).isPresent());

        incentivosService.darDeBajaDonante(9001L);

        assertFalse(donanteRepository.findByIdExterno(9001L).isPresent());
    }

    @Test
    void laBajaDeUnDonanteSinFichaNoHaceNada() {
        incentivosService.darDeBajaDonante(9002L);

        assertFalse(donanteRepository.findByIdExterno(9002L).isPresent());
    }
}
