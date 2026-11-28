package ar.edu.utn.frba.ddsi.incentivos.models.entities.recompensas;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.analiticas.Donante;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "categoriaDonante")
@Getter
public class CategoriaDonante extends Persistente {
    @Column(name = "nombre", length = 255, nullable = false, unique = true)
    private String nombre;

    // Nullable en la última de la cadena, y única para que la cadena no se bifurque.
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proximaCategoria_id", unique = true)
    private CategoriaDonante proximaCategoria;

    @OneToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id", nullable = false)
    @OrderColumn(name = "orden")
    private List<Mision> misiones = new ArrayList<>();

    protected CategoriaDonante() {
    }

    public CategoriaDonante(String nombre, CategoriaDonante proximaCategoria) {
        this.nombre = nombre;
        this.proximaCategoria = proximaCategoria;
        this.misiones = new ArrayList<>();
    }

    public void renombrar(String nuevoNombre) {
        this.nombre = nuevoNombre;
    }

    public void encadenarA(CategoriaDonante siguiente) {
        this.proximaCategoria = siguiente;
    }

    public boolean contiene(Mision mision) {
        return this.misiones.contains(mision);
    }

    public void agregarMisiones(Mision... nuevasMisiones) {
        Collections.addAll(this.misiones, nuevasMisiones);
    }

    public void insertarMision(Mision mision, int posicion) {
        this.misiones.add(posicion - 1, mision);
    }

    // La progresión recorre solo las activas: una retirada conserva su lugar y su historial.
    public List<Mision> misionesActivas() {
        return this.misiones.stream().filter(Mision::isActiva).toList();
    }

    public Optional<Mision> primeraMision() {
        return this.misionesActivas().stream().findFirst();
    }

    public void transicionarCategoria(Donante donante, Mision misionCumplida) {
        Optional<Mision> siguiente = this.siguientesActivas(misionCumplida).stream().findFirst();

        if (siguiente.isPresent()) {
            donante.asignarNuevaMision(siguiente.get());

        } else if (this.proximaCategoria != null) {
            donante.setCategoriaActual(this.proximaCategoria);
            this.proximaCategoria.primeraMision().ifPresentOrElse(
                    donante::asignarNuevaMision,
                    () -> donante.setProgresoMisionActual(null));

        } else {
            donante.setProgresoMisionActual(null);
        }
    }

    // Para quien ya completó todo: retoma con la primera misión activa de esta categoría que no
    // haya completado, o si no hay, con la primera de la categoría siguiente.
    public void reanudarProgresion(Donante donante) {
        List<MisionCompletada> completadas = donante.misionesCompletadasEn(this);
        Optional<Mision> pendiente = this.misionesActivas().stream()
                .filter(mision -> completadas.stream()
                        .noneMatch(completada -> completada.getMision().getId().equals(mision.getId())))
                .findFirst();

        if (pendiente.isPresent()) {
            donante.asignarNuevaMision(pendiente.get());
        } else if (this.proximaCategoria != null) {
            donante.setCategoriaActual(this.proximaCategoria);
            this.proximaCategoria.reanudarProgresion(donante);
        }
    }

    public List<Mision> misionesACompletar(Mision misionActual) {
        return this.siguientesActivas(misionActual);
    }

    private List<Mision> siguientesActivas(Mision misionActual) {
        int indiceActual = this.misiones.indexOf(misionActual);

        if (indiceActual < 0) {
            return Collections.emptyList();
        }

        return this.misiones.stream()
                .skip(indiceActual + 1)
                .filter(Mision::isActiva)
                .toList();
    }
}
