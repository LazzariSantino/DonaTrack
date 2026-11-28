package ar.edu.utn.frba.ddsi.front.views;

import java.util.ArrayList;
import java.util.List;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;

public record EntregaSeguida(DonacionResponse donacion, EntregaResponse entrega, CamionResponse camion,
                             EntidadResponse entidad) {

    public List<PuntoDelMapa> puntos() {
        List<PuntoDelMapa> puntos = new ArrayList<>();
        if (entrega.ubicacionCamion() != null && entrega.ubicacionCamion().latitud() != null) {
            puntos.add(new PuntoDelMapa("camion-" + this.clave(), PuntoDelMapa.CAMION,
                    entrega.ubicacionCamion().latitud(), entrega.ubicacionCamion().longitud(),
                    this.patente(), "Lleva " + donacion.codigo() + " a " + this.destino(), null));
        }
        if (entidad != null && entidad.tieneCoordenadas()) {
            puntos.add(new PuntoDelMapa("destino-" + this.clave(), PuntoDelMapa.DESTINO,
                    entidad.latitud(), entidad.longitud(), this.destino(), entidad.direccion(), null));
        }
        return puntos;
    }

    public String clave() {
        return String.valueOf(donacion.donacionId());
    }

    public String patente() {
        return camion == null ? "Camión" : camion.patente();
    }

    public String destino() {
        if (entidad != null && entidad.razonSocial() != null) {
            return entidad.razonSocial();
        }
        return donacion.entidadBeneficiaria() == null ? "—" : donacion.entidadBeneficiaria();
    }

    public String capacidad() {
        return camion == null ? "—" : camion.volumen() + " m³ · " + camion.carga() + " kg";
    }
}
