package ar.edu.utn.frba.ddsi.front.dto.registro;

public class RepresentanteForm {
    private String nombre;
    private String apellido;
    private String email;

    public boolean estaVacio() {
        return vacio(nombre) && vacio(apellido) && vacio(email);
    }

    private static boolean vacio(String valor) {
        return valor == null || valor.isBlank();
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
