package ar.edu.utn.frba.ddsi.front.dto.registro;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistroFormTest {

    @Test
    void unaPersonaHumanaCompletaNoDebeNada() {
        assertTrue(humana().datosFaltantes().isEmpty(), humana().datosFaltantes().toString());
    }

    @Test
    void unaPersonaHumanaVaciaDiceTodoLoQueFalta() {
        RegistroForm form = new RegistroForm();
        form.setEmail("ana@mail.com");

        assertEquals(Set.of("nombre", "apellido", "documento", "fechaDeNacimiento", "genero", "direccion",
                "localidadDonante", "provinciaDonante", "codigoPostalDonante"), form.datosFaltantes().keySet());
    }

    @Test
    void unaPersonaMenorDeDieciseisNoPuedeRegistrarse() {
        RegistroForm form = humana();
        form.setFechaDeNacimiento(LocalDate.now().minusYears(15));

        assertEquals("Tenés que tener al menos 16 años", form.datosFaltantes().get("fechaDeNacimiento"));
    }

    @Test
    void unaFechaDeNacimientoImposibleSeRechaza() {
        RegistroForm futura = humana();
        futura.setFechaDeNacimiento(LocalDate.now().plusDays(1));
        RegistroForm antigua = humana();
        antigua.setFechaDeNacimiento(LocalDate.of(1890, 1, 1));

        assertTrue(futura.datosFaltantes().containsKey("fechaDeNacimiento"));
        assertEquals("Revisá la fecha de nacimiento", antigua.datosFaltantes().get("fechaDeNacimiento"));
    }

    @Test
    void elDocumentoSeRevisaConLaReglaDelServicio() {
        RegistroForm form = humana();
        form.setDocumento("12345");

        assertEquals(Map.of("documento", "El DNI tiene 5 dígitos y debería tener entre 7 y 8"), form.datosFaltantes());
    }

    @Test
    void laDireccionTieneQueTraerLaAltura() {
        RegistroForm form = humana();
        form.setDireccion("Av. Medrano");

        assertEquals(Map.of("direccion", "Escribí la calle y la altura, por ejemplo Av. Medrano 951"), form.datosFaltantes());
    }

    @Test
    void unaPersonaJuridicaCompletaNoDebeNada() {
        assertTrue(juridica().datosFaltantes().isEmpty(), juridica().datosFaltantes().toString());
    }

    @Test
    void unaPersonaJuridicaVaciaDiceTodoLoQueFalta() {
        RegistroForm form = new RegistroForm();
        form.setTipoPersona("juridica");
        form.setEmail("org@mail.com");

        assertEquals(Set.of("razonSocial", "tipoOrganizacion", "rubro", "cuit"), form.datosFaltantes().keySet());
    }

    @Test
    void elCuitSeRevisaConLaReglaDelServicio() {
        RegistroForm form = juridica();
        form.setCuit("30-52235350-4");

        assertEquals(Map.of("cuit", "El dígito verificador del CUIT no es correcto"), form.datosFaltantes());
    }

    @Test
    void unaEntidadCompletaNoDebeNada() {
        assertTrue(entidad().datosFaltantes().isEmpty(), entidad().datosFaltantes().toString());
    }

    @Test
    void unaEntidadVaciaDiceTodoLoQueFalta() {
        RegistroForm form = new RegistroForm();
        form.setRol("entidad");
        form.setEmail("comedor@mail.com");

        assertEquals(Set.of("razonSocialEntidad", "tipoEntidad", "calle", "localidad", "provincia",
                "codigoPostal", "telefonoEntidad"), form.datosFaltantes().keySet());
    }

    @Test
    void unCorreoMalEscritoSeMarcaEnCualquierCamino() {
        RegistroForm form = entidad();
        form.setEmail("a@b");

        assertEquals(Map.of("email", "Revisá el formato del correo"), form.datosFaltantes());
    }

    @Test
    void cadaCaminoLeeLaDireccionDeSuCampo() {
        assertEquals(new CalleYNumero("Av. Medrano", 951), humana().calleYNumero().orElseThrow());
        assertEquals(new CalleYNumero("Av. Amancio Alcorta", 2340), entidad().calleYNumero().orElseThrow());
    }

    @Test
    void elTelefonoYElWhatsAppSeRevisanSiSeCargan() {
        RegistroForm form = humana();
        form.setTelefono("5555-1234");
        form.setWhatsapp("+54 9 11 5555-1234");

        assertEquals(Set.of("telefono"), form.datosFaltantes().keySet());
    }

    @Test
    void noSePuedeElegirComoPredeterminadoUnMedioVacio() {
        RegistroForm form = humana();
        form.setMedioPredeterminado("whatsapp");

        assertEquals("Cargá el WhatsApp para recibir los avisos por ahí", form.datosFaltantes().get("whatsapp"));
    }

    @Test
    void unRepresentanteDeOrganizacionNecesitaNombreApellidoYCorreo() {
        RegistroForm form = juridica();
        form.getRepresentantes().add(representante("Laura", null, "laura"));
        form.getRepresentantes().add(new RepresentanteForm());

        assertEquals(Map.of("representantes[0].apellido", "Falta el apellido",
                        "representantes[0].email", "Revisá el formato del correo"),
                form.datosFaltantes());
    }

    @Test
    void deUnRepresentanteDeEntidadSoloSePideElCorreo() {
        RegistroForm form = entidad();
        form.getRepresentantes().add(representante(null, null, "ana@comedor.org"));

        assertTrue(form.datosFaltantes().isEmpty(), form.datosFaltantes().toString());
    }

    static RepresentanteForm representante(String nombre, String apellido, String email) {
        RepresentanteForm representante = new RepresentanteForm();
        representante.setNombre(nombre);
        representante.setApellido(apellido);
        representante.setEmail(email);
        return representante;
    }

    static RegistroForm humana() {
        RegistroForm form = new RegistroForm();
        form.setEmail("ana@mail.com");
        form.setNombre("Ana");
        form.setApellido("Gómez");
        form.setDocumento("28.456.905");
        form.setFechaDeNacimiento(LocalDate.of(1995, 4, 12));
        form.setGenero("FEMENINO");
        form.setDireccion("Av. Medrano 951");
        form.setLocalidadDonante("Almagro");
        form.setProvinciaDonante("CABA");
        form.setCodigoPostalDonante("C1179");
        return form;
    }

    static RegistroForm juridica() {
        RegistroForm form = new RegistroForm();
        form.setTipoPersona("juridica");
        form.setEmail("org@mail.com");
        form.setRazonSocial("Distribuidora del Sur S.A.");
        form.setTipoOrganizacion("EMPRESA");
        form.setRubro("Alimentos");
        form.setCuit("30-71234567-1");
        form.setRepresentante("Juan Pérez");
        return form;
    }

    static RegistroForm entidad() {
        RegistroForm form = new RegistroForm();
        form.setRol("entidad");
        form.setEmail("comedor@mail.com");
        form.setRazonSocialEntidad("Comedor Los Girasoles");
        form.setTipoEntidad("COMEDOR");
        form.setCalle("Av. Amancio Alcorta 2340");
        form.setPiso("PB A");
        form.setLocalidad("Barracas");
        form.setProvincia("CABA");
        form.setCodigoPostal("C1283");
        form.setTelefonoEntidad("+54 11 4300-0000");
        return form;
    }
}
