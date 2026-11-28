package ar.edu.utn.frba.ddsi.front.dto.registro;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.front.exceptions.RechazoDelServicioException;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;
import org.springframework.format.annotation.DateTimeFormat;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RegistroForm {

    public interface ConCuenta extends Default {
    }

    public static final int EDAD_MINIMA = 16;
    public static final int LARGO_MAXIMO_DE_CONTRASENIA = 72;
    private static final int EDAD_MAXIMA = 120;

    private String rol = "donante";
    private String tipoPersona = "humana";

    @NotBlank(message = "Elegí un nombre de usuario", groups = ConCuenta.class)
    @Size(min = 4, max = 30, message = "Entre 4 y 30 caracteres", groups = ConCuenta.class)
    @Pattern(regexp = "[a-z0-9._-]+", message = "Sólo minúsculas, números, punto, guion y guion bajo",
            groups = ConCuenta.class)
    private String usuario;

    @NotBlank(message = "El correo es obligatorio")
    private String email;

    @NotBlank(message = "La contraseña es obligatoria", groups = ConCuenta.class)
    @Size(min = 8, message = "Mínimo 8 caracteres", groups = ConCuenta.class)
    private String password;

    @NotBlank(message = "Repetí la contraseña", groups = ConCuenta.class)
    private String password2;

    @AssertTrue(message = "Tenés que aceptar los términos para crear la cuenta", groups = ConCuenta.class)
    private boolean aceptaTerminos;

    private String nombre;
    private String apellido;
    private String documento;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaDeNacimiento;
    private String genero;
    private String direccion;
    private String localidadDonante;
    private String provinciaDonante;
    private String codigoPostalDonante;

    private String razonSocial;
    private String tipoOrganizacion;
    private String rubro;
    private String cuit;
    private String representante;
    private List<RepresentanteForm> representantes = new ArrayList<>();

    private String razonSocialEntidad;
    private String tipoEntidad;
    private String calle;
    private String piso;
    private String localidad;
    private String provincia;
    private String codigoPostal;
    private String telefonoEntidad;
    // Por dónde se le avisa a la entidad a ese teléfono: WHATSAPP o SMS.
    private String canalTelefonoEntidad = "WHATSAPP";

    private String telefono;
    private String whatsapp;
    private String medioPredeterminado = "email";

    public boolean esEntidad() {
        return "entidad".equals(rol);
    }

    public boolean esPersonaHumana() {
        return !this.esEntidad() && "humana".equals(tipoPersona);
    }

    public boolean esPersonaJuridica() {
        return !this.esEntidad() && "juridica".equals(tipoPersona);
    }

    public TipoDeAlta tipoDeAlta() {
        if (this.esEntidad()) {
            return TipoDeAlta.ENTIDAD;
        }
        return this.esPersonaJuridica() ? TipoDeAlta.PERSONA_JURIDICA : TipoDeAlta.PERSONA_HUMANA;
    }

    public Map<String, String> datosFaltantes() {
        Map<String, String> faltan = new LinkedHashMap<>();
        if (email != null && !email.isBlank() && !ContactoEmail.esValido(email.trim())) {
            faltan.put("email", "Revisá el formato del correo");
        }
        faltan.putAll(this.tipoDeAlta().datosFaltantes(this));
        return faltan;
    }

    public Optional<CalleYNumero> calleYNumero() {
        return this.tipoDeAlta().direccion(this);
    }

    public CalleYNumero calleYNumeroObligatoria() {
        return this.calleYNumero().orElseThrow(() ->
                new RechazoDelServicioException("Escribí la calle y la altura, por ejemplo Av. Medrano 951", null));
    }

    public boolean laContraseniaEsDemasiadoLarga() {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length > LARGO_MAXIMO_DE_CONTRASENIA;
    }

    public boolean lasContraseniasCoinciden() {
        return password != null && password.equals(password2);
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol == null || rol.isBlank() ? "donante" : rol;
    }

    public String getTipoPersona() {
        return tipoPersona;
    }

    public void setTipoPersona(String tipoPersona) {
        this.tipoPersona = tipoPersona == null || tipoPersona.isBlank() ? "humana" : tipoPersona;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPassword2() {
        return password2;
    }

    public void setPassword2(String password2) {
        this.password2 = password2;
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

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public LocalDate getFechaDeNacimiento() {
        return fechaDeNacimiento;
    }

    public void setFechaDeNacimiento(LocalDate fechaDeNacimiento) {
        this.fechaDeNacimiento = fechaDeNacimiento;
    }

    public LocalDate nacimientoMasReciente() {
        return LocalDate.now().minusYears(EDAD_MINIMA);
    }

    public LocalDate nacimientoMasAntiguo() {
        return LocalDate.now().minusYears(EDAD_MAXIMA);
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getTipoOrganizacion() {
        return tipoOrganizacion;
    }

    public void setTipoOrganizacion(String tipoOrganizacion) {
        this.tipoOrganizacion = tipoOrganizacion;
    }

    public String getRubro() {
        return rubro;
    }

    public void setRubro(String rubro) {
        this.rubro = rubro;
    }

    public List<RepresentanteForm> getRepresentantes() {
        return representantes;
    }

    public void setRepresentantes(List<RepresentanteForm> representantes) {
        this.representantes = representantes;
    }

    public List<RepresentanteForm> representantesCargados() {
        return representantes.stream().filter(r -> r != null && !r.estaVacio()).toList();
    }

    public String getMedioPredeterminado() {
        return medioPredeterminado;
    }

    public void setMedioPredeterminado(String medioPredeterminado) {
        this.medioPredeterminado = medioPredeterminado;
    }

    public String getRazonSocialEntidad() {
        return razonSocialEntidad;
    }

    public void setRazonSocialEntidad(String razonSocialEntidad) {
        this.razonSocialEntidad = razonSocialEntidad;
    }

    public String getCalle() {
        return calle;
    }

    public void setCalle(String calle) {
        this.calle = calle;
    }

    public String getPiso() {
        return piso;
    }

    public void setPiso(String piso) {
        this.piso = piso;
    }

    public String getLocalidad() {
        return localidad;
    }

    public void setLocalidad(String localidad) {
        this.localidad = localidad;
    }

    public String getProvincia() {
        return provincia;
    }

    public void setProvincia(String provincia) {
        this.provincia = provincia;
    }

    public String getCodigoPostal() {
        return codigoPostal;
    }

    public void setCodigoPostal(String codigoPostal) {
        this.codigoPostal = codigoPostal;
    }

    public String getCanalTelefonoEntidad() {
        return canalTelefonoEntidad;
    }

    public void setCanalTelefonoEntidad(String canalTelefonoEntidad) {
        this.canalTelefonoEntidad = canalTelefonoEntidad;
    }

    public String getTelefonoEntidad() {
        return telefonoEntidad;
    }

    public void setTelefonoEntidad(String telefonoEntidad) {
        this.telefonoEntidad = telefonoEntidad;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getWhatsapp() {
        return whatsapp;
    }

    public void setWhatsapp(String whatsapp) {
        this.whatsapp = whatsapp;
    }

    public String getLocalidadDonante() {
        return localidadDonante;
    }

    public void setLocalidadDonante(String localidadDonante) {
        this.localidadDonante = localidadDonante;
    }

    public String getProvinciaDonante() {
        return provinciaDonante;
    }

    public void setProvinciaDonante(String provinciaDonante) {
        this.provinciaDonante = provinciaDonante;
    }

    public String getCodigoPostalDonante() {
        return codigoPostalDonante;
    }

    public void setCodigoPostalDonante(String codigoPostalDonante) {
        this.codigoPostalDonante = codigoPostalDonante;
    }

    public String getCuit() {
        return cuit;
    }

    public void setCuit(String cuit) {
        this.cuit = cuit;
    }

    public String getRepresentante() {
        return representante;
    }

    public void setRepresentante(String representante) {
        this.representante = representante;
    }

    public String getTipoEntidad() {
        return tipoEntidad;
    }

    public void setTipoEntidad(String tipoEntidad) {
        this.tipoEntidad = tipoEntidad;
    }

    public boolean isAceptaTerminos() {
        return aceptaTerminos;
    }

    public void setAceptaTerminos(boolean aceptaTerminos) {
        this.aceptaTerminos = aceptaTerminos;
    }
}
