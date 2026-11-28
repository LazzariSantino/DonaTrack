package ar.edu.utn.frba.ddsi.logistica;

import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuth;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaPlanificacionCallbackRequest;
import ar.edu.utn.frba.ddsi.logistica.services.RutaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebhookDelPlanificadorTest {

    private static final String CALLBACK = "/logistica-service/rutas/callback";
    private static final String COMPLETADO = """
            {"event_id":"ev-1","event_type":"routing.completed","request_id":"req-7","timestamp":"2026-11-24T10:00:00Z",
             "data":{"routes":[{"truckId":"camion-1","assignedRouteId":"r-1","stops":[]}],
                     "unassignedDeliveries":[{"deliveryCode":"42"}]}}
            """;

    @MockitoBean
    private ClienteDeAuth auth;

    @MockitoBean
    private RutaService rutaService;

    @Autowired
    private MockMvc mockMvc;

    @Value("${api.rutas.client-secret}")
    private String secreto;

    @BeforeEach
    void clavesDeAuth() {
        AuthDePrueba.configurar(auth);
    }

    @Test
    void conLaFirmaCorrectaElResultadoLlegaAlServicio() throws Exception {
        mockMvc.perform(post(CALLBACK).contentType("application/json").content(COMPLETADO)
                        .header("X-Signature", this.firmar(COMPLETADO)))
                .andExpect(status().isOk());

        ArgumentCaptor<RutaPlanificacionCallbackRequest> recibido = ArgumentCaptor.forClass(RutaPlanificacionCallbackRequest.class);
        verify(rutaService).recibirPlanificacion(recibido.capture());
        assertTrue(recibido.getValue().fueExitoso());
        assertEquals("req-7", recibido.getValue().requestId());
        assertEquals("camion-1", recibido.getValue().rutas().getFirst().truckId());
        assertEquals("42", recibido.getValue().entregasNoAsignadas().getFirst().deliveryCode());
    }

    @Test
    void conOtraFirmaSeRechazaSinTocarNada() throws Exception {
        mockMvc.perform(post(CALLBACK).contentType("application/json").content(COMPLETADO)
                        .header("X-Signature", this.firmar(COMPLETADO.replace("req-7", "req-8"))))
                .andExpect(status().isUnauthorized());

        verify(rutaService, never()).recibirPlanificacion(any());
    }

    @Test
    void unCuerpoFirmadoPeroMalFormadoDevuelve400() throws Exception {
        String roto = "{\"event_type\":";

        mockMvc.perform(post(CALLBACK).contentType("application/json").content(roto)
                        .header("X-Signature", this.firmar(roto)))
                .andExpect(status().isBadRequest());

        verify(rutaService, never()).recibirPlanificacion(any());
    }

    private String firmar(String cuerpo) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(cuerpo.getBytes(StandardCharsets.UTF_8)));
    }
}
