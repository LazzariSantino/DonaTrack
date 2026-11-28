package ar.edu.utn.frba.ddsi.common.documentos;

import java.util.Arrays;
import java.util.Optional;

public enum TipoDocumento {
    DNI("DNI") {
        @Override
        public String normalizar(String valor) {
            return sinSeparadores(valor);
        }

        @Override
        public String motivoDelRechazo(String normalizado) {
            if (normalizado.isEmpty()) {
                return "falta el número de DNI";
            }
            if (!normalizado.matches("\\d+")) {
                return "el DNI tiene caracteres que no son números";
            }
            if (normalizado.length() < 7 || normalizado.length() > 8) {
                return "el DNI tiene " + digitos(normalizado.length()) + " y debería tener entre 7 y 8";
            }
            return null;
        }

        @Override
        public String formatear(String normalizado) {
            return normalizado;
        }
    },

    CUIT("CUIT") {
        @Override
        public String normalizar(String valor) {
            return sinSeparadores(valor);
        }

        @Override
        public String motivoDelRechazo(String normalizado) {
            return motivoDelRechazoDeClaveTributaria(normalizado, this.etiqueta());
        }

        @Override
        public String formatear(String normalizado) {
            return formatearClaveTributaria(normalizado);
        }
    },

    CUIL("CUIL") {
        @Override
        public String normalizar(String valor) {
            return sinSeparadores(valor);
        }

        @Override
        public String motivoDelRechazo(String normalizado) {
            return motivoDelRechazoDeClaveTributaria(normalizado, this.etiqueta());
        }

        @Override
        public String formatear(String normalizado) {
            return formatearClaveTributaria(normalizado);
        }
    },

    PASAPORTE("pasaporte") {
        @Override
        public String normalizar(String valor) {
            return valor == null ? "" : valor.trim().toUpperCase().replace(" ", "");
        }

        @Override
        public String motivoDelRechazo(String normalizado) {
            if (normalizado.isEmpty()) {
                return "falta el número de pasaporte";
            }
            if (!normalizado.matches("[A-Z0-9]+")) {
                return "el pasaporte tiene caracteres que no corresponden";
            }
            if (normalizado.length() < 6 || normalizado.length() > 12) {
                return "el pasaporte tiene " + normalizado.length() + " caracteres y debería tener entre 6 y 12";
            }
            return null;
        }

        @Override
        public String formatear(String normalizado) {
            return normalizado;
        }
    };

    private static final int[] PESOS_DEL_VERIFICADOR = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};

    private final String etiqueta;

    TipoDocumento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public static Optional<TipoDocumento> de(String tipo) {
        String buscado = tipo == null ? "" : tipo.trim().toUpperCase();
        return Arrays.stream(values()).filter(conocido -> conocido.name().equals(buscado)).findFirst();
    }

    public abstract String normalizar(String valor);

    public abstract String motivoDelRechazo(String normalizado);

    public abstract String formatear(String normalizado);

    public boolean esValido(String normalizado) {
        return this.motivoDelRechazo(normalizado) == null;
    }

    public String etiqueta() {
        return this.etiqueta;
    }

    private static String sinSeparadores(String valor) {
        return valor == null ? "" : valor.trim().replaceAll("[\\s.\\-/]", "");
    }

    private static String digitos(int cantidad) {
        return cantidad == 1 ? "1 dígito" : cantidad + " dígitos";
    }

    private static String motivoDelRechazoDeClaveTributaria(String normalizado, String etiqueta) {
        if (normalizado.isEmpty()) {
            return "falta el número de " + etiqueta;
        }
        if (!normalizado.matches("\\d+")) {
            return "el " + etiqueta + " tiene caracteres que no son números";
        }
        if (normalizado.length() != 11) {
            return "el " + etiqueta + " tiene " + digitos(normalizado.length()) + " y debería tener 11";
        }
        int suma = 0;
        for (int i = 0; i < 10; i++) {
            suma += Character.getNumericValue(normalizado.charAt(i)) * PESOS_DEL_VERIFICADOR[i];
        }
        int resto = 11 - (suma % 11);
        int verificador = resto == 11 ? 0 : (resto == 10 ? 9 : resto);
        return verificador == Character.getNumericValue(normalizado.charAt(10))
                ? null
                : "el dígito verificador del " + etiqueta + " no es correcto";
    }

    private static String formatearClaveTributaria(String normalizado) {
        if (normalizado == null || !normalizado.matches("\\d{11}")) {
            return normalizado;
        }
        return normalizado.substring(0, 2) + "-" + normalizado.substring(2, 10) + "-" + normalizado.substring(10);
    }
}
