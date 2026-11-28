package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.donacion.CategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.BienForm;
import ar.edu.utn.frba.ddsi.front.dto.donacion.DonacionResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.HistorialEstadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.donacion.SubcategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.donante.AvisoDeInactividadResponse;
import ar.edu.utn.frba.ddsi.front.dto.donante.BusquedaDeDonantes;
import ar.edu.utn.frba.ddsi.front.dto.donante.DetalleDonanteResponse;
import ar.edu.utn.frba.ddsi.front.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.front.dto.donante.PerfilForm;
import ar.edu.utn.frba.ddsi.front.dto.portada.DestacadoResponse;
import ar.edu.utn.frba.ddsi.front.dto.registro.CalleYNumero;
import ar.edu.utn.frba.ddsi.front.dto.donante.ImportacionCsvResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadPerfilForm;
import ar.edu.utn.frba.ddsi.front.dto.entidad.EntidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.entidad.ResumenDeEntidades;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.ResumenDeNecesidades;
import ar.edu.utn.frba.ddsi.front.services.internal.WebApiCallerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import ar.edu.utn.frba.ddsi.front.dto.matchmaking.ParametrosDelMatchmaking;
import ar.edu.utn.frba.ddsi.front.dto.matchmaking.RankingResponse;
import ar.edu.utn.frba.ddsi.front.dto.necesidad.NecesidadForm;

import ar.edu.utn.frba.ddsi.common.paginacion.Pagina;
import ar.edu.utn.frba.ddsi.front.dto.graphql.DonacionDelInventario;
import ar.edu.utn.frba.ddsi.front.views.Filtros;
import org.springframework.core.ResolvableType;
import ar.edu.utn.frba.ddsi.front.dto.donacion.ResumenDeDonaciones;
import ar.edu.utn.frba.ddsi.front.views.TarjetaDeDonacion;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

@Service
public class DonacionesApiService {
    private final WebApiCallerService api;
    private final String baseUrl;
    private static final int ENTIDADES_POR_PEDIDO = 100;

    public DonacionesApiService(WebApiCallerService api,
                                @Value("${gateway.url}") String baseUrl) {
        this.api = api;
        this.baseUrl = baseUrl + "/donaciones-service";
    }

    public Pagina<DonacionResponse> donaciones(ConsultaDeDonaciones consulta) {
        return api.getPagina(consulta.urlDesde(baseUrl + "/donaciones"), DonacionResponse.class);
    }

    // El inventario del admin se pide por GraphQL: filtra por estado y categorías y trae
    // sólo los campos que muestra la tabla (sin donante, entidad ni historial).
    public Pagina<DonacionResponse> inventario(Filtros filtros, int pagina, int tamanio) {
        Map<String, Object> filtro = new HashMap<>();
        if (filtros.estado() != null) {
            filtro.put("estado", filtros.estado());
        }
        if (!filtros.categorias().isEmpty()) {
            filtro.put("categorias", filtros.categorias());
        }
        Pagina<DonacionDelInventario> encontradas = api.consultarGraphQl(baseUrl + "/graphql",
                DonacionDelInventario.CONSULTA, Map.of("filtro", filtro, "pagina", pagina, "tamanio", tamanio),
                "donaciones", ResolvableType.forClassWithGenerics(Pagina.class, DonacionDelInventario.class));
        return encontradas.map(DonacionDelInventario::comoRespuesta);
    }

    public Pagina<DonacionResponse> donacionesDe(Long donanteId, ConsultaDeDonaciones consulta) {
        return api.getPagina(consulta.urlDesde(baseUrl + "/donaciones/por-donante/" + donanteId), DonacionResponse.class);
    }

    public Pagina<DonacionResponse> donacionesRecibidasPor(Long entidadId, ConsultaDeDonaciones consulta) {
        return api.getPagina(consulta.urlDesde(baseUrl + "/donaciones/por-entidad/" + entidadId), DonacionResponse.class);
    }

    public Pagina<DonacionResponse> donacionesPublicas(ConsultaDeDonaciones consulta) {
        return api.getPaginaConTokenDelFront(consulta.urlDesde(baseUrl + "/donaciones"), DonacionResponse.class);
    }

