package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.ResponsableDelCambio;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class MatchmakingAsyncConfig {

    @Bean(name = "matchmakingTaskExecutor")
    public Executor matchmakingTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(12);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("matchmaking-");
        executor.setTaskDecorator(ResponsableDelCambio::propagado);
        executor.initialize();
        return executor;
    }
}
