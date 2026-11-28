package ar.edu.utn.frba.ddsi.front.controllers;

import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.front.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.front.services.DonacionesApiService;
import ar.edu.utn.frba.ddsi.front.services.DestacadosDeLaPortada;
import ar.edu.utn.frba.ddsi.front.services.EntregasDelMapa;
import ar.edu.utn.frba.ddsi.front.services.LogisticaApiService;
import ar.edu.utn.frba.ddsi.front.views.EstadoEnVivo;
import ar.edu.utn.frba.ddsi.front.views.Opcion;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ResponseBody;
import ar.edu.utn.frba.ddsi.front.views.ListadoDeEntidades;
import ar.edu.utn.frba.ddsi.front.views.MapaSerializado;
import ar.edu.utn.frba.ddsi.front.views.PinDelMapa;
import ar.edu.utn.frba.ddsi.front.views.PuntoDelMapa;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Controller
public class PublicoController {
    private static final int ENTREGAS_POR_FICHA = 20;

    private final DonacionesApiService donacionesApi;
    private final LogisticaApiService logisticaApi;
    private final DestacadosDeLaPortada destacados;
    private final EntregasDelMapa entregasDelMapa;

    public PublicoController(DonacionesApiService donacionesApi, LogisticaApiService logisticaApi,
                             DestacadosDeLaPortada destacados, EntregasDelMapa entregasDelMapa) {
        this.donacionesApi = donacionesApi;
        this.logisticaApi = logisticaApi;
        this.destacados = destacados;
        this.entregasDelMapa = entregasDelMapa;
    }

    @GetMapping("/mapa")
    public String mapa(@RequestParam(required = false) Long entidad,
                       @RequestParam(required = false) String tipo,
                       @RequestParam(required = false) LocalDate desde,
                       @RequestParam(required = false) LocalDate hasta,
                       Model model) {
        EntregasDelMapa.Datos datos = entregasDelMapa.datos();
        List<DonacionResponse> entregadas = filtrar(datos.entregadas(), entidad, tipo, desde, hasta);
        List<EntidadResponse> entidades = datos.entidades();
        model.addAttribute("titulo", "Mapa de donaciones — DonaTrack");
        model.addAttribute("entidades", entidades);
        model.addAttribute("cuantasEntregadas", entregadas.size());
        Map<EntidadResponse, List<PinDelMapa>> grupos = PinDelMapa.porEntidad(entregadas, entidades, Map.of());
        model.addAttribute("puntosDelMapa", MapaSerializado.json(grupos.entrySet().stream()
                .map(g -> new PuntoDelMapa(PinDelMapa.idDelPunto(g.getKey()), PuntoDelMapa.ENTIDAD,
                        g.getKey().latitud(), g.getKey().longitud(), g.getKey().razonSocial(),
                        g.getValue().size() == 1 ? "1 donación recibida" : g.getValue().size() + " donaciones recibidas",
                        "/entidades"))
                .toList()));
        model.addAttribute("etiquetaDelMapa", "Mapa de la Ciudad de Buenos Aires con las entidades que recibieron donaciones");
        model.addAttribute("entregasDelUltimoMes", entregadas.stream()
                .filter(d -> d.fechaUltimoEstado() != null
                        && d.fechaUltimoEstado().toLocalDate().isAfter(LocalDate.now().minusMonths(1)))
                .count());
        model.addAttribute("categorias", this.categoriasDe(datos.entregadas()));
        model.addAttribute("filtrosDelDetalle", UriComponentsBuilder.newInstance()
                .queryParamIfPresent("tipo", Optional.ofNullable(tipo).filter(t -> !t.isBlank()))
                .queryParamIfPresent("desde", Optional.ofNullable(desde))
                .queryParamIfPresent("hasta", Optional.ofNullable(hasta))
                .build().encode().getQuery());
        model.addAttribute("entidadElegida", entidad);
        model.addAttribute("tipoElegido", tipo);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "mapa";
    }

