package ar.edu.utn.frba.ddsi.common.padron;

import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;

import java.util.Arrays;
import java.util.Optional;

public enum TipoDePersona {
    HUMANA {
        @Override
        public boolean admite(TipoDocumento documento) {
            return true;
        }
    },

    JURIDICA {
        @Override
        public boolean admite(TipoDocumento documento) {
            return documento == TipoDocumento.CUIT;
        }
    };

    public abstract boolean admite(TipoDocumento documento);

    public static Optional<TipoDePersona> de(String tipo) {
        String buscado = tipo == null ? "" : tipo.trim().toUpperCase();
        return Arrays.stream(values()).filter(conocido -> conocido.name().equals(buscado)).findFirst();
    }
}
