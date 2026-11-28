package ar.edu.utn.frba.ddsi.common.seguridad;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;

// Agrega el token de servicio a los pedidos que van a otro servicio nuestro. Solo lo hace
// cuando la URL empieza con la base indicada: un mismo RestTemplate también se usa para
// APIs externas (Twilio, el planificador de rutas) y el token no tiene que llegar a ellas.
public class TokenDeServicioInterceptor implements ClientHttpRequestInterceptor {

    private final JwtTokens jwtTokens;
    private final String urlBase;

    public TokenDeServicioInterceptor(JwtTokens jwtTokens) {
        this(jwtTokens, "");
    }

    public TokenDeServicioInterceptor(JwtTokens jwtTokens, String urlBase) {
        this.jwtTokens = jwtTokens;
        this.urlBase = urlBase;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        if (request.getURI().toString().startsWith(urlBase)) {
            request.getHeaders().setBearerAuth(jwtTokens.tokenDeServicio());
        }
        return execution.execute(request, body);
    }
}
