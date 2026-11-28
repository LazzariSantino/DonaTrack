package ar.edu.utn.frba.ddsi.front.dto.notificacion;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificacionResponseTest {

    @Test
    void unMensajeCortoSeMuestraEntero() {
        String mensaje = "¡Buenas noticias! Tu donación ha sido asignada con éxito a la entidad: Escuela N° 14";

        assertEquals(mensaje, conMensaje(mensaje).resumen());
    }

    @Test
    void seQuedaConLaPrimeraOracion() {
        assertEquals("¡Felicitaciones! Completaste la misión Primer paso y ganaste la insignia Pionera.",
                conMensaje("¡Felicitaciones! Completaste la misión Primer paso y ganaste la insignia Pionera. "
                        + "Podés verla en tus incentivos: http://localhost:8085/incentivos").resumen());
    }

    @Test
    void unaOracionLargaSeRecortaConPuntosSuspensivos() {
        String resumen = conMensaje("¡Tienen una nueva donación asignada! Los bienes están listos para cubrir "
                + "la necesidad: Frazadas para el invierno de la sede de Barracas").resumen();

        assertTrue(resumen.length() <= 90, resumen);
        assertTrue(resumen.endsWith("…"), resumen);
    }

    @Test
    void elSaludoNoEsElResumen() {
        assertEquals("Se ha registrado exitosamente la recepción de las donaciones en sus instalaciones.",
                conMensaje("Estimados miembros de Comedor Los Girasoles:\n\n"
                        + "Se ha registrado exitosamente la recepción de las donaciones en sus instalaciones.\n\n"
                        + "--- COMPROBANTE DE RECEPCIÓN ---").resumen());
    }

    @Test
    void unSaludoSueltoNoEsElResumen() {
        assertEquals("Lamentamos informarte que la entrega de tu donación del 2026-10-09 no pudo concretarse.",
                conMensaje("Hola. Lamentamos informarte que la entrega de tu donación del 2026-10-09 no pudo concretarse.\n"
                        + "Motivo reportado: Sede cerrada").resumen());
    }

    @Test
    void elPuntoDeUnDominioNoCortaLaOracion() {
        assertEquals("Seguí la entrega en https://donatrack.org.ar/seguir/abc hasta que llegue.",
                conMensaje("Seguí la entrega en https://donatrack.org.ar/seguir/abc hasta que llegue. Gracias.").resumen());
    }

    @Test
    void elMotivoDelFalloSaleDelHistorial() {
        NotificacionResponse fallida = new NotificacionResponse(1L, "EMAIL", "a@b.com", "Hola.", "GENERAL", 1L,
                "DONANTE", false, LocalDateTime.now(), null, List.of(
                estado("PENDIENTE", null),
                estado("FALLIDA", "El correo no está configurado (MAIL_USERNAME / MAIL_PASSWORD)")));

        assertEquals("El correo no está configurado (MAIL_USERNAME / MAIL_PASSWORD)", fallida.motivoDelFallo());
        assertNull(conMensaje("Hola.").motivoDelFallo());
    }

    private static NotificacionResponse conMensaje(String mensaje) {
        return new NotificacionResponse(1L, "EMAIL", "a@b.com", mensaje, "GENERAL", 1L, "DONANTE", false,
                LocalDateTime.now(), null, List.of(estado("COMPLETADA", null)));
    }

    private static EstadoNotificacionResponse estado(String tipo, String detalle) {
        return new EstadoNotificacionResponse(1L, tipo, LocalDateTime.now(), detalle);
    }
}
