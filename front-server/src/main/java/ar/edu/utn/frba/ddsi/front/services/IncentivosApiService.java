package ar.edu.utn.frba.ddsi.front.services;

import ar.edu.utn.frba.ddsi.front.dto.catalogo.CategoriaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.CategoriaForm;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.InsigniaDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.InsigniaForm;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.MisionDelCatalogoResponse;
import ar.edu.utn.frba.ddsi.front.dto.catalogo.MisionForm;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.AnaliticaMensualResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.InsigniaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MetricaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.MisionResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.ProgresoCategoriaResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.front.dto.incentivo.RankingMensualResponse;
import ar.edu.utn.frba.ddsi.front.services.internal.WebApiCallerService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class IncentivosApiService {
    private final WebApiCallerService api;
    private final String baseUrl;

    public IncentivosApiService(WebApiCallerService api,
                               @Value("${gateway.url}") String baseUrl) {
        this.api = api;
        this.baseUrl = baseUrl + "/incentivos-service";
    }

    public MetricaResponse metricas(Long donanteId) {
        return api.get(baseUrl + "/metricas-actividad/" + donanteId, MetricaResponse.class);
    }

    public ProgresoCategoriaResponse progreso(Long donanteId) {
        return api.get(baseUrl + "/misiones/" + donanteId, ProgresoCategoriaResponse.class);
    }

    public List<MisionResponse> misionesCompletadas(Long donanteId) {
        return api.getLista(baseUrl + "/misiones-completadas/" + donanteId, MisionResponse.class);
    }

    public List<InsigniaResponse> insignias(Long donanteId) {
        return api.getLista(baseUrl + "/insignias/" + donanteId, InsigniaResponse.class);
    }

    public InsigniaResponse cambiarVisibilidad(Long donanteId, Long insigniaId, boolean visible) {
        return api.post(baseUrl + "/insignias/" + donanteId + "/" + insigniaId + "/visibilidad?visible=" + visible,
                InsigniaResponse.class);
    }

    public PerfilPublicoResponse perfilPublico(Long donanteId) {
        return api.getConTokenDelFront(baseUrl + "/donantes/" + donanteId + "/perfil-publico", PerfilPublicoResponse.class);
    }

    public RankingMensualResponse ultimoRanking() {
        return api.getConTokenDelFront(baseUrl + "/ranking-mensual", RankingMensualResponse.class);
    }

    public List<String> periodosConRanking() {
        String[] periodos = api.get(baseUrl + "/ranking-mensual/periodos", String[].class);
        return periodos == null ? List.of() : List.of(periodos);
    }

    public void generarRanking(String periodo) {
        api.post(baseUrl + "/ranking-mensual/generar?periodo=" + periodo, Object[].class);
    }

    @SuppressWarnings("unchecked")
    public int evaluarRachas() {
        Map<String, Object> respuesta = api.post(baseUrl + "/rachas/evaluar", Map.class);
        return respuesta == null ? 0 : ((Number) respuesta.getOrDefault("rachasReiniciadas", 0)).intValue();
    }

    public RankingMensualResponse rankingDe(String periodo) {
        return api.get(baseUrl + "/ranking-mensual/" + periodo, RankingMensualResponse.class);
    }

    public List<CategoriaDelCatalogoResponse> catalogo() {
        return api.getLista(baseUrl + "/catalogo", CategoriaDelCatalogoResponse.class);
    }

    public void crearCategoria(CategoriaForm categoria) {
        api.post(baseUrl + "/catalogo/categorias", categoria, CategoriaDelCatalogoResponse.class);
    }

    public void renombrarCategoria(Long categoriaId, CategoriaForm categoria) {
        api.put(baseUrl + "/catalogo/categorias/" + categoriaId, categoria, CategoriaDelCatalogoResponse.class);
    }

    public void crearMision(Long categoriaId, MisionForm mision) {
        api.post(baseUrl + "/catalogo/categorias/" + categoriaId + "/misiones", mision, MisionDelCatalogoResponse.class);
    }

    public void editarMision(Long misionId, MisionForm mision) {
        api.put(baseUrl + "/catalogo/misiones/" + misionId, mision, MisionDelCatalogoResponse.class);
    }

    public List<InsigniaDelCatalogoResponse> insigniasDelCatalogo() {
        return api.getLista(baseUrl + "/catalogo/insignias", InsigniaDelCatalogoResponse.class);
    }

    public void crearInsignia(InsigniaForm insignia, String imagen) {
        api.post(baseUrl + "/catalogo/insignias", cuerpoDeInsignia(insignia, imagen), InsigniaDelCatalogoResponse.class);
    }

    public void editarInsignia(Long insigniaId, InsigniaForm insignia, String imagen) {
        api.put(baseUrl + "/catalogo/insignias/" + insigniaId, cuerpoDeInsignia(insignia, imagen),
                InsigniaDelCatalogoResponse.class);
    }

    public void borrarInsignia(Long insigniaId) {
        api.delete(baseUrl + "/catalogo/insignias/" + insigniaId);
    }

    private static Map<String, String> cuerpoDeInsignia(InsigniaForm insignia, String imagen) {
        Map<String, String> cuerpo = new HashMap<>();
        cuerpo.put("nombre", insignia.getNombre());
        cuerpo.put("descripcion", insignia.getDescripcion());
        cuerpo.put("imagen", imagen);
        return cuerpo;
    }

    public void cambiarVigenciaDeMision(Long misionId, boolean activa) {
        api.post(baseUrl + "/catalogo/misiones/" + misionId + (activa ? "/reactivar" : "/retirar"),
                MisionDelCatalogoResponse.class);
    }

    public List<AnaliticaMensualResponse> historico(Long donanteId, int meses) {
        return api.getLista(baseUrl + "/analiticas/" + donanteId + "?meses=" + meses, AnaliticaMensualResponse.class);
    }
}
