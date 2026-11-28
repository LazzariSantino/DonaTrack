package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.ResumenDeEntidades;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;

import java.util.List;

public record ListadoDeEntidades(List<EntidadResponse> coincidentes, long total, long coincidencias,
                                 ResumenDeEntidades resumen, Paginador paginador, String buscar, String tipo,
                                 String puntosDelMapa) {

    public static final int TAMANIO = 12;

    public static ListadoDeEntidades de(Pagina<EntidadResponse> pagina, ResumenDeEntidades resumen,
                                        String buscar, String tipo) {
        List<PuntoDelMapa> puntos = pagina.contenido().stream()
                .filter(EntidadResponse::tieneCoordenadas)
                .map(e -> new PuntoDelMapa("entidad-" + e.id(), PuntoDelMapa.ENTIDAD, e.latitud(), e.longitud(),
                        e.razonSocial(), e.tipoLegible() + " · " + e.direccion(), null))
                .toList();
        return new ListadoDeEntidades(pagina.contenido(), resumen.total(), pagina.totalElementos(), resumen,
                Paginador.de(pagina), buscar, tipo, MapaSerializado.json(puntos));
    }

    public static ListadoDeEntidades pedir(DonacionesApiService api, String buscar, String tipo, int pagina) {
        try {
            return de(api.entidadesPublicas(buscar, tipo, Paginador.indiceDe(pagina), TAMANIO),
                    api.resumenDeEntidadesPublicas(buscar), buscar, tipo);
        } catch (RuntimeException e) {
            return de(Pagina.vacia(TAMANIO), ResumenDeEntidades.VACIO, buscar, tipo);
        }
    }

    public long cuantasDe(String codigoDeTipo) {
        return resumen.de(codigoDeTipo);
    }

    public boolean sinTipo() {
        return tipo == null || tipo.isBlank();
    }
}
