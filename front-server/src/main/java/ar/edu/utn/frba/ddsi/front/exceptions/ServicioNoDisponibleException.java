package ar.edu.utn.frba.ddsi.front.exceptions;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

public class ServicioNoDisponibleException extends RuntimeException {
    private static final String MARCA = ServicioNoDisponibleException.class.getName();

    public ServicioNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
        RequestAttributes pedido = RequestContextHolder.getRequestAttributes();
        if (pedido != null) {
            pedido.setAttribute(MARCA, Boolean.TRUE, RequestAttributes.SCOPE_REQUEST);
        }
    }

    public static boolean ocurrioEnEstePedido() {
        RequestAttributes pedido = RequestContextHolder.getRequestAttributes();
        return pedido != null && pedido.getAttribute(MARCA, RequestAttributes.SCOPE_REQUEST) != null;
    }
}
