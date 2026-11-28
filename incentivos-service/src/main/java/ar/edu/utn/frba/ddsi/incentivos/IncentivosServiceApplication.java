package ar.edu.utn.frba.ddsi.incentivos;

import ar.edu.utn.frba.ddsi.common.seguridad.EnableSeguridadJwt;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableSeguridadJwt
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableAsync
@EnableScheduling
public class IncentivosServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(IncentivosServiceApplication.class, args);
    }
}