package ar.edu.utn.frba.ddsi.common.mensajeria;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.time.LocalDateTime;

@MappedSuperclass
public abstract class MensajeEntrante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 200)
    private String clave;

    @Column(name = "id_mensaje", nullable = false, length = 64)
    private String idMensaje;

    @Column(nullable = false, length = 120)
    private String cola;

    private String tipo;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String cuerpo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoDelMensajeEntrante estado;

    @Column(nullable = false)
    private LocalDateTime recibido;

    @Column(name = "proximo_intento")
    private LocalDateTime proximoIntento;

    private LocalDateTime procesado;

    private int intentos;

    @Column(name = "ultimo_error", length = 500)
    private String ultimoError;

    protected MensajeEntrante() {
    }

    void cargar(String idMensaje, String cola, String tipo, String cuerpo, LocalDateTime ahora) {
        this.clave = claveDe(cola, idMensaje);
        this.idMensaje = idMensaje;
        this.cola = cola;
        this.tipo = tipo;
        this.cuerpo = cuerpo;
        this.estado = EstadoDelMensajeEntrante.PENDIENTE;
        this.recibido = ahora;
        this.proximoIntento = ahora;
    }

    static String claveDe(String cola, String idMensaje) {
        return cola + ":" + idMensaje;
    }

    public Long getId() {
        return id;
    }

    public String getIdMensaje() {
        return idMensaje;
    }

    public String getCola() {
        return cola;
    }

    public String getTipo() {
        return tipo;
    }

    public String getCuerpo() {
        return cuerpo;
    }

    public EstadoDelMensajeEntrante getEstado() {
        return estado;
    }

    public LocalDateTime getRecibido() {
        return recibido;
    }

    public LocalDateTime getProximoIntento() {
        return proximoIntento;
    }

    public LocalDateTime getProcesado() {
        return procesado;
    }

    public int getIntentos() {
        return intentos;
    }

    public String getUltimoError() {
        return ultimoError;
    }
}
