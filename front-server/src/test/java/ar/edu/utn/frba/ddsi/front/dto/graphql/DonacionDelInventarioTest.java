package ar.edu.utn.frba.ddsi.front.dto.graphql;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DonacionDelInventarioTest {

    @Test
    void laConsultaPideElDonanteYLaEntidadYElDetalleLosMuestra() {
        assertTrue(DonacionDelInventario.CONSULTA.contains("donante { id nombre }"));
        assertTrue(DonacionDelInventario.CONSULTA.contains("entidadBeneficiaria { id razonSocial }"));

        DonacionResponse asignada = new DonacionDelInventario(582L, null, "ASIGNACION_REALIZADA", "NUEVO", null,
                LocalDateTime.now(), new DonacionDelInventario.Nombre("Mobiliario"), new DonacionDelInventario.Nombre("Sillas"),
                List.of(), new DonacionDelInventario.Donante(5L, "Ana Díaz"),
                new DonacionDelInventario.Entidad(47L, "Merendero Abuela Rosa de Floresta")).comoRespuesta();

        assertEquals("Ana Díaz", asignada.donante());
        assertEquals(47L, asignada.entidadBeneficiariaId());
        assertEquals("Merendero Abuela Rosa de Floresta", asignada.entidadBeneficiaria());
        assertEquals("NUEVO", asignada.estadoFisico());
    }

    @Test
    void laQueTodaviaNoSeAsignoQuedaSinEntidad() {
        DonacionResponse enDeposito = new DonacionDelInventario(9L, null, "EN_DEPOSITO", null, null, LocalDateTime.now(),
                null, null, List.of(), new DonacionDelInventario.Donante(5L, "Ana Díaz"), null).comoRespuesta();

        assertNull(enDeposito.entidadBeneficiaria());
    }
}