    // Recorre todas las páginas de una consulta, de a 100. Sólo para lo que de verdad
    // necesita el conjunto entero (el mapa público de donaciones entregadas).
    public static List<DonacionResponse> todasLasPaginas(ConsultaDeDonaciones consulta,
                                                         Function<ConsultaDeDonaciones, Pagina<DonacionResponse>> pedido) {
        List<DonacionResponse> todas = new ArrayList<>();
        Pagina<DonacionResponse> pagina;
        int numero = 0;
        do {
            pagina = pedido.apply(consulta.enLaPagina(numero++, ConsultaDeDonaciones.TAMANIO_MAXIMO));
            todas.addAll(pagina.contenido());
        } while (!pagina.ultima());
        return todas;
    }

    public ResumenDeDonaciones resumen() {
        return api.get(baseUrl + "/donaciones/resumen", ResumenDeDonaciones.class);
    }

    public ResumenDeDonaciones resumenDe(Long donanteId) {
        return api.get(baseUrl + "/donaciones/por-donante/" + donanteId + "/resumen", ResumenDeDonaciones.class);
    }

    public ResumenDeDonaciones resumenDeLaEntidad(Long entidadId) {
        return api.get(baseUrl + "/donaciones/por-entidad/" + entidadId + "/resumen", ResumenDeDonaciones.class);
    }

    public List<DestacadoResponse> destacadosPublicos() {
        return api.getListaConTokenDelFront(baseUrl + "/destacados", DestacadoResponse.class);
    }

    public List<DestacadoResponse> destacados() {
        return api.getLista(baseUrl + "/destacados", DestacadoResponse.class);
    }

    public DestacadoResponse destacar(Long donacionId, TarjetaDeDonacion tarjeta, String foto) {
        return api.post(baseUrl + "/destacados", Map.of("donacionId", donacionId, "titulo", tarjeta.titulo(),
                "descripcion", tarjeta.descripcion(), "lugar", tarjeta.lugar(), "foto", foto), DestacadoResponse.class);
    }

    public void quitarDestacado(Long id) {
        api.delete(baseUrl + "/destacados/" + id);
    }

    public Pagina<EntidadResponse> entidadesPublicas(String buscar, String tipo, int pagina, int tamanio) {
        return api.getPaginaConTokenDelFront(UriComponentsBuilder.fromUriString(baseUrl + "/entidades")
                .queryParamIfPresent("buscar", Optional.ofNullable(buscar).filter(b -> !b.isBlank()))
                .queryParamIfPresent("tipo", Optional.ofNullable(tipo).filter(t -> !t.isBlank()))
                .queryParam("page", pagina)
                .queryParam("size", tamanio)
                .encode().build().toUriString(), EntidadResponse.class);
    }

    public ResumenDeEntidades resumenDeEntidadesPublicas(String buscar) {
        return api.getConTokenDelFront(UriComponentsBuilder.fromUriString(baseUrl + "/entidades/resumen")
                .queryParamIfPresent("buscar", Optional.ofNullable(buscar).filter(b -> !b.isBlank()))
                .encode().build().toUriString(), ResumenDeEntidades.class);
    }

    public Map<Long, EntidadResponse> entidadesPorId(Collection<Long> ids) {
        List<Long> distintos = new ArrayList<>(new LinkedHashSet<>(ids));
        distintos.removeIf(Objects::isNull);
        Map<Long, EntidadResponse> porId = new HashMap<>();
        for (int desde = 0; desde < distintos.size(); desde += ENTIDADES_POR_PEDIDO) {
            List<Long> tanda = distintos.subList(desde, Math.min(desde + ENTIDADES_POR_PEDIDO, distintos.size()));
            String url = UriComponentsBuilder.fromUriString(baseUrl + "/entidades")
                    .queryParam("ids", tanda.toArray())
                    .queryParam("size", ENTIDADES_POR_PEDIDO)
                    .build().toUriString();
            api.getPaginaConTokenDelFront(url, EntidadResponse.class).contenido().forEach(e -> porId.put(e.id(), e));
        }
        return porId;
    }


    public DonacionResponse donacion(Long id) {
        return api.get(baseUrl + "/donaciones/" + id, DonacionResponse.class);
    }

