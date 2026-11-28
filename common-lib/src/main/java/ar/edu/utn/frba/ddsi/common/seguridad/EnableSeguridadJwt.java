package ar.edu.utn.frba.ddsi.common.seguridad;

import org.springframework.context.annotation.Import;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Se pone en la clase principal del servicio. El servicio también tiene que declarar
// spring-boot-starter-security y jjwt-impl/jjwt-jackson, y la propiedad jwt.secret.
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(SeguridadJwtConfig.class)
public @interface EnableSeguridadJwt {
}
