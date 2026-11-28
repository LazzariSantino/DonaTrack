package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.DestinoResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.RutaResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record ParadaDelChofer(int orden, DestinoResponse destino, String entidad, PuntoDelMapa punto,
                               boolean proxima) {

    public static List<ParadaDelChofer> de(RutaResponse ruta, Map<Long, EntidadResponse> entidades) {
        List<ParadaDelChofer> paradas = new ArrayList<>();
        if (ruta == null) {
            return paradas;
        }
        List<DestinoResponse> destinos = ruta.destinos();
        boolean hayProxima = false;
        for (int i = 0; i < destinos.size(); i++) {
            DestinoResponse destino = destinos.get(i);
            EntidadResponse entidad = destino.entrega() == null ? null
                    : entidades.get(destino.entrega().entidadBeneficiariaId());
            boolean proxima = !hayProxima && !resuelta(destino);
            hayProxima |= proxima;
            String nombre = entidad == null ? "Entidad sin nombre" : entidad.razonSocial();
            paradas.add(new ParadaDelChofer(i + 1, destino, nombre, puntoDe(i + 1, nombre, destino, entidad), proxima));
        }
        return paradas;
    }

    private static PuntoDelMapa puntoDe(int orden, String nombre, DestinoResponse destino, EntidadResponse entidad) {
        String direccion = destino.direccion() == null ? null : destino.direccion().enUnaLinea();
        if (destino.direccion() != null && destino.direccion().latitud() != null) {
            return new PuntoDelMapa("parada-" + orden, PuntoDelMapa.DESTINO, destino.direccion().latitud(),
                    destino.direccion().longitud(), orden + ". " + nombre, direccion, null);
        }
        if (entidad == null || !entidad.tieneCoordenadas()) {
            return null;
        }
        return new PuntoDelMapa("parada-" + orden, PuntoDelMapa.DESTINO, entidad.latitud(), entidad.longitud(),
                orden + ". " + nombre, entidad.direccion(), null);
    }

    public EntregaResponse entrega() {
        return destino.entrega();
    }

    public boolean resuelta() {
        return resuelta(destino);
    }

    private static boolean resuelta(DestinoResponse destino) {
        EntregaResponse entrega = destino.entrega();
        return entrega != null && ("ENTREGADA".equals(entrega.estado()) || "NO_RECIBIDA".equals(entrega.estado()));
    }

    public boolean sePuedeMarcarFallida() {
        return destino.entrega() != null && !this.resuelta();
    }
}
