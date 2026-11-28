package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import org.springframework.data.domain.Sort;

// Los órdenes que admite la consulta GraphQL. Son cerrados a propósito: ordenar por
// cualquier campo expondría el modelo interno y permitiría consultas costosas.
public enum OrdenDonaciones {
    MAS_NUEVAS(Sort.by(Sort.Direction.DESC, "id")),
    MAS_VIEJAS(Sort.by(Sort.Direction.ASC, "id")),
    VENCEN_ANTES(Sort.by(Sort.Order.asc("fechaVencimiento").nullsLast(), Sort.Order.asc("id")));

    private final Sort orden;

    OrdenDonaciones(Sort orden) {
        this.orden = orden;
    }

    public Sort orden() {
        return orden;
    }
}
