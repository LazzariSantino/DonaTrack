package ar.edu.utn.frba.ddsi.front.config;

import ar.edu.utn.frba.ddsi.front.services.DepositoLocal;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@ConditionalOnProperty(name = "donatrack.fotos.deposito", havingValue = "local", matchIfMissing = true)
public class SubidasConfig implements WebMvcConfigurer {
    private final DepositoLocal depositoLocal;

    public SubidasConfig(DepositoLocal depositoLocal) {
        this.depositoLocal = depositoLocal;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/subidas/**")
                .addResourceLocations(depositoLocal.directorio().toUri().toString());
    }
}