    public List<HistorialEstadoResponse> historialDe(Long donacionId) {
        return api.getLista(baseUrl + "/donaciones/historial/" + donacionId, HistorialEstadoResponse.class);
    }

    public List<CategoriaResponse> categorias() {
        return api.getLista(baseUrl + "/categorias", CategoriaResponse.class);
    }

    public List<SubcategoriaResponse> subcategorias() {
        return api.getLista(baseUrl + "/subcategorias", SubcategoriaResponse.class);
    }

    public DonanteResponse donante(Long id) {
        return api.get(baseUrl + "/donantes/" + id, DonanteResponse.class);
    }

    public DonanteResponse donanteDeLaCuenta(Long id) {
        return api.getConTokenDelFront(baseUrl + "/donantes/" + id, DonanteResponse.class);
    }

    public void agregarMedioDeContacto(Long donanteId, String tipo, String valor) {
        api.post(baseUrl + "/donantes/" + donanteId + "/medios-de-contacto",
                Map.of("tipo", tipo, "valor", valor), DonanteResponse.class);
    }

    public void marcarMedioPredeterminado(Long donanteId, Long medioId) {
        api.put(baseUrl + "/donantes/" + donanteId + "/medios-de-contacto/" + medioId + "/predeterminado",
                DonanteResponse.class);
    }

    public void quitarMedioDeContacto(Long donanteId, Long medioId) {
        api.delete(baseUrl + "/donantes/" + donanteId + "/medios-de-contacto/" + medioId);
    }

    public DonanteResponse actualizarDonante(DonanteResponse actual, PerfilForm form) {
        DetalleDonanteResponse d = actual.detalle();
        Map<String, Object> detalle = new HashMap<>();
        detalle.put("type", d.type());
        if (d.esHumana()) {
            CalleYNumero direccion = CalleYNumero.de(form.getDireccion()).orElseThrow();
            detalle.put("nombre", d.nombre());
            detalle.put("apellido", d.apellido());
            detalle.put("documento", d.documento());
            detalle.put("fechaDeNacimiento", d.fechaDeNacimiento() == null ? null : d.fechaDeNacimiento().toString());
            detalle.put("genero", form.getGenero());
            detalle.put("calle", direccion.calle());
            detalle.put("altura", direccion.altura());
            detalle.put("piso", form.pisoComoNumero());
            detalle.put("departamento", d.departamento());
            detalle.put("localidad", form.getLocalidad());
            detalle.put("provincia", form.getProvincia());
            detalle.put("codPostal", form.getCodigoPostal());
        } else {
            detalle.put("razonSocial", d.razonSocial());
            detalle.put("tipo", d.tipo());
            detalle.put("rubro", d.rubro());
            detalle.put("cuit", d.cuit());
        }
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("id", actual.id());
        cuerpo.put("medioDeContacto", form.medioNormalizado());
        cuerpo.put("detalle", detalle);
        return api.put(baseUrl + "/donantes", cuerpo, DonanteResponse.class);
    }

    public BusquedaDeDonantes buscarDonantes(String texto) {
        String url = UriComponentsBuilder.fromUriString(baseUrl + "/donantes/buscar")
                .queryParam("texto", "{texto}")
                .encode()
                .buildAndExpand(texto)
                .toUriString();
        return api.get(url, BusquedaDeDonantes.class);
    }

    public EntidadResponse entidad(Long id) {
        return api.get(baseUrl + "/entidades/" + id, EntidadResponse.class);
    }

    public EntidadResponse entidadDeLaCuenta(Long id) {
        return api.getConTokenDelFront(baseUrl + "/entidades/" + id, EntidadResponse.class);
    }

    public Pagina<EntidadResponse> entidadesSinUbicar(int tamanio) {
        return api.getPagina(baseUrl + "/entidades?sinUbicar=true&size=" + tamanio, EntidadResponse.class);
    }

    public void ubicarEntidad(EntidadResponse entidad, double latitud, double longitud) {
        Map<String, Object> cuerpo = this.cuerpoDe(entidad);
        cuerpo.put("latitud", latitud);
        cuerpo.put("longitud", longitud);
        api.put(baseUrl + "/entidades", cuerpo, EntidadResponse.class);
    }

