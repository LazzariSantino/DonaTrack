package ar.edu.utn.frba.ddsi.front.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

@Configuration
@ConditionalOnExpression("!'${donatrack.sso.google.client-id:}'.isBlank()")
public class IngresoConGoogleConfig {

    @Bean
    public ClientRegistrationRepository registrosDeClientesOAuth(
            @Value("${donatrack.sso.google.client-id}") String clientId,
            @Value("${donatrack.sso.google.client-secret:}") String clientSecret) {
        return new InMemoryClientRegistrationRepository(CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(clientId.trim())
                .clientSecret(clientSecret.trim())
                .scope("openid", "email", "profile")
                .build());
    }
}
