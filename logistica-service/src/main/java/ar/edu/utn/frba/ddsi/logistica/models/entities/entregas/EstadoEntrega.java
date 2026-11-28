package ar.edu.utn.frba.ddsi.logistica.models.entities.entregas;

public enum EstadoEntrega {
    EN_TRASLADO,
    ENTREGADA,
    NO_RECIBIDA,
    PENDIENTE,
    CANCELADA,
    // Administración revisó una entrega NO_RECIBIDA y mandó lo que traía de vuelta al depósito.
    DEVUELTA_A_DEPOSITO
}
