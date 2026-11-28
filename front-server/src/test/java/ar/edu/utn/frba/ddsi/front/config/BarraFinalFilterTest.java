package ar.edu.utn.frba.ddsi.front.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class BarraFinalFilterTest {

    private final BarraFinalFilter filtro = new BarraFinalFilter();

    @Test
    void laBarraFinalRedirigeALaDireccionSinBarra() throws Exception {
        MockHttpServletResponse respuesta = this.pedir("GET", "/perfil/", null);

        assertEquals(308, respuesta.getStatus());
        assertEquals("/perfil", respuesta.getHeader("Location"));
    }

    @Test
    void laRaizNoSeToca() throws Exception {
        MockFilterChain cadena = new MockFilterChain();
        this.filtro.doFilter(new MockHttpServletRequest("GET", "/"), new MockHttpServletResponse(), cadena);

        assertNotNull(cadena.getRequest());
    }

    @Test
    void laConsultaSobreviveALaRedireccion() throws Exception {
        MockHttpServletResponse respuesta = this.pedir("GET", "/mis-donaciones/", "estado=ENTREGADA&categoria=Alimentos");

        assertEquals("/mis-donaciones?estado=ENTREGADA&categoria=Alimentos", respuesta.getHeader("Location"));
    }

    @Test
    void unPostConBarraTambienSeRedirigeConservandoElMetodo() throws Exception {
        assertEquals(308, this.pedir("POST", "/registro/", null).getStatus());
    }

    @Test
    void unaRutaQueEmpiezaConDosBarrasNoSeRedirige() throws Exception {
        MockHttpServletResponse respuesta = this.pedir("GET", "//otro-sitio.com/", null);

        assertNull(respuesta.getHeader("Location"));
    }

    private MockHttpServletResponse pedir(String metodo, String ruta, String consulta) throws Exception {
        MockHttpServletRequest pedido = new MockHttpServletRequest(metodo, ruta);
        pedido.setQueryString(consulta);
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        this.filtro.doFilter(pedido, respuesta, new MockFilterChain());
        return respuesta;
    }
}