    // Lo que se ve al tocar un punto del mapa: lo pide js/publico.js recién entonces, así la página
    // del mapa no trae la ficha de cada donación entregada.
    @GetMapping("/mapa/entidades/{id}")
    public String detalleDelMapa(@PathVariable Long id,
                                 @RequestParam(required = false) String tipo,
                                 @RequestParam(required = false) LocalDate desde,
                                 @RequestParam(required = false) LocalDate hasta,
                                 Model model) {
        EntregasDelMapa.Datos datos = entregasDelMapa.datos();
        List<DonacionResponse> deLaEntidad = filtrar(datos.entregadas(), id, tipo, desde, hasta).stream()
                .sorted(Comparator.comparing(DonacionResponse::fechaUltimoEstado,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        List<PinDelMapa> pines = PinDelMapa.porEntidad(deLaEntidad.stream().limit(ENTREGAS_POR_FICHA).toList(),
                        datos.entidades(), destacados.fotosPorDonacion())
                .values().stream().findFirst().orElse(List.of());
        model.addAttribute("pines", pines);
        model.addAttribute("restantes", Math.max(0, deLaEntidad.size() - pines.size()));
        return "mapa :: detalleDeEntidad";
    }

    private static List<DonacionResponse> filtrar(List<DonacionResponse> donaciones, Long entidad, String tipo,
                                                  LocalDate desde, LocalDate hasta) {
        return donaciones.stream()
                .filter(d -> entidad == null || entidad.equals(d.entidadBeneficiariaId()))
                .filter(d -> tipo == null || tipo.isBlank() || tipo.equals(d.categoria()))
                .filter(d -> desde == null || d.fechaUltimoEstado() == null
                        || !d.fechaUltimoEstado().toLocalDate().isBefore(desde))
                .filter(d -> hasta == null || d.fechaUltimoEstado() == null
                        || !d.fechaUltimoEstado().toLocalDate().isAfter(hasta))
                .toList();
    }

    @GetMapping("/entidades")
    public String entidades(@RequestParam(required = false) String buscar,
                            @RequestParam(required = false) String tipo,
                            @RequestParam(defaultValue = "1") int pagina, Model model) {
        model.addAttribute("titulo", "Entidades beneficiarias — DonaTrack");
        model.addAttribute("listado", ListadoDeEntidades.pedir(donacionesApi, buscar, tipo, pagina));
        model.addAttribute("tiposDeEntidad", Opcion.TIPOS_DE_ENTIDAD);
        model.addAttribute("etiquetaDelMapa", "Mapa de la Ciudad de Buenos Aires con las entidades beneficiarias");
        return "entidades";
    }

    @GetMapping("/legales")
    public String legales(Model model) {
        model.addAttribute("titulo", "Términos, privacidad e información legal — DonaTrack");
        return "legales";
    }

    @GetMapping("/seguir/{token}")
    public String seguirEntrega(@PathVariable String token, Model model) {
        EntregaResponse entrega = logisticaApi.seguimientoPublico(token);
        String patente = this.patenteDe(entrega);
        EntidadResponse destino = this.entidadONada(entrega.entidadBeneficiariaId());

        List<PuntoDelMapa> puntos = new ArrayList<>(this.puntoDelCamion(entrega, patente));
        if (destino != null && destino.tieneCoordenadas()) {
            puntos.add(new PuntoDelMapa("destino", PuntoDelMapa.DESTINO, destino.latitud(), destino.longitud(),
                    destino.razonSocial(), destino.direccion(), null));
        }

        model.addAttribute("titulo", "Seguimiento de una entrega — DonaTrack");
        model.addAttribute("entrega", entrega);
        model.addAttribute("patente", patente);
        model.addAttribute("destino", destino);
        model.addAttribute("puntosDelMapa", MapaSerializado.json(puntos));
        model.addAttribute("actualizado", EstadoEnVivo.horaDeAhora());
        model.addAttribute("etiquetaDelMapa", entrega.muestraElCamion()
                ? "Mapa con la posición del camión y la entidad a la que va la entrega"
                : "Mapa con la ubicación de la entidad de destino");
        return "seguir";
    }

    // Lo que el mapa de /seguir/{token} vuelve a pedir cada pocos segundos (js/mapa.js).
    // El destino no se mueve, así que sólo viaja la posición del camión.
    @GetMapping(value = "/seguir/{token}/en-vivo", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public EstadoEnVivo seguirEntregaEnVivo(@PathVariable String token) {
        EntregaResponse entrega = logisticaApi.seguimientoPublico(token);
        return EstadoEnVivo.nuevo()
                .puntos(this.puntoDelCamion(entrega, this.patenteDe(entrega)))
                .camion("entrega", entrega.ubicacionCamion())
                .huella(entrega.estado())
                .huella(entrega.muestraElCamion())
                .listo();
    }

    private String patenteDe(EntregaResponse entrega) {
        try {
            CamionResponse camion = entrega.camionId() == null ? null : logisticaApi.camionPublico(entrega.camionId());
            return camion == null ? "Camión" : camion.patente();
        } catch (RuntimeException e) {
            return "Camión";
        }
    }

    private List<PuntoDelMapa> puntoDelCamion(EntregaResponse entrega, String patente) {
        if (!entrega.muestraElCamion()) {
            return List.of();
        }
        return List.of(new PuntoDelMapa("camion", PuntoDelMapa.CAMION, entrega.ubicacionCamion().latitud(),
                entrega.ubicacionCamion().longitud(), patente, entrega.ultimoReporte(), null));
    }

    private EntidadResponse entidadONada(Long id) {
        try {
            return id == null ? null : donacionesApi.entidadDeLaCuenta(id);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private List<String> categoriasDe(List<DonacionResponse> donaciones) {
        return donaciones.stream().map(DonacionResponse::categoria)
                .filter(Objects::nonNull).distinct().sorted().toList();
    }
}
