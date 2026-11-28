package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaginadorTest {

    @BeforeEach
    void pedidoConFiltros() {
        MockHttpServletRequest pedido = new MockHttpServletRequest("GET", "/admin/inventario");
        pedido.setQueryString("estado=EN_DEPOSITO&categoria=Alimentos&pagina=5");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(pedido));
    }

    @AfterEach
    void limpiar() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void losEnlacesConservanLosFiltrosYCambianSoloLaPagina() {
        Paginador paginador = Paginador.de(pagina(4, 10, 200));

        assertEquals(5, paginador.actual());
        assertEquals("/admin/inventario?estado=EN_DEPOSITO&categoria=Alimentos&pagina=4", paginador.anterior());
        assertEquals("/admin/inventario?estado=EN_DEPOSITO&categoria=Alimentos&pagina=6", paginador.siguiente());
        assertEquals(41, paginador.desde());
        assertEquals(50, paginador.hasta());
    }

    @Test
    void muestraLaPrimeraLaUltimaYLasVecinasConSaltosEnElMedio() {
        List<String> numeros = Paginador.de(pagina(4, 10, 200)).enlaces().stream()
                .map(e -> e.esSalto() ? "…" : String.valueOf(e.numero()))
                .toList();

        assertEquals(List.of("1", "…", "3", "4", "5", "6", "7", "…", "20"), numeros);
    }

    @Test
    void conUnaSolaPaginaNoHayPaginador() {
        Paginador paginador = Paginador.de(pagina(0, 20, 7));

        assertFalse(paginador.hayVarias());
        assertNull(paginador.anterior());
        assertNull(paginador.siguiente());
    }

    @Test
    void laPaginaDeLaUrlEmpiezaEnUno() {
        assertEquals(0, Paginador.indiceDe(1));
        assertEquals(0, Paginador.indiceDe(0));
        assertEquals(2, Paginador.indiceDe(3));
        assertTrue(Paginador.de(pagina(0, 20, 0)).enlaces().getFirst().esActual());
    }

    private static Pagina<String> pagina(int numero, int tamanio, long total) {
        int enEstaPagina = (int) Math.max(0, Math.min(tamanio, total - (long) numero * tamanio));
        return Pagina.de(Collections.nCopies(enEstaPagina, "x"), numero, tamanio, total);
    }
}
