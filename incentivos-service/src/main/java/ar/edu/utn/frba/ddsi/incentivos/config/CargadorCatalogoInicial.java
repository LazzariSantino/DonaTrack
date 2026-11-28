package ar.edu.utn.frba.ddsi.incentivos.config;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaCompletitud;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaDonacionExitosa;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaHabilDonador;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaMision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.estrategias.EstrategiaRacha;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaDonanteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Carga las 3 categorías con misiones e insignias solo si no hay ninguna todavía,
// para no pisar lo que ya haya cargado la persona administradora.
@Component
@Order(1)
public class CargadorCatalogoInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CargadorCatalogoInicial.class);

    private final CategoriaDonanteRepository categoriaRepository;

    public CargadorCatalogoInicial(CategoriaDonanteRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!categoriaRepository.findAll().isEmpty()) {
            return;
        }

        // Se crean de la última a la primera porque cada una apunta a la siguiente.
        CategoriaDonante transformador = this.crearTransformador();
        CategoriaDonante sostenedor = this.crearSostenedor(transformador);
        CategoriaDonante colaborador = this.crearColaborador(sostenedor);

        categoriaRepository.save(transformador);
        categoriaRepository.save(sostenedor);
        categoriaRepository.save(colaborador);

        log.info("Catálogo de incentivos cargado: 3 categorías, 15 misiones");
    }

    private CategoriaDonante crearColaborador(CategoriaDonante proxima) {
        CategoriaDonante categoria = new CategoriaDonante("Colaborador", proxima);
        categoria.agregarMisiones(
                this.mision("Manos a la Obra",
                        "Registrá una donación de más de 20 bienes.",
                        20, new EstrategiaHabilDonador(),
                        "Empuje", "Por una primera donación de volumen."),
                this.mision("Primeros Pasos",
                        "Realizá una donación durante 2 meses consecutivos.",
                        2, new EstrategiaRacha(),
                        "Arranque", "Por sostener el hábito durante dos meses."),
                this.mision("Doble Aporte",
                        "Doná bienes de 2 categorías distintas.",
                        2, new EstrategiaCompletitud(),
                        "Apertura", "Por aportar en más de un tipo de necesidad."),
                this.mision("Primera Entrega",
                        "Lográ 1 donación recibida por una entidad beneficiaria.",
                        1, new EstrategiaDonacionExitosa(),
                        "Destino", "Por la primera donación que llegó a destino.")
        );
        return categoria;
    }

    private CategoriaDonante crearSostenedor(CategoriaDonante proxima) {
        CategoriaDonante categoria = new CategoriaDonante("Sostenedor", proxima);
        categoria.agregarMisiones(
                this.mision("Racha",
                        "Realizá una donación durante 3 meses consecutivos.",
                        3, new EstrategiaRacha(),
                        "Constancia", "Por donar tres meses seguidos."),
                this.mision("Completitud",
                        "Doná bienes de 3 categorías distintas.",
                        3, new EstrategiaCompletitud(),
                        "Variedad", "Por cubrir necesidades de distinto tipo."),
                this.mision("Hábil Donador",
                        "Registrá una donación de más de 100 bienes.",
                        100, new EstrategiaHabilDonador(),
                        "Volumen", "Por una donación de gran cantidad de bienes."),
                this.mision("Donaciones Exitosas",
                        "Lográ 5 donaciones recibidas por una entidad beneficiaria.",
                        5, new EstrategiaDonacionExitosa(),
                        "Impacto", "Por cinco donaciones que llegaron a destino."),
                this.mision("Racha Extendida",
                        "Doná durante 6 meses consecutivos.",
                        6, new EstrategiaRacha(),
                        "Sostén", "Por medio año de aportes ininterrumpidos."),
                this.mision("Gran Donador",
                        "Registrá una donación de más de 500 bienes.",
                        500, new EstrategiaHabilDonador(),
                        "Escala", "Por una donación de escala excepcional.")
        );
        return categoria;
    }

    private CategoriaDonante crearTransformador() {
        CategoriaDonante categoria = new CategoriaDonante("Transformador", null);
        categoria.agregarMisiones(
                this.mision("Compromiso Anual",
                        "Doná durante 12 meses consecutivos.",
                        12, new EstrategiaRacha(),
                        "Ciclo Completo", "Por un año entero de aportes mes a mes."),
                this.mision("Cobertura Total",
                        "Doná bienes de 5 categorías distintas.",
                        5, new EstrategiaCompletitud(),
                        "Alcance", "Por llegar a cinco tipos de necesidad distintos."),
                this.mision("Donador Mayor",
                        "Registrá una donación de más de 1000 bienes.",
                        1000, new EstrategiaHabilDonador(),
                        "Magnitud", "Por una donación de más de mil bienes."),
                this.mision("Red de Impacto",
                        "Lográ 25 donaciones recibidas por entidades beneficiarias.",
                        25, new EstrategiaDonacionExitosa(),
                        "Trayectoria", "Por veinticinco entregas confirmadas."),
                this.mision("Pilar de la Red",
                        "Doná durante 24 meses consecutivos.",
                        24, new EstrategiaRacha(),
                        "Pilar", "Por dos años sosteniendo la red sin interrupciones.")
        );
        return categoria;
    }

    private Mision mision(String nombre, String descripcion, int objetivo, EstrategiaMision estrategia,
                          String nombreInsignia, String descripcionInsignia) {
        Mision mision = new Mision(nombre, descripcion, objetivo, estrategia);
        mision.setInsignia(new Insignia(nombreInsignia, descripcionInsignia, null));
        return mision;
    }
}
