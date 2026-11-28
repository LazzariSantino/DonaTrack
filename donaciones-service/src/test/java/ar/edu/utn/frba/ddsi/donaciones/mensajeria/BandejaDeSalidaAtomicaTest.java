package ar.edu.utn.frba.ddsi.donaciones.mensajeria;

import ar.edu.utn.frba.ddsi.common.mensajeria.BandejaDeSalida;
import ar.edu.utn.frba.ddsi.donaciones.events.logistica.EntregaFallidaEvent;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mensajeria.MensajeSalienteDeDonaciones;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class BandejaDeSalidaAtomicaTest {

    @Autowired
    private BandejaDeSalida<MensajeSalienteDeDonaciones> bandejaDeSalida;
    @Autowired
    private PlatformTransactionManager transacciones;

    @Test
    void siLaOperacionHaceRollbackElEventoTampocoQuedaEnLaBandeja() {
        TransactionTemplate transaccion = new TransactionTemplate(transacciones);

        assertThrows(IllegalStateException.class, () -> transaccion.executeWithoutResult(estado -> {
            bandejaDeSalida.guardar("prueba.rollback", new EntregaFallidaEvent("e4", 1L, List.of(), "x", null, null));
            throw new IllegalStateException("falló la operación de negocio");
        }));

        assertEquals(0, bandejaDeSalida.pendientes(1000).stream()
                .filter(m -> m.routingKey().equals("prueba.rollback")).count());
    }
}
