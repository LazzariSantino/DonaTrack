package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.CategoriaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.CategoriaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.InsigniaRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.MisionDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.catalogo.MisionRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.mision.ProgresoCategoriaResponse;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaDonanteRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.CatalogoService;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.YearMonth;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CatalogoDeIncentivosTest {

    @Autowired
    private CatalogoService catalogoService;
    @Autowired
    private IncentivosService incentivosService;
    @Autowired
    private TransactionTemplate transaccion;
    @Autowired
    private CategoriaDonanteRepository categorias;
    @Autowired
    private DonanteRepository donantes;

    private Long insigniaConImagen(String nombre) {
        return catalogoService.crearInsignia(
                new InsigniaRequest(nombre, null, "/subidas/insignias/" + nombre + ".png")).id();
    }

    private InsigniaDelCatalogoResponse insignia(Long id) {
        return catalogoService.insignias().stream().filter(i -> i.id().equals(id)).findFirst().orElseThrow();
    }

    @Test
    void elCatalogoSaleEnElOrdenDeLaCadenaDeCategorias() {
        List<CategoriaDelCatalogoResponse> catalogo = catalogoService.catalogo();

        assertEquals(List.of("Colaborador", "Sostenedor", "Transformador"),
                catalogo.stream().map(CategoriaDelCatalogoResponse::nombre).toList());
        assertEquals("HABIL_DONADOR", catalogo.getFirst().misiones().getFirst().estrategia());
    }

    @Test
    void unaCategoriaNuevaSeEncadenaDespuesDeLaUltima() {
        CategoriaDelCatalogoResponse nueva = catalogoService.crearCategoria(new CategoriaRequest("Leyenda", null));

        assertEquals(4, nueva.orden());
        assertEquals("Leyenda", catalogoService.catalogo().getLast().nombre());
        assertThrows(ConflictException.class, () -> catalogoService.crearCategoria(new CategoriaRequest("leyenda", null)));
    }

    @Test
    void unaCategoriaNuevaPuedeIrAlPrincipioYLosDonantesNuevosArrancanAhi() {
        CategoriaDelCatalogoResponse inicial = catalogoService.crearCategoria(new CategoriaRequest("Inicial", 1));

        assertEquals(1, inicial.orden());
        assertEquals(List.of("Inicial", "Colaborador", "Sostenedor", "Transformador"),
                catalogoService.catalogo().stream().map(CategoriaDelCatalogoResponse::nombre).toList());
        incentivosService.registrarDonante(7301L, "Nadia");
        assertEquals("Inicial", incentivosService.getMisionesById(7301L).categoriaActual());
    }

    @Test
    void unaCategoriaNuevaPuedeIrEntreDosSinMoverAQuienYaEstaba() {
        incentivosService.registrarDonante(7302L, "Omar");

        CategoriaDelCatalogoResponse puente = catalogoService.crearCategoria(new CategoriaRequest("Puente", 2));

        assertEquals(2, puente.orden());
        assertEquals(List.of("Colaborador", "Puente", "Sostenedor", "Transformador"),
                catalogoService.catalogo().stream().map(CategoriaDelCatalogoResponse::nombre).toList());
        assertEquals("Colaborador", incentivosService.getMisionesById(7302L).categoriaActual());
        assertEquals("Puente", incentivosService.getMisionesById(7302L).proximaCategoria());
    }

    @Test
    void unaPosicionFueraDelRecorridoSeRechaza() {
        BusinessException cero = assertThrows(BusinessException.class,
                () -> catalogoService.crearCategoria(new CategoriaRequest("Fuera", 0)));
        assertEquals("Elegí una posición entre 1 y 4.", cero.getMessage());
        assertThrows(BusinessException.class, () -> catalogoService.crearCategoria(new CategoriaRequest("Fuera", 5)));
    }

    @Test
    void unaMisionNuevaSeSumaAlFinalDeSuCategoriaConSuInsignia() {
        Long sostenedor = catalogoService.catalogo().get(1).id();
        Long serie = this.insigniaConImagen("Serie");

        MisionDelCatalogoResponse creada = catalogoService.crearMision(sostenedor, new MisionRequest(
                "Entregas en serie", "Lográ 10 donaciones recibidas.", 10, "donacion_exitosa", serie));

        assertNotNull(creada.id());
        MisionDelCatalogoResponse ultima = catalogoService.catalogo().get(1).misiones().getLast();
        assertEquals("Entregas en serie", ultima.nombre());
        assertEquals("Serie", ultima.insignia());
        assertEquals("/subidas/insignias/Serie.png", ultima.imagenInsignia());
        assertTrue(ultima.activa());
    }

    @Test
    void unaMisionNuevaPuedeIrAlPrincipioSinMoverAQuienYaEstaba() {
        incentivosService.registrarDonante(7311L, "Paula");
        CategoriaDelCatalogoResponse colaborador = catalogoService.catalogo().getFirst();
        String primeraDeAntes = colaborador.misiones().getFirst().nombre();

        MisionDelCatalogoResponse creada = catalogoService.crearMision(colaborador.id(), new MisionRequest(
                "Bienvenida", "Hacé tu primera donación.", 1, "donacion_exitosa", this.insigniaConImagen("Bienvenida"), 1));

        assertEquals("Bienvenida", creada.nombre());
        assertEquals("Bienvenida", catalogoService.catalogo().getFirst().misiones().getFirst().nombre());
        assertEquals(primeraDeAntes, incentivosService.getMisionesById(7311L).enCurso().nombre());
        incentivosService.registrarDonante(7312L, "Quique");
        assertEquals("Bienvenida", incentivosService.getMisionesById(7312L).enCurso().nombre());
    }

    @Test
    void unaMisionNuevaEntreDosEsLaProximaDeQuienEstaEnLaAnterior() {
        incentivosService.registrarDonante(7313L, "Rita");
        CategoriaDelCatalogoResponse colaborador = catalogoService.catalogo().getFirst();
        int antes = colaborador.misiones().size();

        catalogoService.crearMision(colaborador.id(), new MisionRequest(
                "Puente", "Doná dos veces.", 2, "donacion_exitosa", this.insigniaConImagen("Puente"), 2));

        List<MisionDelCatalogoResponse> misiones = catalogoService.catalogo().getFirst().misiones();
        assertEquals(antes + 1, misiones.size());
        assertEquals("Puente", misiones.get(1).nombre());
        assertEquals("Puente", incentivosService.getMisionesById(7313L).pendientes().getFirst().nombre());
    }

    @Test
    void unaPosicionDeMisionFueraDeLaCategoriaSeRechaza() {
        CategoriaDelCatalogoResponse colaborador = catalogoService.catalogo().getFirst();
        int ultima = colaborador.misiones().size() + 1;
        Long insignia = this.insigniaConImagen("Fuera");

        BusinessException cero = assertThrows(BusinessException.class, () -> catalogoService.crearMision(colaborador.id(),
                new MisionRequest("Fuera", "Nada.", 1, "donacion_exitosa", insignia, 0)));
        assertEquals("Elegí una posición entre 1 y " + ultima + ".", cero.getMessage());
        assertThrows(BusinessException.class, () -> catalogoService.crearMision(colaborador.id(),
                new MisionRequest("Fuera", "Nada.", 1, "donacion_exitosa", insignia, ultima + 1)));
    }

    @Test
    void losDatosInvalidosSeRechazan() {
        Long colaborador = catalogoService.catalogo().getFirst().id();
        Long serie = this.insigniaConImagen("Serie");

        assertThrows(BusinessException.class, () -> catalogoService.crearMision(colaborador,
                new MisionRequest("Sin objetivo", "x", 0, "RACHA", serie)));
        assertThrows(BusinessException.class, () -> catalogoService.crearMision(colaborador,
                new MisionRequest("Tipo raro", "x", 3, "INVENTADA", serie)));
        assertThrows(BusinessException.class, () -> catalogoService.crearMision(colaborador,
                new MisionRequest(" ", "x", 3, "RACHA", serie)));
    }

    @Test
    void editarUnaMisionCambiaSuTextoObjetivoEInsigniaPeroNoSuTipo() {
        MisionDelCatalogoResponse primera = catalogoService.catalogo().getFirst().misiones().getFirst();
        Long empujeFuerte = this.insigniaConImagen("Empuje fuerte");

        MisionDelCatalogoResponse editada = catalogoService.editarMision(primera.id(), new MisionRequest(
                "Manos a la obra", "Registrá una donación de más de 30 bienes.", 30, null, empujeFuerte));

        assertEquals(30, editada.objetivo());
        assertEquals("Empuje fuerte", editada.insignia());
        assertThrows(BusinessException.class, () -> catalogoService.editarMision(primera.id(), new MisionRequest(
                "Manos a la obra", "x", 30, "RACHA", empujeFuerte)));
    }

    @Test
    void unaInsigniaNuevaQuedaSinAsignarYConSuImagen() {
        InsigniaDelCatalogoResponse serie = catalogoService.crearInsignia(
                new InsigniaRequest("Serie", "Por diez entregas.", "/subidas/insignias/a.png"));

        InsigniaDelCatalogoResponse listada = this.insignia(serie.id());
        assertNull(listada.misionId());
        assertEquals("/subidas/insignias/a.png", listada.imagen());
        assertEquals("Por diez entregas.", listada.descripcion());
        assertFalse(listada.ganada());
    }

    @Test
    void elNombreDeUnaInsigniaNoSePuedeRepetir() {
        this.insigniaConImagen("Serie");

        assertThrows(ConflictException.class,
                () -> catalogoService.crearInsignia(new InsigniaRequest("serie", null, null)));
        assertThrows(ConflictException.class,
                () -> catalogoService.crearInsignia(new InsigniaRequest("Empuje", null, null)));
    }

    @Test
    void unaMisionTomaUnaInsigniaLibreYNoUnaOcupada() {
        List<CategoriaDelCatalogoResponse> catalogo = catalogoService.catalogo();
        Long serie = this.insigniaConImagen("Serie");

        MisionDelCatalogoResponse creada = catalogoService.crearMision(catalogo.get(0).id(),
                new MisionRequest("Entregas en serie", "x", 10, "DONACION_EXITOSA", serie));

        assertEquals("Serie", creada.insignia());
        assertEquals(creada.id(), this.insignia(serie).misionId());
        ConflictException ocupada = assertThrows(ConflictException.class, () -> catalogoService.crearMision(
                catalogo.get(1).id(), new MisionRequest("Otra", "x", 10, "DONACION_EXITOSA", serie)));
        assertTrue(ocupada.getMessage().contains("Asignale otra a esa misión primero."));
    }

    @Test
    void unaMisionNoPuedeQuedarSinInsigniaNiTomarUnaSinImagen() {
        Long colaborador = catalogoService.catalogo().getFirst().id();
        Long sinImagen = catalogoService.crearInsignia(new InsigniaRequest("Serie", null, null)).id();

        BusinessException sinInsignia = assertThrows(BusinessException.class, () -> catalogoService.crearMision(
                colaborador, new MisionRequest("Entregas", "x", 10, "DONACION_EXITOSA", null)));
        assertEquals("Elegí la insignia que otorga la misión.", sinInsignia.getMessage());
        BusinessException faltaImagen = assertThrows(BusinessException.class, () -> catalogoService.crearMision(
                colaborador, new MisionRequest("Entregas", "x", 10, "DONACION_EXITOSA", sinImagen)));
        assertEquals("La insignia «Serie» no tiene imagen: subísela antes de asignarla.", faltaImagen.getMessage());
    }

    @Test
    void editarUnaMisionDejandoleSuMismaInsigniaSeAceptaAunqueNoTengaImagen() {
        MisionDelCatalogoResponse primera = catalogoService.catalogo().getFirst().misiones().getFirst();
        assertNull(this.insignia(primera.insigniaId()).imagen());

        MisionDelCatalogoResponse editada = assertDoesNotThrow(() -> catalogoService.editarMision(primera.id(),
                new MisionRequest(primera.nombre(), "Otra descripción", primera.objetivo(), null, primera.insigniaId())));

        assertEquals(primera.insigniaId(), editada.insigniaId());
    }

    @Test
    void soloSeBorraUnaInsigniaSinAsignarQueNadieGano() {
        MisionDelCatalogoResponse primera = catalogoService.catalogo().getFirst().misiones().getFirst();
        Long empuje = primera.insigniaId();
        assertThrows(ConflictException.class, () -> catalogoService.borrarInsignia(empuje));

        transaccion.executeWithoutResult(estado -> {
            Donante ana = new Donante(99L, "Ana", null, categorias.findCategoriasIniciales().getFirst());
            ana.completarMisionActual(YearMonth.now());
            donantes.save(ana);
        });
        catalogoService.editarMision(primera.id(), new MisionRequest(primera.nombre(), primera.descripcion(),
                primera.objetivo(), null, this.insigniaConImagen("Reemplazo")));
        assertTrue(this.insignia(empuje).ganada());
        assertThrows(ConflictException.class, () -> catalogoService.borrarInsignia(empuje));

        Long libre = this.insigniaConImagen("Libre");
        catalogoService.borrarInsignia(libre);
        assertTrue(catalogoService.insignias().stream().noneMatch(i -> i.id().equals(libre)));
    }

    @Test
    void editarUnaInsigniaSinImagenConservaLaQueTenia() {
        Long serie = catalogoService.crearInsignia(new InsigniaRequest("Serie", null, "/subidas/insignias/a.png")).id();

        catalogoService.editarInsignia(serie, new InsigniaRequest("Serie 2", null, null));

        assertEquals("/subidas/insignias/a.png", this.insignia(serie).imagen());
        assertEquals("Serie 2", this.insignia(serie).nombre());
    }

    @Test
    void quienTeniaEnCursoUnaMisionRetiradaPasaALaSiguiente() {
        incentivosService.registrarDonante(7001L, "Ana");
        CategoriaDelCatalogoResponse colaborador = catalogoService.catalogo().getFirst();
        MisionDelCatalogoResponse primera = colaborador.misiones().getFirst();

        MisionDelCatalogoResponse retirada = catalogoService.retirarMision(primera.id());

        assertFalse(retirada.activa());
        ProgresoCategoriaResponse progreso = incentivosService.getMisionesById(7001L);
        assertEquals(colaborador.misiones().get(1).nombre(), progreso.enCurso().nombre());

        catalogoService.reactivarMision(primera.id());
        assertTrue(catalogoService.catalogo().getFirst().misiones().getFirst().activa());
    }
}