    public void actualizarEntidad(EntidadResponse actual, EntidadPerfilForm form, Double latitud, Double longitud) {
        Map<String, Object> cuerpo = this.cuerpoDe(actual);
        CalleYNumero direccion = form.calleYNumero();
        cuerpo.put("calle", direccion.calle());
        cuerpo.put("altura", direccion.altura());
        cuerpo.put("departamento", form.getDepartamento() == null || form.getDepartamento().isBlank() ? null : form.getDepartamento().trim());
        cuerpo.put("localidad", form.getLocalidad().trim());
        cuerpo.put("provincia", form.getProvincia().trim());
        cuerpo.put("codPostal", form.getCodigoPostal().trim());
        cuerpo.put("medioDeContacto", form.medioNormalizado());
        cuerpo.put("tipoMedioDeContacto", form.getTipoMedioDeContacto());
        cuerpo.put("latitud", latitud);
        cuerpo.put("longitud", longitud);
        api.put(baseUrl + "/entidades", cuerpo, EntidadResponse.class);
    }

    public void actualizarRepresentantes(EntidadResponse actual, List<String> correos) {
        Map<String, Object> cuerpo = this.cuerpoDe(actual);
        cuerpo.put("correosPersonasRepresentantes", correos);
        api.put(baseUrl + "/entidades", cuerpo, EntidadResponse.class);
    }

    private Map<String, Object> cuerpoDe(EntidadResponse entidad) {
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("id", entidad.id());
        cuerpo.put("tipo", entidad.tipo());
        cuerpo.put("razonSocial", entidad.razonSocial());
        cuerpo.put("calle", entidad.calle());
        cuerpo.put("altura", entidad.altura() == null ? 0 : entidad.altura());
        cuerpo.put("piso", entidad.piso());
        cuerpo.put("departamento", entidad.departamento());
        cuerpo.put("localidad", entidad.localidad());
        cuerpo.put("provincia", entidad.provincia());
        cuerpo.put("codPostal", entidad.codPostal());
        cuerpo.put("medioDeContacto", entidad.medioDeContacto());
        // Se reenvía el tipo para que ubicar la entidad no cambie el canal por el que se le avisa.
        cuerpo.put("tipoMedioDeContacto", entidad.tipoMedioDeContacto());
        cuerpo.put("correosPersonasRepresentantes", entidad.correosPersonasRepresentantes());
        cuerpo.put("latitud", entidad.latitud());
        cuerpo.put("longitud", entidad.longitud());
        return cuerpo;
    }

    // Manda el lote entero en una sola carga; vuelven las donaciones en que se dividió.
    // fotos va en el mismo orden que bienes (null si el bien no tiene).
    public List<DonacionResponse> recibirLote(Long donanteId, List<BienForm> bienes, List<String> fotos) {
        List<Map<String, Object>> cuerpoDeLosBienes = new ArrayList<>();
        for (int i = 0; i < bienes.size(); i++) {
            BienForm form = bienes.get(i);
            Map<String, Object> bien = new HashMap<>();
            bien.put("descripcion", form.getDescripcion());
            bien.put("subcategoriaId", form.getSubcategoriaId());
            bien.put("cantidad", form.getCantidad());
            bien.put("unidad", form.getUnidad());
            bien.put("estadoFisico", form.getEstadoFisico());
            bien.put("fechaVencimiento", form.getFechaDeVencimiento() == null ? null : form.getFechaDeVencimiento().toString());
            bien.put("foto", fotos.get(i));
            cuerpoDeLosBienes.add(bien);
        }
        Map<String, Object> carga = new HashMap<>();
        carga.put("donanteId", donanteId);
        carga.put("descripcion", bienes.size() == 1 ? bienes.getFirst().getDescripcion()
                : "Recepción en depósito de " + bienes.size() + " bienes");
        carga.put("bienes", cuerpoDeLosBienes);
        DonacionResponse[] creadas = api.post(baseUrl + "/donaciones", carga, DonacionResponse[].class);
        return creadas == null ? List.of() : List.of(creadas);
    }

    public CategoriaResponse crearCategoria(String nombre, String condicion) {
        return api.post(baseUrl + "/categorias", Map.of("nombre", nombre, "condicion", condicion), CategoriaResponse.class);
    }

