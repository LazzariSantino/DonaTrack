package ar.edu.utn.frba.ddsi.common.padron;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.contactos.ContactoWhatsApp;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public record FilaDelPadron(int numero, List<String> celdas) {
    public static final int COLUMNAS = 6;
    private static final Set<String> PARTICULAS_DEL_APELLIDO = Set.of("de", "del", "la", "las", "los", "da", "di", "van", "von", "y");

    public static List<FilaDelPadron> leer(String contenido) {
        List<String> lineas = contenido.lines().toList();
        List<FilaDelPadron> filas = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            if (!lineas.get(i).isBlank()) {
                filas.add(de(i + 1, lineas.get(i)));
            }
        }
        return filas;
    }

    public static FilaDelPadron de(int numero, String linea) {
        return new FilaDelPadron(numero, Arrays.stream(linea.split(",", -1)).map(String::trim).toList());
    }

    public String motivoDelRechazo() {
        if (celdas.size() < COLUMNAS) {
            return "faltan columnas (tiene " + celdas.size() + " de " + COLUMNAS + ")";
        }
        Optional<TipoDePersona> persona = TipoDePersona.de(this.celda(0));
        if (persona.isEmpty()) {
            return "tipo de persona desconocido: '" + this.celda(0) + "'";
        }
        Optional<TipoDocumento> documento = this.tipoDeDocumento();
        if (documento.isEmpty()) {
            return "tipo de documento desconocido: '" + this.celda(1) + "'";
        }
        if (!persona.get().admite(documento.get())) {
            return "una persona jurídica se identifica con su CUIT, no con " + documento.get().etiqueta();
        }
        String motivoDelDocumento = documento.get().motivoDelRechazo(documento.get().normalizar(this.documento()));
        if (motivoDelDocumento != null) {
            return motivoDelDocumento;
        }
        if (this.nombre().isBlank()) {
            return "falta el nombre o la razón social";
        }
        if (!ContactoEmail.esValido(this.correo())) {
            return "correo inválido";
        }
        if (!this.telefono().isEmpty() && !ContactoWhatsApp.esValido(this.telefono())) {
            return "teléfono inválido";
        }
        return null;
    }

    public boolean esValida() {
        return this.motivoDelRechazo() == null;
    }

    public Optional<TipoDePersona> tipoDePersona() {
        return TipoDePersona.de(this.celda(0));
    }

    public Optional<TipoDocumento> tipoDeDocumento() {
        return TipoDocumento.de(this.celda(1));
    }

    public String documento() {
        return this.celda(2);
    }

    public String documentoFormateado() {
        return this.tipoDeDocumento()
                .filter(tipo -> tipo.esValido(tipo.normalizar(this.documento())))
                .map(tipo -> tipo.formatear(tipo.normalizar(this.documento())))
                .orElse(this.documento());
    }

    public String nombre() {
        return this.celda(3);
    }

    public String nombreDePila() {
        String[] palabras = this.palabrasDelNombre();
        return String.join(" ", Arrays.copyOfRange(palabras, 0, this.dondeEmpiezaElApellido(palabras)));
    }

    public String apellido() {
        String[] palabras = this.palabrasDelNombre();
        int inicio = this.dondeEmpiezaElApellido(palabras);
        return inicio == palabras.length ? null : String.join(" ", Arrays.copyOfRange(palabras, inicio, palabras.length));
    }

    private String[] palabrasDelNombre() {
        return this.nombre().trim().split("\\s+");
    }

    private int dondeEmpiezaElApellido(String[] palabras) {
        if (palabras.length < 2) {
            return palabras.length;
        }
        int inicio = palabras.length - 1;
        while (inicio > 1 && PARTICULAS_DEL_APELLIDO.contains(palabras[inicio - 1].toLowerCase())) {
            inicio--;
        }
        return inicio;
    }

    public String correo() {
        return this.celda(4);
    }

    public String telefono() {
        return this.celda(5).replaceAll("[^0-9+]", "");
    }

    private String celda(int indice) {
        return indice < celdas.size() ? celdas.get(indice) : "";
    }
}
