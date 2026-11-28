package ar.edu.utn.frba.ddsi.donaciones;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuth;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.ResponsableDelCambio;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ResponsableDeCadaCambioTest {

    private static final String DONACIONES = "/donaciones-service/donaciones";

    @MockitoBean
    private ClienteDeAuth auth;
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private DonacionRepository donacionRepository;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private CategoriaRepository categoriaRepository;
    @Autowired
    private SubcategoriaRepository subcategoriaRepository;
    @Autowired
    private BienRepository bienRepository;

    private Donante donante;
    private Donacion donacion;

    @BeforeEach
    void cargar() {
        AuthDePrueba.configurar(auth);
        Subcategoria camperas = subcategoriaRepository.save(
                new Subcategoria("Camperas", categoriaRepository.save(new Categoria("Ropa"))));
        donante = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30222888"), null, null, new ContactoEmail("ana.responsable@example.com")));
        Bien campera = bienRepository.save(new Bien("Campera de abrigo", camperas));
        donacion = donacionRepository.save(new Donacion(donante, "Camperas", camperas,
                List.of(new BienDonado(campera, 5, Unidad.UNIDADES, EstadoBien.NUEVO, null, null)), null, EstadoBien.NUEVO));
    }

    @Test
    void unCambioHechoFueraDeUnPedidoQuedaComoDelSistema() {
        assertNull(donacion.getEstadoActual().responsable());
        assertEquals(ResponsableDelCambio.ROL_SISTEMA, donacion.getEstadoActual().rolDelResponsable());
    }

    @Test
    void elCambioQuedaConElUsuarioQueLoPidioYSoloElAdminVeSuNombre() throws Exception {
        mockMvc.perform(conToken(post(DONACIONES + "/marcar-vencida/" + donacion.getId()), "admin.prueba", Roles.ADMIN, null))
                .andExpect(status().isOk());

        mockMvc.perform(conToken(get(DONACIONES + "/historial/" + donacion.getId()), "admin.prueba", Roles.ADMIN, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].estado").value("VENCIDA"))
                .andExpect(jsonPath("$[1].responsable").value("admin.prueba"))
                .andExpect(jsonPath("$[1].rolDelResponsable").value(Roles.ADMIN))
                .andExpect(jsonPath("$[0].rolDelResponsable").value(ResponsableDelCambio.ROL_SISTEMA));

        mockMvc.perform(conToken(get(DONACIONES + "/historial/" + donacion.getId()), "ana", Roles.DONANTE, donante.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].responsable").value(nullValue()))
                .andExpect(jsonPath("$[1].rolDelResponsable").value(Roles.ADMIN));
    }

    private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder pedido, String usuario, String rol, Long personaId) {
        var token = Jwts.builder()
                .subject(usuario)
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, rol)
                .expiration(Date.from(Instant.now().plusSeconds(60)));
        if (personaId != null) {
            token.claim(JwtTokens.CLAIM_PERSONA_ID, personaId);
        }
        return pedido.header("Authorization", "Bearer " + AuthDePrueba.firmar(token));
    }
}