    public SubcategoriaResponse crearSubcategoria(String nombre, Long categoriaId) {
        return api.post(baseUrl + "/subcategorias", Map.of("nombre", nombre, "categoriaId", categoriaId),
                SubcategoriaResponse.class);
    }

    // Dispara a mano el control de inactividad de los donantes (el que corre el cron).
    public AvisoDeInactividadResponse avisarDonantesInactivos() {
        return api.post(baseUrl + "/donantes/inactividad", AvisoDeInactividadResponse.class);
    }

    public void volverADeposito(Long donacionId, String motivo) {
        String url = baseUrl + "/donaciones/volver-a-deposito/" + donacionId;
        if (motivo != null && !motivo.isBlank()) {
            url = UriComponentsBuilder.fromUriString(url).queryParam("motivo", "{motivo}").encode()
                    .buildAndExpand(motivo.trim()).toUriString();
        }
        api.post(url, Object.class);
    }

    public void marcarListaParaEntregar(Long donacionId) {
        api.post(baseUrl + "/donaciones/lista-para-entregar/" + donacionId, Object.class);
    }

    public void marcarEntregaFallida(Long donacionId, String motivo) {
        api.post(baseUrl + "/donaciones/entrega-fallida/" + donacionId, Map.of("motivo", motivo), Object.class);
    }

    public void marcarVencida(Long donacionId) {
        api.post(baseUrl + "/donaciones/marcar-vencida/" + donacionId, Object.class);
    }

    public ImportacionCsvResponse importarDonantes(String nombreDelArchivo, byte[] contenido) {
        MultipartBodyBuilder partes = new MultipartBodyBuilder();
        partes.part("archivo", new ByteArrayResource(contenido) {
                    @Override
                    public String getFilename() {
                        return nombreDelArchivo;
                    }
                })
                .filename(nombreDelArchivo)
                .contentType(MediaType.parseMediaType("text/csv"));
        return api.postMultipart(baseUrl + "/donantes/importar-csv", partes.build(), ImportacionCsvResponse.class);
    }

    public void invitarDonante(Long id) {
        api.post(baseUrl + "/donantes/" + id + "/invitacion", Void.class);
    }

    public ImportacionCsvResponse ultimaImportacionDeDonantes() {
        return api.get(baseUrl + "/donantes/importaciones/ultima", ImportacionCsvResponse.class);
    }

    public NecesidadResponse crearNecesidad(NecesidadForm form, Long entidadId) {
        return api.post(baseUrl + "/necesidades", this.cuerpoDeLaNecesidad(form, entidadId), NecesidadResponse.class);
    }

    public NecesidadResponse actualizarNecesidad(Long id, NecesidadForm form, Long entidadId) {
        Map<String, Object> cuerpo = this.cuerpoDeLaNecesidad(form, entidadId);
        cuerpo.put("id", id);
        return api.put(baseUrl + "/necesidades", cuerpo, NecesidadResponse.class);
    }

    public NecesidadResponse necesidad(Long id) {
        return api.get(baseUrl + "/necesidades/" + id, NecesidadResponse.class);
    }

    private Map<String, Object> cuerpoDeLaNecesidad(NecesidadForm form, Long entidadId) {
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("descripcion", form.getDescripcion());
        cuerpo.put("motivo", form.esRecurrente() ? null : form.getMotivo());
        cuerpo.put("subcategoriaId", form.getSubcategoriaId());
        cuerpo.put("cantidadRequerida", form.getCantidadRequerida());
        cuerpo.put("unidad", form.getUnidad());
        cuerpo.put("tipoNecesidad", form.getTipoNecesidad());
        cuerpo.put("frecuenciaNombre", form.getFrecuenciaNombre() == null ? "" : form.getFrecuenciaNombre());
        cuerpo.put("frecuenciaDias", form.getFrecuenciaDias() == null ? 0 : form.getFrecuenciaDias());
        cuerpo.put("entidadBeneficiariaId", entidadId);
        return cuerpo;
    }

    public java.util.Map<Long, ar.edu.utn.frba.ddsi.front.dto.matchmaking.RankingResponse> rankingsDe(List<Long> donacionIds) {
        if (donacionIds.isEmpty()) {
            return java.util.Map.of();
        }
        return api.getLista(baseUrl + "/necesidades/rankings?ids=" + this.ids(donacionIds),
                        ar.edu.utn.frba.ddsi.front.dto.donacion.RankingDeDonacion.class).stream()
                .collect(java.util.stream.Collectors.toMap(r -> r.donacionId(), r -> r.ranking(), (a, b) -> a));
    }

