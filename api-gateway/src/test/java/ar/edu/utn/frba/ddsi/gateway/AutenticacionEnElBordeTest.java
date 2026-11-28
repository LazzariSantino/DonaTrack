package ar.edu.utn.frba.ddsi.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false")
@AutoConfigureWebTestClient
class AutenticacionEnElBordeTest {

    @Autowired
    private WebTestClient cliente;

    @MockitoBean
    private ReactiveJwtDecoder decodificador;

    @Test
    void sinTokenElGatewayRespondeUnauthorizedSinLlegarAlServicio() {
        cliente.get().uri("/donaciones-service/donantes")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.error").isEqualTo("unauthorized");
    }

    @Test
    void conUnTokenInvalidoOVencidoElGatewayRespondeUnauthorized() {
        when(decodificador.decode(anyString())).thenReturn(Mono.error(new BadJwtException("Jwt expired")));

        cliente.get().uri("/donaciones-service/necesidades/ranking/1")
                .header("Authorization", "Bearer un.token.vencido")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void elLoginNoPideTokenYSeReenviaAAuth() {
        cliente.post().uri("/auth-service/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{}")
                .exchange()
                .expectStatus().value(estado -> assertThat(estado).isNotEqualTo(401));
    }

    @Test
    void lasClavesPublicasDeAuthNoPidenToken() {
        cliente.get().uri("/auth-service/.well-known/jwks.json")
                .exchange()
                .expectStatus().value(estado -> assertThat(estado).isNotEqualTo(401));
    }
}
