package ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.ConflictException;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.CategoriaDonante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.DonanteInsignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.MisionCompletada;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas.ProgresoMision;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "donante")
@Getter
public class Donante extends Persistente {
    @Column(name = "idExterno", nullable = false, unique = true)
    private Long idExterno;

    @Setter
    @Column(name = "nombre", length = 255, nullable = false)
    private String nombre;

    @Setter
    @Column(name = "fechaDeAlta")
    private LocalDateTime fechaDeAlta;

    @Setter
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id", nullable = false)
    private CategoriaDonante categoriaActual;

    @Setter
    @OneToOne(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
    private ProgresoMision progresoMisionActual;

    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AnaliticaMensual> analiticas = new ArrayList<>();

    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MisionCompletada> misionesCompletadas = new ArrayList<>();

    @OneToMany(mappedBy = "donante", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DonanteInsignia> insignias = new ArrayList<>();

    // Las donaciones cuya entrega ya se contó: una reentrega del evento no suma dos veces.
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "donanteDonacionEntregada", joinColumns = @JoinColumn(name = "donante_id"))
    @Column(name = "donacion_id", nullable = false)
    private Set<Long> donacionesEntregadas = new HashSet<>();

    protected Donante() {
    }

    public Donante(Long idExterno, String nombre, LocalDateTime fechaDeAlta,
                   CategoriaDonante categoriaInicial) {
        this.idExterno = idExterno;
        this.nombre = nombre;
        this.fechaDeAlta = fechaDeAlta;
        this.categoriaActual = categoriaInicial;
        this.progresoMisionActual = categoriaInicial.primeraMision()
                .map(mision -> new ProgresoMision(this, mision))
                .orElse(null);
    }

    public AnaliticaMensual analiticaDe(YearMonth periodo) {
        return this.buscarAnalitica(periodo)
                .orElseGet(() -> {
                    AnaliticaMensual nueva = new AnaliticaMensual(this, periodo);
                    this.analiticas.add(nueva);
                    return nueva;
                });
    }

    public Optional<AnaliticaMensual> buscarAnalitica(YearMonth periodo) {
        return this.analiticas.stream()
                .filter(analitica -> analitica.getAnioYMes().equals(periodo))
                .findFirst();
    }

    public int cantidadTotalDonaciones() {
        return this.analiticas.stream()
                .mapToInt(AnaliticaMensual::cantidadDonacionesEnElMes)
                .sum();
    }

    public double cantidadBienesDonadosHistoricos() {
        return this.analiticas.stream()
                .mapToDouble(AnaliticaMensual::cantidadBienesDonadosEnElMes)
                .sum();
    }

    public int cantidadTotalSubcategoriasDistintasDonadas() {
        return this.analiticas.stream()
                .flatMap(analitica -> analitica.subcategoriasDonadasEnElMes().stream())
                .collect(Collectors.toSet())
                .size();
    }

    public int cantidadEntidadesBeneficiariasAyudadasHistorico() {
        return this.analiticas.stream()
                .flatMap(analitica -> analitica.getEntidadesAyudadas().stream())
                .collect(Collectors.toSet())
                .size();
    }

    public int cantidadDonacionesEn(YearMonth periodo) {
        return this.buscarAnalitica(periodo)
                .map(AnaliticaMensual::cantidadDonacionesEnElMes)
                .orElse(0);
    }

    public double cantidadBienesDonadosEn(YearMonth periodo) {
        return this.buscarAnalitica(periodo)
                .map(AnaliticaMensual::cantidadBienesDonadosEnElMes)
                .orElse(0.0);
    }

    public int cantidadEntidadesBeneficiariasAyudadasEn(YearMonth periodo) {
        return this.buscarAnalitica(periodo)
                .map(AnaliticaMensual::cantidadEntidadesBeneficiariasAyudadasEnElMes)
                .orElse(0);
    }

    public int misionesCompletadasEnElMes(YearMonth periodo) {
        return this.buscarAnalitica(periodo)
                .map(AnaliticaMensual::getMisionesCompletadas)
                .orElse(0);
    }

    public List<Insignia> insigniasObtenidas() {
        return this.insignias.stream().map(DonanteInsignia::getInsignia).toList();
    }

    public List<Insignia> insigniasVisibles() {
        return this.insignias.stream()
                .filter(DonanteInsignia::isVisible)
                .map(DonanteInsignia::getInsignia)
                .toList();
    }

    public int cantidadInsigniasObtenidas() {
        return this.insignias.size();
    }

    public void agregarInsigniaObtenida(Insignia insignia) {
        boolean yaLaTiene = this.insignias.stream()
                .anyMatch(obtenida -> obtenida.getInsignia().equals(insignia));

        if (!yaLaTiene) {
            this.insignias.add(new DonanteInsignia(this, insignia));
        }
    }

    public void cambiarVisibilidadDeInsignia(Insignia insignia, boolean visible) {
        this.insignias.stream()
                .filter(obtenida -> obtenida.getInsignia().equals(insignia))
                .findFirst()
                .orElseThrow(() -> new ConflictException(
                        "No se puede cambiar la visibilidad de una insignia que no fue obtenida"))
                .setVisible(visible);
    }

    public int obtenerProgresoActual() {
        return this.progresoMisionActual == null ? 0 : this.progresoMisionActual.getProgresoActual();
    }

    public List<Mision> misionesACompletar() {
        if (this.progresoMisionActual == null) {
            return List.of();
        }
        return this.categoriaActual.misionesACompletar(this.progresoMisionActual.getMision());
    }

    public List<MisionCompletada> misionesCompletadasEn(CategoriaDonante categoria) {
        return this.misionesCompletadas.stream()
                .filter(completada -> completada.getCategoria().equals(categoria))
                .toList();
    }

    public int cantidadMisionesCompletadas() {
        return this.misionesCompletadas.size();
    }

    public void registrarNuevaDonacion(CargaDonacion nuevaCarga) {
        this.reanudarProgresionSiCorresponde();
        this.analiticaDe(YearMonth.from(nuevaCarga.getFechaDeCarga())).agregarCargaDonacion(nuevaCarga);
        if (this.progresoMisionActual != null) {
            this.progresoMisionActual.registrarNuevaCargaDonacion(nuevaCarga);
        }
    }

    // Devuelve false si esa donación ya se había contado. Sin id (eventos viejos) no se puede saber y se cuenta.
    public boolean registrarDonacionEntregada(Long donacionId, Long entidadBeneficiariaId, YearMonth periodo) {
        if (donacionId != null && !this.donacionesEntregadas.add(donacionId)) {
            return false;
        }
        this.reanudarProgresionSiCorresponde();
        this.analiticaDe(periodo).donacionEntregada(entidadBeneficiariaId);
        if (this.progresoMisionActual != null) {
            this.progresoMisionActual.registrarDonacionExitosa();
        }
        return true;
    }

    // Una carga que completó una misión se vuelve a medir contra la que se desbloqueó.
    public void reevaluarCargaEnMisionActual(CargaDonacion carga) {
        if (this.progresoMisionActual != null) {
            this.progresoMisionActual.registrarNuevaCargaDonacion(carga);
        }
    }

    private void reanudarProgresionSiCorresponde() {
        if (this.progresoMisionActual == null && this.categoriaActual != null) {
            this.categoriaActual.reanudarProgresion(this);
        }
    }

    public void dejarMisionRetirada(Mision retirada) {
        if (this.progresoMisionActual == null || !this.progresoMisionActual.getMision().equals(retirada)) {
            return;
        }
        this.categoriaActual.reanudarProgresion(this);
        if (this.progresoMisionActual.getMision().equals(retirada)) {
            this.progresoMisionActual = null;
        }
    }

    public void asignarNuevaMision(Mision siguienteMision) {
        if (this.progresoMisionActual == null) {
            this.progresoMisionActual = new ProgresoMision(this, siguienteMision);
        } else {
            this.progresoMisionActual.comenzar(siguienteMision);
        }
    }

    // El período es el del hecho que completó la misión, para que un evento procesado tarde
    // cuente en el ranking del mes en que ocurrió.
    public MisionCompletada completarMisionActual(YearMonth periodo) {
        Mision misionActiva = this.progresoMisionActual.getMision();

        MisionCompletada completada = new MisionCompletada(this, misionActiva, this.categoriaActual);

        this.misionesCompletadas.add(completada);
        this.analiticaDe(periodo).completarMision();
        if (misionActiva.getInsignia() != null) {
            this.agregarInsigniaObtenida(misionActiva.getInsignia());
        }
        this.categoriaActual.transicionarCategoria(this, misionActiva);

        return completada;
    }

    public void evaluarRachaPorPasoDelTiempo() {
        if (this.progresoMisionActual != null) {
            this.progresoMisionActual.evaluarRachaPorPasoDelTiempo();
        }
    }
}
