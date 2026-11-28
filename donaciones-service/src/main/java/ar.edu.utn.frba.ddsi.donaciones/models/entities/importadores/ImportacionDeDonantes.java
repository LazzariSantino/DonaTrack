package ar.edu.utn.frba.ddsi.donaciones.models.entities.importadores;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "importacionDeDonantes")
@Getter
public class ImportacionDeDonantes extends Persistente {
    private static final int LARGO_DEL_DETALLE = 500;

    @Column(name = "archivo", length = 255, nullable = false)
    private String archivo;

    @Column(name = "inicio", nullable = false)
    private LocalDateTime inicio;

    @Column(name = "fin")
    private LocalDateTime fin;

    @Column(name = "totalDeFilas", nullable = false)
    private int totalDeFilas;

    @Column(name = "filasProcesadas", nullable = false)
    private int filasProcesadas;

    @Column(name = "creados", nullable = false)
    private int creados;

    @Column(name = "actualizados", nullable = false)
    private int actualizados;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "importacionError", joinColumns = @JoinColumn(name = "importacion_id"))
    @OrderColumn(name = "orden")
    @Column(name = "detalle", length = LARGO_DEL_DETALLE, nullable = false)
    private List<String> detalleErrores = new ArrayList<>();

    protected ImportacionDeDonantes() {
    }

    public ImportacionDeDonantes(String archivo, int totalDeFilas) {
        this.archivo = archivo;
        this.totalDeFilas = totalDeFilas;
        this.inicio = LocalDateTime.now();
    }

    public void empezar() {
        this.filasProcesadas = 0;
        this.creados = 0;
        this.actualizados = 0;
    }

    public void registrarCreado() {
        this.creados++;
        this.filasProcesadas++;
    }

    public void registrarActualizado() {
        this.actualizados++;
        this.filasProcesadas++;
    }

    public void registrarError() {
        this.filasProcesadas++;
    }

    public void terminar(List<String> errores) {
        errores.stream()
                .map(error -> error.length() <= LARGO_DEL_DETALLE ? error : error.substring(0, LARGO_DEL_DETALLE - 1) + "…")
                .forEach(this.detalleErrores::add);
        this.fin = LocalDateTime.now();
    }

    public boolean estaEnCurso() {
        return this.fin == null;
    }

    public int getErrores() {
        return this.filasProcesadas - this.creados - this.actualizados;
    }
}
