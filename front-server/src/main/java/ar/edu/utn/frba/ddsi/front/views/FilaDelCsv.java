package ar.edu.utn.frba.ddsi.front.views;

import ar.edu.utn.frba.ddsi.common.padron.FilaDelPadron;

import java.util.List;

public record FilaDelCsv(int numero, FilaDelPadron fila, String error) {

    public static List<FilaDelCsv> leer(String contenido) {
        return FilaDelPadron.leer(contenido).stream()
                .map(fila -> new FilaDelCsv(fila.numero(), fila, fila.motivoDelRechazo()))
                .toList();
    }

    public boolean tieneError() {
        return error != null;
    }

    public String celda(int i) {
        List<String> celdas = fila.celdas();
        return i < celdas.size() && !celdas.get(i).isBlank() ? celdas.get(i) : "—";
    }

    public String nombre() {
        return this.celda(3);
    }

    public String documento() {
        String numero = this.celda(2).equals("—") ? "—" : fila.documentoFormateado();
        return this.celda(1).equals("—") ? numero : this.celda(1) + " " + numero;
    }

    public String correo() {
        return this.celda(4);
    }

    public String comoCsvConMotivo() {
        return String.join(",", fila.celdas()) + "," + (error == null ? "" : error);
    }
}