    public List<DonacionResponse> donacionesDe(List<Long> donacionIds) {
        if (donacionIds.isEmpty()) {
            return List.of();
        }
        return api.getLista(baseUrl + "/donaciones/lote?ids=" + this.ids(donacionIds), DonacionResponse.class);
    }

    private String ids(List<Long> ids) {
        return ids.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(","));
    }

    public RankingResponse rankingDe(Long donacionId) {
        return api.get(baseUrl + "/necesidades/ranking/" + donacionId, RankingResponse.class);
    }

    // El matchmaking de todo el depósito corre en segundo plano: false si ya había uno en curso.
    public boolean calcularRankings() {
        Map<?, ?> respuesta = api.post(baseUrl + "/necesidades/calcular-rankings", Map.class);
        return respuesta == null || !Boolean.FALSE.equals(respuesta.get("lanzado"));
    }

    public boolean matchmakingEnCurso() {
        Map<?, ?> respuesta = api.get(baseUrl + "/necesidades/matchmaking/en-curso", Map.class);
        return respuesta != null && Boolean.TRUE.equals(respuesta.get("enCurso"));
    }

    public RankingResponse calcularRankingDe(Long donacionId) {
        return api.post(baseUrl + "/necesidades/ranking/" + donacionId, RankingResponse.class);
    }

    public ParametrosDelMatchmaking parametrosDelMatchmaking() {
        return api.get(baseUrl + "/necesidades/matchmaking/parametros", ParametrosDelMatchmaking.class);
    }

    public ParametrosDelMatchmaking actualizarParametrosDelMatchmaking(ParametrosDelMatchmaking parametros) {
        return api.put(baseUrl + "/necesidades/matchmaking/parametros", parametros, ParametrosDelMatchmaking.class);
    }

    public void asignarDonacion(Long donacionId, Long necesidadId) {
        api.post(baseUrl + "/necesidades/asignar-donacion",
                Map.of("idDonacion", donacionId, "idNecesidad", necesidadId), Object.class);
    }

    public void borrarNecesidad(Long id) {
        api.delete(baseUrl + "/necesidades/" + id);
    }

    // Una página de las necesidades de la entidad, las más nuevas primero. tipo null o
    // estados vacío no filtran.
    public Pagina<NecesidadResponse> necesidadesDe(Long entidadId, String tipo, List<String> estados,
                                                   int pagina, int tamanio) {
        return this.necesidadesDe(entidadId, tipo, estados, null, null, pagina, tamanio);
    }

    // vigencia: VIGENTES (las recurrentes primero) o PASADAS (cerradas o ya cubiertas); texto busca
    // en la descripción, el motivo y la subcategoría.
    public Pagina<NecesidadResponse> necesidadesDe(Long entidadId, String tipo, List<String> estados, String vigencia,
                                                   String texto, int pagina, int tamanio) {
        UriComponentsBuilder url = UriComponentsBuilder.fromUriString(baseUrl + "/necesidades/por-entidad/" + entidadId)
                .queryParam("page", pagina)
                .queryParam("size", tamanio)
                .queryParam("sort", "id,desc");
        if (tipo != null && !tipo.isBlank()) {
            url.queryParam("tipo", tipo);
        }
        if (vigencia != null) {
            url.queryParam("vigencia", vigencia);
        }
        if (texto != null && !texto.isBlank()) {
            url.queryParam("texto", texto.trim());
        }
        estados.forEach(estado -> url.queryParam("estado", estado));
        return api.getPagina(url.toUriString(), NecesidadResponse.class);
    }

    public ResumenDeNecesidades resumenDeNecesidades() {
        return api.get(baseUrl + "/necesidades/resumen", ResumenDeNecesidades.class);
    }

    public ResumenDeNecesidades resumenDeNecesidadesDe(Long entidadId) {
        return api.get(baseUrl + "/necesidades/por-entidad/" + entidadId + "/resumen", ResumenDeNecesidades.class);
    }
}
