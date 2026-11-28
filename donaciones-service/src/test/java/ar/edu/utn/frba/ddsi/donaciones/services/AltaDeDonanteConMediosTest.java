package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DetallePersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.MedioDeContactoCreateRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.MedioDeContactoResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// En el registro el correo es obligatorio y el teléfono y el WhatsApp opcionales; la persona
// elige por cuál recibe los avisos.
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AltaDeDonanteConMediosTest {

    @Autowired
    private DonanteService donanteService;

    @MockitoBean
    private DonacionesEventPublisher eventos;

    @Test
    void sinOtrosMediosQuedaElCorreoComoPredeterminado() {
        DonanteResponse donante = donanteService.create(alta("30111222", List.of(), null));

        assertEquals("ana30111222@mail.com", donante.medioDeContacto());
        assertEquals(1, donante.mediosDeContacto().size());
    }

    @Test
    void sumaElTelefonoYElWhatsAppYUsaElQueSeEligio() {
        DonanteResponse donante = donanteService.create(alta("30111223", List.of(
                new MedioDeContactoCreateRequest("SMS", "+54 11 5555-1234"),
                new MedioDeContactoCreateRequest("WHATSAPP", "+54 9 11 5555-1234")), "WHATSAPP"));

        assertEquals(3, donante.mediosDeContacto().size());
        assertEquals("WHATSAPP", donante.mediosDeContacto().stream()
                .filter(MedioDeContactoResponse::predeterminado).findFirst().orElseThrow().tipo());
    }

    @Test
    void noSePuedeElegirComoPredeterminadoUnMedioQueNoSeCargo() {
        assertThrows(BusinessException.class, () -> donanteService.create(alta("30111224", List.of(), "SMS")));
    }

    @Test
    void sinCorreoComoMedioPrincipalNoSeDaDeAlta() {
        BusinessException error = assertThrows(BusinessException.class, () -> donanteService.create(
                new DonanteCreateRequest("+54 9 11 5555-1234",
                        new DetallePersonaHumana("Ana", "Gómez", LocalDate.of(1990, 5, 1), "DNI", "30111225", "FEMENINO",
                                "Av. Medrano", 951, null, null, "Almagro", "CABA", "C1179"),
                        List.of(), null)));

        assertEquals("medioDeContacto", error.getCampo());
    }

    private DonanteCreateRequest alta(String dni, List<MedioDeContactoCreateRequest> otros, String predeterminado) {
        return new DonanteCreateRequest("ana" + dni + "@mail.com",
                new DetallePersonaHumana("Ana", "Gómez", LocalDate.of(1990, 5, 1), "DNI", dni, "FEMENINO",
                        "Av. Medrano", 951, null, null, "Almagro", "CABA", "C1179"),
                otros, predeterminado);
    }
}
