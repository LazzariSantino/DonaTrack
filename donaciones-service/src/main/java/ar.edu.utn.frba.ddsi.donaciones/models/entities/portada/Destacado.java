package ar.edu.utn.frba.ddsi.donaciones.models.entities.portada;

import ar.edu.utn.frba.ddsi.common.persistencia.Persistente;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.EstadoDonacion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Table(name = "destacado")
@Getter
public class Destacado extends Persistente {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donacion_id", nullable = false, unique = true)
    private Donacion donacion;

    @Column(name = "titulo", length = 120, nullable = false)
    private String titulo;

    @Column(name = "descripcion", length = 255, nullable = false)
    private String descripcion;

    @Column(name = "lugar", length = 120, nullable = false)
    private String lugar;

    @Column(name = "foto", length = 255, nullable = false)
    private String foto;

    @Column(name = "fechaDeEntrega", nullable = false)
    private LocalDateTime fechaDeEntrega;

    @Column(name = "fechaDestacado", nullable = false)
    private LocalDateTime fechaDestacado;

    protected Destacado() {
    }

    public Destacado(Donacion donacion, String titulo, String descripcion, String lugar, String foto,
                     LocalDateTime ahora) {
        if (donacion == null || !donacion.estaEn(EstadoDonacion.ENTREGADA)) {
            throw new BusinessException("Sólo se destaca una donación que ya fue entregada");
        }
        this.donacion = donacion;
        this.titulo = obligatorio(titulo, "titulo", "El título es obligatorio");
        this.descripcion = obligatorio(descripcion, "descripcion", "La descripción es obligatoria");
        this.lugar = obligatorio(lugar, "lugar", "El lugar es obligatorio");
        this.foto = obligatorio(foto, "foto", "La foto es obligatoria");
        this.fechaDeEntrega = donacion.getEstadoActual().fecha();
        this.fechaDestacado = ahora;
    }

    private static String obligatorio(String valor, String campo, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new BusinessException(campo, mensaje);
        }
        return valor.trim();
    }
}
