package ar.edu.utn.frba.ddsi.front.dto.incentivo;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public record RankingMensualResponse(
        String periodo,
        LocalDateTime generadoEn,
        List<PosicionRankingResponse> posiciones) {

    private static final Locale ES_AR = Locale.forLanguageTag("es-AR");

    public RankingMensualResponse {
        posiciones = posiciones == null ? List.of() : posiciones;
    }

    public List<PosicionRankingResponse> podio() {
        return posiciones.stream().limit(3).toList();
    }

    public String mes() {
        return YearMonth.parse(periodo).format(DateTimeFormatter.ofPattern("MMMM", ES_AR));
    }

    public String mesDeAnio() {
        return YearMonth.parse(periodo).format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", ES_AR));
    }

    public String mesYAnio() {
        return mesYAnioDe(periodo);
    }

    public static String mesYAnioDe(String periodo) {
        String texto = YearMonth.parse(periodo).format(DateTimeFormatter.ofPattern("MMMM yyyy", ES_AR));
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    public int porcentajeDe(PosicionRankingResponse posicion) {
        int lider = posiciones.stream().mapToInt(PosicionRankingResponse::misionesCompletadas).max().orElse(0);
        return lider == 0 ? 0 : posicion.misionesCompletadas() * 100 / lider;
    }
}
