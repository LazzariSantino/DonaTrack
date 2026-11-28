package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.events.dto.DonanteImportadoEvent;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.notificadores.ClienteBrevo;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.jpa.SpringDataNotificacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class InvitacionDelDonanteImportadoTest {

    private static final DonanteImportadoEvent ANA = new DonanteImportadoEvent(
            41L, "Ana Pérez", "EMAIL", "ana@example.com", "token-de-invitacion");

    @Autowired
    private NotificacionService service;

    @Autowired
    private SpringDataNotificacionRepository repositorio;

    @MockitoBean
    private ClienteBrevo correo;

    @BeforeEach
    void limpiar() {
        repositorio.deleteAll();
    }

    @Test
    void siElAvisoLlegaDosVecesLaInvitacionSaleUnaSola() {
        service.procesarDonanteImportado(ANA);
        service.procesarDonanteImportado(ANA);

        verify(correo, times(1)).enviar(any(), any(), any(), any());
        assertEquals(1, repositorio.count());
    }

    @Test
    void unaInvitacionNuevaAlMismoDonanteSaleAunqueYaHayaRecibidoOtra() {
        service.procesarDonanteImportado(ANA);
        service.procesarDonanteImportado(new DonanteImportadoEvent(
                41L, "Ana Pérez", "EMAIL", "ana@example.com", "otro-token-de-invitacion"));

        verify(correo, times(2)).enviar(any(), any(), any(), any());
    }

    @Test
    void cadaDonanteRecibeSuInvitacion() {
        service.procesarDonanteImportado(ANA);
        service.procesarDonanteImportado(new DonanteImportadoEvent(
                42L, "Luis Sosa", "EMAIL", "luis@example.com", "otro-token"));

        verify(correo, times(2)).enviar(any(), any(), any(), any());
    }
}
