package ar.edu.utn.frba.ddsi.front.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

import java.io.IOException;

@Component
public class EntradaSinSesion implements AuthenticationEntryPoint {

    private final ObjectProvider<HandlerMapping> rutasDeLosControllers;

    public EntradaSinSesion(@Qualifier("requestMappingHandlerMapping")
                            ObjectProvider<HandlerMapping> rutasDeLosControllers) {
        this.rutasDeLosControllers = rutasDeLosControllers;
    }

    @Override
    public void commence(HttpServletRequest pedido, HttpServletResponse respuesta,
                         AuthenticationException motivo) throws IOException {
        if (this.existe(pedido)) {
            respuesta.sendRedirect("/login?unauthorized");
        } else {
            respuesta.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private boolean existe(HttpServletRequest pedido) {
        Object rutaAnalizada = pedido.getAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE);
        ServletRequestPathUtils.parseAndCache(pedido);
        try {
            return this.rutasDeLosControllers.getObject().getHandler(pedido) != null;
        } catch (Exception e) {
            return true;
        } finally {
            if (rutaAnalizada == null) {
                ServletRequestPathUtils.clearParsedRequestPath(pedido);
            } else {
                pedido.setAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE, rutaAnalizada);
            }
        }
    }
}
