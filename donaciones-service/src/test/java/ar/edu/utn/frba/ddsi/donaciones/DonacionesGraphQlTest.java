package ar.edu.utn.frba.ddsi.donaciones;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.common.seguridad.JwtTokens;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ar.edu.utn.frba.ddsi.common.seguridad.ClienteDeAuth;
import ar.edu.utn.frba.ddsi.common.seguridad.Roles;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Subcategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriaRepository;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// La consulta GraphQL de donaciones con la cadena de seguridad completa (filtro JWT +
// @PreAuthorize), los filtros dinámicos, la selección de campos y los límites.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DonacionesGraphQlTest {

    @MockitoBean
    private ClienteDeAuth auth;

    @BeforeEach
    void clavesDeAuth() {
        AuthDePrueba.configurar(auth);
    }

    private static final String GRAPHQL = "/donaciones-service/graphql";
    private static final String DONACIONES = """
            query($filtro: FiltroDonaciones, $tamanio: Int) {
              donaciones(filtro: $filtro, tamanio: $tamanio) {
                totalElementos totalPaginas ultima
                contenido { codigo estado categoria { nombre } entidadBeneficiaria { razonSocial } }
              }
            }""";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper json;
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
    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;
    @Autowired
    private NecesidadRepository necesidadRepository;


    private Donante ana;
    private Donante beto;

    @BeforeEach
    void cargar() {
        Subcategoria arroz = subcategoria("Alimentos", "Arroz");
        Subcategoria camperas = subcategoria("Ropa", "Camperas");
        ana = donanteRepository.save(persona("Ana", "30111222"));
        beto = donanteRepository.save(persona("Beto", "30111333"));
        EntidadBeneficiaria comedor = entidadRepository.save(new EntidadBeneficiaria(null,
                TipoEntidad.COMEDOR_COMUNITARIO, "Comedor Los Peques",
                new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"),
                new ContactoEmail("peques@example.com")));

        donacion(ana, arroz);
        donacion(ana, arroz);
        Donacion asignada = donacion(ana, camperas);
        donacion(beto, camperas);

        Necesidad abrigo = new Necesidad("Abrigo", camperas, 10, Unidad.UNIDADES, comedor);
        abrigo.agregarAsignacion(asignada);
        necesidadRepository.save(abrigo);
        asignada.asignar();
        donacionRepository.save(asignada);
    }

    @Test
    void filtraYDevuelveSoloLosCamposPedidos() throws Exception {
        consultar(DONACIONES, Map.of("filtro", Map.of("categorias", List.of("Ropa")), "tamanio", 1), Roles.ADMIN, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(2))
                .andExpect(jsonPath("$.data.donaciones.totalPaginas").value(2))
                .andExpect(jsonPath("$.data.donaciones.contenido", hasSize(1)))
                .andExpect(jsonPath("$.data.donaciones.contenido[0].categoria.nombre").value("Ropa"))
                .andExpect(jsonPath("$.data.donaciones.contenido[0]", not(hasKey("descripcion"))));
    }

    @Test
    void filtraPorVariosEstados() throws Exception {
        consultar(DONACIONES, Map.of("filtro", Map.of("estados", List.of("ASIGNACION_REALIZADA", "ENTREGADA"))),
                Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(1))
                .andExpect(jsonPath("$.data.donaciones.contenido[0].estado").value("ASIGNACION_REALIZADA"));

        consultar(DONACIONES, Map.of("filtro", Map.of("estado", "EN_DEPOSITO",
                        "estados", List.of("ASIGNACION_REALIZADA"))), Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(4));
    }

    @Test
    void filtraPorRangoDeFechasDeAlta() throws Exception {
        String hoy = java.time.LocalDate.now().toString();
        String ayer = java.time.LocalDate.now().minusDays(1).toString();

        consultar(DONACIONES, Map.of("filtro", Map.of("altaDesde", hoy, "altaHasta", hoy)), Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(4));

        consultar(DONACIONES, Map.of("filtro", Map.of("altaHasta", ayer)), Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(0));

        consultar(DONACIONES, Map.of("filtro", Map.of("altaDesde", hoy, "estados", List.of("ASIGNACION_REALIZADA"))),
                Roles.ADMIN, null)
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(1));
    }

    @Test
    void rechazaFechasInvalidasOInvertidas() throws Exception {
        consultar(DONACIONES, Map.of("filtro", Map.of("altaDesde", "20/11/2026")), Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors[0].extensions.classification").value("BAD_REQUEST"));

        consultar(DONACIONES, Map.of("filtro", Map.of("altaDesde", "2026-11-30", "altaHasta", "2026-11-01")),
                Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors[0].extensions.classification").value("BAD_REQUEST"));
    }

    // La misma consulta que usa el inventario del admin en front-server (DonacionDelInventario).
    @Test
    void laConsultaDelInventarioDelFrontEsValida() throws Exception {
        String inventario = """
                query Inventario($filtro: FiltroDonaciones, $pagina: Int, $tamanio: Int) {
                  donaciones(filtro: $filtro, pagina: $pagina, tamanio: $tamanio) {
                    pagina tamanio totalElementos totalPaginas primera ultima
                    contenido {
                      id descripcion estado fechaVencimiento fechaDeAlta
                      categoria { nombre }
                      subcategoria { nombre }
                      bienes { descripcion cantidad unidad }
                    }
                  }
                }""";
        consultar(inventario, Map.of("filtro", Map.of("estado", "EN_DEPOSITO"), "pagina", 0, "tamanio", 20),
                Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(3))
                .andExpect(jsonPath("$.data.donaciones.contenido[0].bienes[0].unidad").value("UNIDADES"));
    }

    @Test
    void laEntidadBeneficiariaSeResuelveSoloParaLasAsignadas() throws Exception {
        consultar(DONACIONES, Map.of("filtro", Map.of("estado", "ASIGNACION_REALIZADA")), Roles.ADMIN, null)
                .andExpect(jsonPath("$.data.donaciones.contenido", hasSize(1)))
                .andExpect(jsonPath("$.data.donaciones.contenido[0].entidadBeneficiaria.razonSocial")
                        .value("Comedor Los Peques"));

        consultar(DONACIONES, Map.of("filtro", Map.of("asignada", false)), Roles.ADMIN, null)
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(3))
                .andExpect(jsonPath("$.data.donaciones.contenido[0].entidadBeneficiaria").isEmpty());
    }

    @Test
    void unDonanteSoloConsultaSusDonaciones() throws Exception {
        consultar(DONACIONES, Map.of("filtro", Map.of("donanteId", ana.getId())), Roles.DONANTE, ana.getId())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donaciones.totalElementos").value(3));

        consultar(DONACIONES, Map.of("filtro", Map.of("donanteId", beto.getId())), Roles.DONANTE, ana.getId())
                .andExpect(jsonPath("$.errors[0].extensions.classification").value("FORBIDDEN"))
                .andExpect(jsonPath("$.data").doesNotExist());

        consultar(DONACIONES, Map.of(), Roles.DONANTE, ana.getId())
                .andExpect(jsonPath("$.errors[0].extensions.classification").value("FORBIDDEN"));
    }

    @Test
    void ordenaPorVencimientoConLasQueNoVencenAlFinal() throws Exception {
        Donacion vence = donacionRepository.save(new Donacion(beto, "Leche", subcategoria("Lácteos", "Leche"),
                List.of(new BienDonado(bienRepository.save(new Bien("Leche", subcategoria("Bebidas", "Leche larga"))),
                        2, Unidad.LITROS, EstadoBien.NUEVO, null, null)),
                java.time.LocalDate.now().plusDays(2), EstadoBien.NUEVO));

        consultar("{ donaciones(orden: VENCEN_ANTES) { contenido { codigo fechaVencimiento } } }", Map.of(), Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donaciones.contenido[0].codigo").value("DON-" + vence.getId()));
    }

    @Test
    void rechazaPaginasDeMasDeCien() throws Exception {
        consultar(DONACIONES, Map.of("tamanio", 101), Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors[0].extensions.classification").value("BAD_REQUEST"));
    }

    @Test
    void rechazaConsultasDemasiadoCaras() throws Exception {
        // Cada alias repite la consulta entera: 60 x 4 campos supera el máximo de 200.
        StringBuilder cara = new StringBuilder("{");
        for (int i = 0; i < 60; i++) {
            cara.append(" d").append(i).append(": donaciones { contenido { codigo estado } }");
        }
        consultar(cara.append(" }").toString(), Map.of(), Roles.ADMIN, null)
                .andExpect(jsonPath("$.errors[0].message").value(org.hamcrest.Matchers.containsString("complexity")))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void sinTokenNoSePuedeConsultar() throws Exception {
        mockMvc.perform(post(GRAPHQL).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("query", "{ donaciones { totalElementos } }"))))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions consultar(String query, Map<String, Object> variables, String rol, Long personaId)
            throws Exception {
        MockHttpServletRequestBuilder pedido = post(GRAPHQL).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("query", query, "variables", variables)));
        return mockMvc.perform(conToken(pedido, rol, personaId));
    }

    private MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder pedido, String rol, Long personaId) {
        var token = Jwts.builder()
                .subject("usuario-de-prueba")
                .issuer(JwtTokens.EMISOR_AUTH)
                .claim(JwtTokens.CLAIM_TIPO, JwtTokens.TIPO_ACCESS)
                .claim(JwtTokens.CLAIM_ROL, rol)
                .expiration(Date.from(Instant.now().plusSeconds(60)));
        if (personaId != null) {
            token.claim(JwtTokens.CLAIM_PERSONA_ID, personaId);
        }
        return pedido.header("Authorization", "Bearer " + AuthDePrueba.firmar(token));
    }

    private Subcategoria subcategoria(String categoria, String nombre) {
        return subcategoriaRepository.save(new Subcategoria(nombre, categoriaRepository.save(new Categoria(categoria))));
    }

    private static PersonaHumana persona(String nombre, String dni) {
        return new PersonaHumana(nombre, "Pérez", null, new Documento(TipoDocumento.DNI, dni), null, null,
                new ContactoEmail(nombre.toLowerCase() + "@example.com"));
    }

    private Donacion donacion(Donante donante, Subcategoria subcategoria) {
        Bien bien = bienRepository.save(new Bien("Bien de " + subcategoria.getNombre(), subcategoria));
        return donacionRepository.save(new Donacion(donante, "Donación de " + subcategoria.getNombre(), subcategoria,
                List.of(new BienDonado(bien, 5, Unidad.UNIDADES, EstadoBien.NUEVO, null, null)), null, EstadoBien.NUEVO));
    }
}
