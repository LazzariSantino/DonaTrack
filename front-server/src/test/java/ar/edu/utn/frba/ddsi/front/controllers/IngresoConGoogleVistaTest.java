package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.NotificacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.SesionService;
import ar.edu.utn.frba.ddsi.front.views.RegistroConGoogle;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"jwt.secret=una-clave-de-prueba-de-al-menos-treinta-y-dos-bytes",
        "donatrack.sso.google.client-id=donatrack.apps.googleusercontent.com",
        "donatrack.sso.google.client-secret=secreto-de-prueba"})
@AutoConfigureMockMvc
class IngresoConGoogleVistaTest {
    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private DonacionesApiService donacionesApi;
    @MockitoBean
    private NotificacionesApiService notificacionesApi;
    @MockitoBean
    private SesionService sesionService;

    @Test
    void elLoginOfreceGoogle() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ingresar con Google")))
                .andExpect(content().string(containsString("/oauth2/authorization/google")));
    }

    @Test
    void elRegistroQueVieneDeGoogleLlegaConLosDatosCargados() throws Exception {
        mvc.perform(get("/registro").sessionAttr("registroConGoogle",
                        new RegistroConGoogle("id-token", "ana@gmail.com", "Ana", "Suárez")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Estás creando tu cuenta con Google")))
                .andExpect(content().string(containsString("value=\"ana@gmail.com\"")))
                .andExpect(content().string(containsString("value=\"Ana\"")));
    }

    @Test
    void registrarseSinGoogleDescartaLosDatos() throws Exception {
        mvc.perform(get("/registro/sin-google").sessionAttr("registroConGoogle",
                        new RegistroConGoogle("id-token", "ana@gmail.com", "Ana", "Suárez")))
                .andExpect(status().is3xxRedirection())
                .andExpect(request().sessionAttributeDoesNotExist("registroConGoogle"));
    }

    @Test
    void elBotonLlevaAGoogleConElClientIdYLosScopes() throws Exception {
        mvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("accounts.google.com")))
                .andExpect(header().string("Location", containsString("client_id=donatrack.apps.googleusercontent.com")))
                .andExpect(header().string("Location", containsString("scope=openid%20email%20profile")));
    }
}
