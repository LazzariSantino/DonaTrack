package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadConContactoResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// El contacto de la entidad lleva su tipo (un +54 puede ser SMS o WhatsApp) y un mismo
// correo puede representar a varias entidades.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ContactosDeLaEntidadTest {

    @Autowired
    private EntidadBeneficiariaService entidadService;
    @Autowired
    private EntityManager entityManager;

    @Test
    void unaMismaPersonaPuedeRepresentarAVariasEntidades() {
        EntidadResponse comedor = entidadService.create(this.alta("Comedor Los Girasoles", "+541143000000", "WHATSAPP",
                List.of("ana@donatrack.org")));
        EntidadResponse merendero = entidadService.create(this.alta("Merendero La Esquina", "+541143001111", "WHATSAPP",
                List.of("ana@donatrack.org")));
        entityManager.flush();

        assertEquals(List.of("ana@donatrack.org"), comedor.correosPersonasRepresentantes());
        assertEquals(List.of("ana@donatrack.org"), merendero.correosPersonasRepresentantes());
    }

    @Test
    void elContactoParaLosAvisosTraeLosCorreosDeLosRepresentantes() {
        EntidadResponse comedor = entidadService.create(this.alta("Comedor La Ronda", "+541143006666", "WHATSAPP",
                List.of("ana@donatrack.org", "beto@donatrack.org")));
        entityManager.flush();

        EntidadConContactoResponse contacto = entidadService.obtenerContactosPorEntidades(List.of(comedor.id())).getFirst();
        assertEquals("+541143006666", contacto.destinatario());
        assertEquals(List.of("ana@donatrack.org", "beto@donatrack.org"), contacto.correosRepresentantes());
    }

    @Test
    void unCorreoRepetidoEnLaMismaEntidadQuedaUnaSolaVez() {
        EntidadResponse comedor = entidadService.create(this.alta("Comedor El Ombú", "+541143002222", "WHATSAPP",
                List.of("ana@donatrack.org", "ANA@donatrack.org", "beto@donatrack.org")));
        entityManager.flush();

        assertEquals(List.of("ana@donatrack.org", "beto@donatrack.org"), comedor.correosPersonasRepresentantes());
    }

    @Test
    void unNumeroArgentinoConTipoSmsQuedaComoSms() {
        EntidadResponse comedor = entidadService.create(this.alta("Comedor Las Flores", "+541143003333", "SMS", List.of()));

        assertEquals("SMS", comedor.tipoMedioDeContacto());
        assertEquals("+541143003333", comedor.medioDeContacto());
    }

    @Test
    void sinTipoSeDeduceDelValorComoAntes() {
        EntidadResponse conTelefono = entidadService.create(this.alta("Comedor Viejo", "+541143004444", null, List.of()));
        EntidadResponse conCorreo = entidadService.create(this.alta("Merendero Viejo", "merendero@gmail.com", null, List.of()));

        assertEquals("WHATSAPP", conTelefono.tipoMedioDeContacto());
        assertEquals("EMAIL", conCorreo.tipoMedioDeContacto());
    }

    @Test
    void unValorQueNoCorrespondeAlTipoSeRechaza() {
        assertThrows(BusinessException.class, () -> entidadService.create(
                this.alta("Comedor Confuso", "+541143005555", "EMAIL", List.of())));
        assertThrows(BusinessException.class, () -> entidadService.create(
                this.alta("Comedor Raro", "+541143005555", "PALOMA_MENSAJERA", List.of())));
    }

    private EntidadCreateRequest alta(String razonSocial, String contacto, String tipo, List<String> representantes) {
        return new EntidadCreateRequest("COMEDOR_COMUNITARIO", razonSocial, "Av. Amancio Alcorta", 2340, null, null,
                "Barracas", "CABA", "C1283", contacto, representantes, null, null, tipo);
    }
}
