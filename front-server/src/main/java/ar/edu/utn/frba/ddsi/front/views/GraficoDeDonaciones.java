package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.front.dto.incentivo.AnaliticaMensualResponse;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public record GraficoDeDonaciones(List<Barra> barras, List<Guia> guias, long esteMes) {
    private static final String[] MESES = {"Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"};
    private static final int CANTIDAD_DE_MESES = 12;
    private static final double BASE = 206;
    private static final double ALTO_UTIL = 190;
    private static final int GUIAS = 5;
    private static final double PRIMERA_X = 43.25;
    private static final double PASO_X = 56.5;
    private static final double ANCHO_BARRA = 38;

    public static GraficoDeDonaciones ultimosDoceMeses(List<AnaliticaMensualResponse> historico) {
        Map<YearMonth, AnaliticaMensualResponse> porMes = new HashMap<>();
        historico.forEach(a -> porMes.put(YearMonth.parse(a.anioYMes()), a));

        YearMonth hasta = YearMonth.now();
        List<YearMonth> meses = new ArrayList<>();
        for (int i = CANTIDAD_DE_MESES - 1; i >= 0; i--) {
            meses.add(hasta.minusMonths(i));
        }
        List<Long> cantidades = meses.stream()
                .map(mes -> porMes.containsKey(mes) ? (long) porMes.get(mes).cantidadDonaciones() : 0L)
                .toList();

        long maximo = cantidades.stream().mapToLong(Long::longValue).max().orElse(0);
        long paso = Math.max(1, (long) Math.ceil(maximo / (double) GUIAS));
        double tope = paso * GUIAS;

        List<Guia> guias = new ArrayList<>();
        for (int k = 0; k <= GUIAS; k++) {
            double y = BASE - k * ALTO_UTIL / GUIAS;
            guias.add(new Guia(numero(y), numero(y + 4), k * paso));
        }

        List<Barra> barras = new ArrayList<>();
        for (int i = 0; i < meses.size(); i++) {
            AnaliticaMensualResponse delMes = porMes.get(meses.get(i));
            long cantidad = cantidades.get(i);
            long bienes = delMes == null ? 0 : Math.round(delMes.cantidadBienesDonados());
            double x = PRIMERA_X + i * PASO_X;
            double alto = cantidad / tope * ALTO_UTIL;
            barras.add(new Barra(MESES[meses.get(i).getMonthValue() - 1], cantidad, bienes,
                    numero(x), numero(BASE - alto), numero(alto), numero(x + ANCHO_BARRA / 2)));
        }
        return new GraficoDeDonaciones(barras, guias, cantidades.getLast());
    }

    public long mesesSeguidos() {
        int i = barras.size() - 1;
        if (i >= 0 && barras.get(i).vacia()) {
            i--;
        }
        long racha = 0;
        while (i >= 0 && !barras.get(i).vacia()) {
            racha++;
            i--;
        }
        return racha;
    }

    private static String numero(double valor) {
        return String.format(Locale.ROOT, "%.1f", valor);
    }

    public record Barra(String mes, long cantidad, long bienes, String x, String y, String alto, String xEtiqueta) {
        public boolean vacia() {
            return cantidad == 0;
        }

        public String descripcion() {
            return vacia() ? mes + ": sin donaciones" : mes + ": " + cantidad + " donaciones, " + bienes + " bienes";
        }
    }

    public record Guia(String y, String yTexto, long valor) {
    }
}
