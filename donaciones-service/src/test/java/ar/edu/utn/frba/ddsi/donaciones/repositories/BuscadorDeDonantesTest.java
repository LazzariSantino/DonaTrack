package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaJuridica;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Como en el padrón, hay varias personas con el mismo nombre: se distinguen por el DNI o
// por el correo, y el buscador tiene que poder llegar a cada una.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BuscadorDeDonantesTest {

    @Autowired
    private DonanteRepository donanteRepository;

    @BeforeEach
    void cargarHomonimos() {
        for (int i = 0; i < 5; i++) {
            donanteRepository.save(new PersonaHumana("Mateo Vega", null, null,
                    new Documento(TipoDocumento.DNI, "2107647" + i), null, null,
                    new ContactoEmail("mateovega920" + i + "@empresa.com")));
        }
        donanteRepository.save(new PersonaJuridica("Vega Hermanos S.A.", null, null, "30-71234568-9",
                new ContactoEmail("contacto@vegahermanos.com")));
    }

    @Test
    void lasPalabrasSeBuscanEnCualquierOrden() {
        assertEquals(5, donanteRepository.buscar("vega mateo", 20).size());
    }

    @Test
    void elDniSeparaAUnHomonimo() {
        List<Donante> encontrados = donanteRepository.buscar("Mateo Vega 21.076.473", 20);

        assertEquals(1, encontrados.size());
        assertEquals("21076473", ((PersonaHumana) encontrados.getFirst()).documentoIdentificatorio().numero());
    }

    @Test
    void tambienSeBuscaPorCorreo() {
        assertEquals(1, donanteRepository.buscar("mateovega9202@empresa.com", 20).size());
        assertEquals(1, donanteRepository.buscar("vegahermanos", 20).size());
    }

    @Test
    void cuentaTodasLasCoincidenciasAunqueMuestreMenos() {
        assertEquals(3, donanteRepository.buscar("vega", 3).size());
        assertEquals(6, donanteRepository.contarCoincidencias("vega"));
    }
}
