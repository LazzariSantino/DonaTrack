package ar.edu.utn.frba.ddsi.donaciones;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.DonacionAsignadaRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.NecesidadRankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.matchmaking.RankingIndividualResponse;
import ar.edu.utn.frba.ddsi.donaciones.events.DonacionesEventPublisher;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Documento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes.PersonaHumana;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import ar.edu.utn.frba.ddsi.donaciones.services.MatchmakingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Corre docker/demo/flujo4-matchmaking.sql contra el esquema real y comprueba que deja la demo armada.
// El seed hace DDL (una tabla auxiliar), así que no puede ir dentro de la transacción del test:
// lo que deja se descarta al cerrar el contexto.
@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class DatosDeDemoFlujo4Test {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private DonanteRepository donanteRepository;
    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;
    @Autowired
    private DonacionRepository donacionRepository;
    @Autowired
    private MatchmakingService matchmakingService;
    @Autowired
    private EntidadBeneficiariaService entidadService;

    @MockitoBean
    private DonacionesEventPublisher eventos;

    @Test
    void elSeedDejaDosDonacionesEnDepositoQueElRankingMandaALasNecesidadesDeSillas() throws Exception {
        Donante ana = donanteRepository.save(new PersonaHumana("Ana", "Suárez", null,
                new Documento(TipoDocumento.DNI, "30444555"), null, null, new ContactoEmail("ana.f4@example.com")));
        EntidadBeneficiaria comedor = entidad("Comedor Los Peques", "peques.f4@example.com");
        EntidadBeneficiaria escuela = entidad("Escuela N° 10", "escuela.f4@example.com");
        Map<String, Long> ids = Map.of("entidad_a", comedor.getId(), "entidad_b", escuela.getId(), "donante", ana.getId());

        DatosDeDemo.correr(jdbc, "flujo4-matchmaking.sql", ids);
        DatosDeDemo.correr(jdbc, "flujo4-matchmaking.sql", ids); // se puede correr dos veces

        List<Long> enDeposito = jdbc.queryForList("""
                select d.id from donacion d
                 where d.donante_id = ? order by d.id""", Long.class, ana.getId());
        assertEquals(2, enDeposito.size());
        enDeposito.forEach(id -> assertTrue(donacionRepository.findById(id).orElseThrow().estaEn(EstadoDonacion.EN_DEPOSITO)));
        Long necesidadDelComedor = jdbc.queryForObject(
                "select id from necesidad where entidad_id = ? and fecha_baja is null and descripcion = 'Sillas de madera para el comedor'",
                Long.class, comedor.getId());

        Long sillasDeMadera = enDeposito.getFirst();
        List<RankingIndividualResponse> rankings = matchmakingService.calcularRanking(sillasDeMadera).rankingsIndividuales();
        assertEquals(2, rankings.size());
        rankings.forEach(ranking -> assertEquals(2, ranking.posiciones().size()));
        RankingIndividualResponse semantico = rankings.stream().filter(r -> r.algoritmoId() == 1L).findFirst().orElseThrow();
        assertEquals(necesidadDelComedor, semantico.posiciones().stream()
                .map(NecesidadRankingResponse::idNecesidad).findFirst().orElseThrow());

        entidadService.asignarDonacion(new DonacionAsignadaRequest(necesidadDelComedor, sillasDeMadera));
        assertTrue(donacionRepository.findById(sillasDeMadera).orElseThrow().estaEn(EstadoDonacion.ASIGNACION_REALIZADA));

        DatosDeDemo.correr(jdbc, "flujo4-matchmaking.sql", ids); // después de asignar también se rearma
        assertEquals(2, jdbc.queryForObject("select count(*) from donacion where donante_id = ?", Integer.class, ana.getId()));
    }

    private EntidadBeneficiaria entidad(String razonSocial, String email) {
        return entidadRepository.save(new EntidadBeneficiaria(null, TipoEntidad.COMEDOR_COMUNITARIO, razonSocial,
                new Direccion("Mitre", 100, null, null, "CABA", "CABA", "1000"), new ContactoEmail(email)));
    }
}
