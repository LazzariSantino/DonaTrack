package ar.edu.utn.frba.ddsi.common.mensajeria;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.time.LocalDateTime;

@MappedSuperclass
public abstract class MensajeSaliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_mensaje", nullable = false, unique = true, length = 36)
    private String idMensaje;

    @Column(name = "routing_key", nullable = false)
    private String routingKey;

    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String cuerpo;

    @Column(nullable = false)
    private LocalDateTime creado;

    private LocalDateTime publicado;

    private int intentos;

    @Column(name = "ultimo_error", length = 500)
    private String ultimoError;

    protected MensajeSaliente() {
    }

    void cargar(MensajeDeEvento mensaje, LocalDateTime ahora) {
        this.idMensaje = mensaje.id();
        this.routingKey = mensaje.routingKey();
        this.tipo = mensaje.tipo();
        this.cuerpo = mensaje.cuerpo();
        this.creado = ahora;
    }

    MensajeDeEvento comoMensajeDeEvento() {
        return new MensajeDeEvento(idMensaje, routingKey, tipo, cuerpo);
    }

    public Long getId() {
        return id;
    }

    public String getIdMensaje() {
        return idMensaje;
    }

    public String getRoutingKey() {
        return routingKey;
    }

    public LocalDateTime getCreado() {
        return creado;
    }

    public LocalDateTime getPublicado() {
        return publicado;
    }

    public int getIntentos() {
        return intentos;
    }

    public String getUltimoError() {
        return ultimoError;
    }
}
