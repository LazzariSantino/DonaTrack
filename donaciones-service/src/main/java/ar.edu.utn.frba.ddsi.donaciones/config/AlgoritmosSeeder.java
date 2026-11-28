package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.matchmaking.AlgoritmoAsignacion;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Los algoritmos tienen id fijo y no se dan de alta por ABM: los beans de Spring traen los
// parámetros por defecto del application.properties, y la fila es la que usa el matchmaking
// y la que edita el admin. Además scoreNecesidad.algoritmo_id es FK a esta tabla.
//
// Se insertan con SQL nativo y id explícito: Persistente usa @GeneratedValue(IDENTITY),
// así que un save() de JPA asignaría un id propio y no el 1 y el 2 que usan los beans.
@Component
public class AlgoritmosSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AlgoritmosSeeder.class);

    @PersistenceContext
    private EntityManager entityManager;

    private final List<AlgoritmoAsignacion> algoritmos;

    public AlgoritmosSeeder(List<AlgoritmoAsignacion> algoritmos) {
        this.algoritmos = algoritmos;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (AlgoritmoAsignacion porDefecto : algoritmos) {
            if (entityManager.find(AlgoritmoAsignacion.class, porDefecto.getId()) == null) {
                entityManager.createNativeQuery("INSERT INTO algoritmoAsignacion (id, tipo) VALUES (?, ?)")
                        .setParameter(1, porDefecto.getId())
                        .setParameter(2, discriminadorDe(porDefecto))
                        .executeUpdate();
                log.info("Algoritmo de asignación {} dado de alta con id {}",
                        discriminadorDe(porDefecto), porDefecto.getId());
            }
            // También en una base de antes de que los pesos tuvieran columna: quedan en null
            // hasta acá. Lo que ya configuró el admin no se toca.
            entityManager.find(AlgoritmoAsignacion.class, porDefecto.getId())
                    .completarParametrosFaltantesCon(porDefecto);
        }
    }

    // El valor de la columna discriminadora lo declara la propia subclase.
    private String discriminadorDe(AlgoritmoAsignacion algoritmo) {
        return algoritmo.getClass().getAnnotation(jakarta.persistence.DiscriminatorValue.class).value();
    }
}
