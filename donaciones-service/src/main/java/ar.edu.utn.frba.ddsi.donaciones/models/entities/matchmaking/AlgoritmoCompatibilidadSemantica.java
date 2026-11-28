package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.BienDonado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Objects;

@Entity
@DiscriminatorValue("COMPATIBILIDAD_SEMANTICA")
@Component
public class AlgoritmoCompatibilidadSemantica extends AlgoritmoAsignacion {
    private static final double TOLERANCIA = 0.0001d;

    @Column(name = "pesoTextual")
    private Double pesoSimilitudTextual;

    @Column(name = "pesoVolumen")
    private Double pesoCoberturaVolumen;

    @Column(name = "pesoTipo")
    private Double pesoTipoNecesidad;

    protected AlgoritmoCompatibilidadSemantica() {
    }

    // @Autowired explícito: al haber dos constructores declarados (el de Hibernate y este),
    // Spring elegiría el sin argumentos y el algoritmo quedaría sin id ni parámetros.
    @Autowired
    public AlgoritmoCompatibilidadSemantica(
            @Value("${matchmaking.compatibilidad-semantica.a1:0.4}") double pesoSimilitudTextual,
            @Value("${matchmaking.compatibilidad-semantica.a2:0.4}") double pesoCoberturaVolumen,
            @Value("${matchmaking.compatibilidad-semantica.a3:0.2}") double pesoTipoNecesidad
    ) {
        super(1L, null);
        this.configurarPesos(pesoSimilitudTextual, pesoCoberturaVolumen, pesoTipoNecesidad);
    }

    public void configurarPesos(double pesoSimilitudTextual, double pesoCoberturaVolumen, double pesoTipoNecesidad) {
        validarPeso("pesoTextual", pesoSimilitudTextual);
        validarPeso("pesoVolumen", pesoCoberturaVolumen);
        validarPeso("pesoTipo", pesoTipoNecesidad);
        double suma = pesoSimilitudTextual + pesoCoberturaVolumen + pesoTipoNecesidad;
        if (Math.abs(suma - 1d) > TOLERANCIA) {
            throw new BusinessException("pesos", "Los tres pesos tienen que sumar 1 (100 %), y suman "
                    + Math.round(suma * 100) + " %");
        }
        this.pesoSimilitudTextual = pesoSimilitudTextual;
        this.pesoCoberturaVolumen = pesoCoberturaVolumen;
        this.pesoTipoNecesidad = pesoTipoNecesidad;
    }

    private static void validarPeso(String campo, double peso) {
        if (Double.isNaN(peso) || peso < 0d || peso > 1d) {
            throw new BusinessException(campo, "Cada peso tiene que estar entre 0 y 1");
        }
    }

    public double getPesoSimilitudTextual() {
        return this.pesoSimilitudTextual;
    }

    public double getPesoCoberturaVolumen() {
        return this.pesoCoberturaVolumen;
    }

    public double getPesoTipoNecesidad() {
        return this.pesoTipoNecesidad;
    }

    @Override
    protected void completarParametrosFaltantes(AlgoritmoAsignacion porDefecto) {
        if (this.pesoSimilitudTextual != null && this.pesoCoberturaVolumen != null && this.pesoTipoNecesidad != null) {
            return;
        }
        AlgoritmoCompatibilidadSemantica otro = (AlgoritmoCompatibilidadSemantica) porDefecto;
        this.configurarPesos(otro.pesoSimilitudTextual, otro.pesoCoberturaVolumen, otro.pesoTipoNecesidad);
    }

    @Override
    public String nombre() {
        return "Compatibilidad semántica";
    }

    @Override
    public String descripcion() {
        return "Cuánto coincide lo donado con las necesidades declaradas por cada entidad.";
    }

    @Override
    protected double calcularScore(Donacion donacion, Necesidad necesidad) {
        double chi1 = similitudTextual(donacion, descripcionDe(necesidad));
        double chi2 = coberturaVolumen(donacion.cantBienesDonados(), necesidad.cantidadPorAsignar());
        double chi3 = necesidad.getTipo().urgencia();
        return pesoSimilitudTextual * Math.pow(chi1, 2)
                + pesoCoberturaVolumen * chi2
                + pesoTipoNecesidad * chi3;
    }

    // La consigna compara el nombre del bien con la descripción de la necesidad. Una donación
    // puede traer varios bienes de la misma subcategoría: cuenta el que mejor coincide.
    private double similitudTextual(Donacion donacion, String descripcionNecesidad) {
        return donacion.getBienes().stream()
                .map(BienDonado::getBien)
                .filter(Objects::nonNull)
                .map(bien -> bien.getDescripcion())
                .filter(nombre -> nombre != null && !nombre.isBlank())
                .mapToDouble(nombre -> similitud(nombre, descripcionNecesidad))
                .max()
                .orElseGet(() -> similitud(nombreDeRespaldo(donacion), descripcionNecesidad));
    }

    private static String nombreDeRespaldo(Donacion donacion) {
        if (donacion.getDescripcion() != null && !donacion.getDescripcion().isBlank()) {
            return donacion.getDescripcion();
        }
        return donacion.getSubcategoria().getNombre();
    }

    private static String descripcionDe(Necesidad necesidad) {
        if (necesidad.getDescripcion() != null && !necesidad.getDescripcion().isBlank()) {
            return necesidad.getDescripcion();
        }
        return necesidad.getSubcategoria().getNombre();
    }

    private double coberturaVolumen(double cantidadDonada, double cantidadRequerida) {
        if (cantidadRequerida <= 0d || cantidadDonada <= 0d) {
            return 0d;
        }
        double ratio = cantidadDonada / cantidadRequerida;
        return ratio <= 1d ? ratio : 1d / ratio;
    }

    private double similitud(String nombre, String descripcion) {
        String texto1 = normalizar(nombre);
        String texto2 = normalizar(descripcion);
        int max = Math.max(texto1.length(), texto2.length());
        if (max == 0) {
            return 1.0;
        }
        return 1.0 - ((double) distanciaLevenshtein(texto1, texto2) / max);
    }

    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinAcentos.toLowerCase(Locale.ROOT).trim();
    }

    private int distanciaLevenshtein(String origen, String destino) {
        int[][] distancia = new int[origen.length() + 1][destino.length() + 1];
        for (int i = 0; i <= origen.length(); i++) {
            distancia[i][0] = i;
        }
        for (int j = 0; j <= destino.length(); j++) {
            distancia[0][j] = j;
        }
        for (int i = 1; i <= origen.length(); i++) {
            for (int j = 1; j <= destino.length(); j++) {
                int costo = origen.charAt(i - 1) == destino.charAt(j - 1) ? 0 : 1;
                distancia[i][j] = Math.min(
                        Math.min(distancia[i - 1][j] + 1, distancia[i][j - 1] + 1),
                        distancia[i - 1][j - 1] + costo
                );
            }
        }
        return distancia[origen.length()][destino.length()];
    }
}
