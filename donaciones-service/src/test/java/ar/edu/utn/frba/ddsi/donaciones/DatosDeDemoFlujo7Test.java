package ar.edu.utn.frba.ddsi.donaciones;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidades.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.NecesidadService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

// Corre docker/demo/flujo7-cobertura.sql contra el esquema real y comprueba lo que va a ver la
// entidad en sus necesidades. Como el de Flujo 4, no va en una transacción: el seed hace DDL.
@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DatosDeDemoFlujo7Test {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;
    @Autowired
    private NecesidadRepository necesidadRepository;
    @Autowired
    private NecesidadService necesidadService;

    @MockitoBean
    private DonacionesEventPublisher eventos;

    @Test
    void elSeedDejaUnaParcialUnaSatisfechaYUnaRecurrenteQueVuelveAPedir() throws Exception {
        Donante ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30777888"), null, null, new ContactoEmail("ana.f7@example.com")));
        EntidadBeneficiaria comedor = entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO,
                "Comedor Escobar Sonrisas", new Direccion("Mitre", 100, null, null, "Escobar", "Buenos Aires", "1625"),
                new ContactoEmail("sonrisas.f7@example.com")));
        Map<String, Long> ids = Map.of("entidad", comedor.getId(), "donante", ana.getId());

        DatosDeDemo.correr(jdbc, "flujo7-cobertura.sql", ids);
        DatosDeDemo.correr(jdbc, "flujo7-cobertura.sql", ids); // se puede correr dos veces

        NecesidadResponse sillas = necesidad(comedor, "Sillas para el comedor");
        assertEquals("PARCIALMENTE_CUBIERTA", sillas.estado());
        assertEquals(6, sillas.cantidadRecibida());
        assertEquals(24, sillas.cantidadPendiente());
        assertEquals(24, sillas.cantidadPorAsignar());
        assertEquals(20, sillas.porcentajeCobertura());

        NecesidadResponse mesas = necesidad(comedor, "Mesas para el comedor");
        assertEquals("SATISFECHA", mesas.estado());
        assertEquals(0, mesas.cantidadPendiente());
        assertFalse(necesidadRepository.findById(mesas.id()).orElseThrow().admiteAsignaciones());

        NecesidadResponse fideos = necesidad(comedor, "Fideos secos para el comedor");
        assertEquals("RECURRENTE", fideos.tipoNecesidad());
        assertEquals("ABIERTA", fideos.estado());
        assertEquals(0, fideos.cantidadRecibida());
        assertEquals(100, fideos.cantidadPendiente());
        assertEquals(100, fideos.cantidadRecibidaPeriodoAnterior());
        assertNull(mesas.cantidadRecibidaPeriodoAnterior());

        assertEquals(3, jdbc.queryForObject("select count(*) from donacion where donante_id = ?", Integer.class, ana.getId()));
    }

    private NecesidadResponse necesidad(EntidadBeneficiaria entidad, String descripcion) {
        Long id = jdbc.queryForObject("select id from necesidad where entidad_id = ? and fecha_baja is null and descripcion = ?",
                Long.class, entidad.getId(), descripcion);
        return necesidadService.findById(id);
    }
}
