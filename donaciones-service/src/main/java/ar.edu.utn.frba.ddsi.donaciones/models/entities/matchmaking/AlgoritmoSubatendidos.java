package ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiarias.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Entity
@DiscriminatorValue("PRIORIDAD_SUBATENDIDOS")
@Component
public class AlgoritmoSubatendidos extends AlgoritmoAsignacion {

    protected AlgoritmoSubatendidos() {
    }

    // @Autowired explícito: al haber dos constructores declarados (el de Hibernate y este),
    // Spring elegiría el sin argumentos y el algoritmo quedaría sin id ni parámetros.
    @Autowired
    public AlgoritmoSubatendidos(@Value("${matchmaking.subatendidos.alpha:0.1}") double alpha) {
        super(2L, null);
        this.configurarSuavizado(alpha);
    }

    public void configurarSuavizado(double alpha) {
        if (Double.isNaN(alpha) || alpha <= 0d || alpha > 10d) {
            throw new BusinessException("factorSuavizado",
                    "El factor de suavizado tiene que ser mayor que 0 y como mucho 10");
        }
        this.cambiarFactorSuavizado(alpha);
    }

    @Override
    protected void completarParametrosFaltantes(AlgoritmoAsignacion porDefecto) {
        if (this.getFactorSuavizado() == null) {
            this.configurarSuavizado(porDefecto.getFactorSuavizado());
        }
    }

    @Override
    public String nombre() {
        return "Prioridad a sub-atendidos";
    }

    @Override
    public String descripcion() {
        return "Prioriza a quienes menos donaciones recibieron en el último trimestre.";
    }

    // El score solo depende de la entidad, así que todas las necesidades de una misma
    // entidad empatan. De ahí la importancia de guardar la posición del ranking.
    @Override
    protected double calcularScore(Donacion donacion, Necesidad necesidad) {
        int cantDonacionesTrimestre = necesidad.getEntidadNecesitada().getCantidadDonacionesUltimoTrimestre();

        double denominador = 1.0 + (this.getFactorSuavizado() * cantDonacionesTrimestre);

        return 1.0 / denominador;
    }
}
