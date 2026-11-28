package ar.edu.utn.frba.ddsi.logistica.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.ClassUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

// Un @PreAuthorize que nombra un bean o un método que no existe no falla al arrancar: falla
// recién cuando alguien usa el endpoint, y niega el acceso a quien correspondía dejarlo pasar.
// Acá se verifica que cada "@bean.metodo(...)" de los controllers apunte a algo que existe.
@SpringBootTest
@ActiveProfiles("test")
class ExpresionesDePreAuthorizeTest {

    private static final Pattern REFERENCIA_A_BEAN = Pattern.compile("@(\\w+)\\.(\\w+)\\s*\\(");

    @Autowired
    private ApplicationContext contexto;

    @Test
    void cadaExpresionApuntaAUnBeanYUnMetodoQueExisten() {
        List<String> faltantes = new ArrayList<>();

        for (String nombreDelBean : contexto.getBeanNamesForAnnotation(org.springframework.web.bind.annotation.RestController.class)) {
            Class<?> controller = ClassUtils.getUserClass(contexto.getType(nombreDelBean));
            for (String expresion : this.expresionesDe(controller)) {
                Matcher referencia = REFERENCIA_A_BEAN.matcher(expresion);
                while (referencia.find()) {
                    String bean = referencia.group(1);
                    String metodo = referencia.group(2);
                    if (!contexto.containsBean(bean)) {
                        faltantes.add(controller.getSimpleName() + ": no existe el bean @" + bean);
                    } else if (!this.tieneMetodo(ClassUtils.getUserClass(contexto.getType(bean)), metodo)) {
                        faltantes.add(controller.getSimpleName() + ": @" + bean + " no tiene el método " + metodo);
                    }
                }
            }
        }

        assertTrue(faltantes.isEmpty(), "Expresiones de @PreAuthorize que no resuelven: " + faltantes);
    }

    private List<String> expresionesDe(Class<?> controller) {
        PreAuthorize deLaClase = controller.getAnnotation(PreAuthorize.class);
        return Stream.concat(
                        deLaClase != null ? Stream.of(deLaClase.value()) : Stream.empty(),
                        Stream.of(controller.getDeclaredMethods())
                                .map(metodo -> metodo.getAnnotation(PreAuthorize.class))
                                .filter(anotacion -> anotacion != null)
                                .map(PreAuthorize::value))
                .toList();
    }

    private boolean tieneMetodo(Class<?> tipo, String nombre) {
        for (Method metodo : tipo.getMethods()) {
            if (metodo.getName().equals(nombre)) {
                return true;
            }
        }
        return false;
    }
}
