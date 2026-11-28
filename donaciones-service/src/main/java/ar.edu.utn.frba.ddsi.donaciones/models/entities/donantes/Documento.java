package ar.edu.utn.frba.ddsi.donaciones.models.entities.donantes;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.util.Objects;

@Embeddable
public class Documento {
    @Enumerated(EnumType.STRING)
    @Column(name = "tipoDocumento", length = 20)
    private TipoDocumento tipo;

    @Column(name = "numeroDoc", length = 100)
    private String numero;

    protected Documento() {
    }

    public Documento(TipoDocumento tipo, String numero) {
        if (tipo == null) {
            throw new BusinessException("Falta el tipo de documento.");
        }
        String normalizado = tipo.normalizar(numero);
        String motivo = tipo.motivoDelRechazo(normalizado);
        if (motivo != null) {
            throw new BusinessException(Character.toUpperCase(motivo.charAt(0)) + motivo.substring(1) + ".");
        }
        this.tipo = tipo;
        this.numero = normalizado;
    }

    static Documento yaGuardado(TipoDocumento tipo, String numero) {
        Documento documento = new Documento();
        documento.tipo = tipo;
        documento.numero = numero;
        return documento;
    }

    public TipoDocumento tipo() {
        return this.tipo;
    }

    public String numero() {
        return this.numero;
    }

    public String numeroFormateado() {
        return this.tipo == null ? this.numero : this.tipo.formatear(this.numero);
    }

    public boolean esElMismo(TipoDocumento otroTipo, String otroNumero) {
        return this.tipo == otroTipo && otroTipo != null && Objects.equals(this.numero, otroTipo.normalizar(otroNumero));
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Documento documento)) {
            return false;
        }
        return this.tipo == documento.tipo && Objects.equals(this.numero, documento.numero);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.tipo, this.numero);
    }
}
