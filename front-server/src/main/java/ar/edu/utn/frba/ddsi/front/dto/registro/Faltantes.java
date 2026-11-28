package ar.edu.utn.frba.ddsi.front.dto.registro;

import ar.edu.utn.frba.ddsi.common.contactos.ContactoEmail;
import ar.edu.utn.frba.ddsi.common.contactos.NumeroDeTelefono;
import ar.edu.utn.frba.ddsi.common.documentos.TipoDocumento;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Faltantes {
    private final Map<String, String> porCampo = new LinkedHashMap<>();

    Faltantes exigir(String campo, String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            porCampo.put(campo, mensaje);
        }
        return this;
    }

    Faltantes exigirValor(String campo, Object valor, String mensaje) {
        if (valor == null) {
            porCampo.put(campo, mensaje);
        }
        return this;
    }

    Faltantes revisarNacimiento(String campo, LocalDate fecha, LocalDate masAntigua, LocalDate masReciente) {
        if (fecha != null && fecha.isAfter(masReciente)) {
            porCampo.put(campo, "Tenés que tener al menos " + RegistroForm.EDAD_MINIMA + " años");
        } else if (fecha != null && fecha.isBefore(masAntigua)) {
            porCampo.put(campo, "Revisá la fecha de nacimiento");
        }
        return this;
    }

    Faltantes revisarMediosDelDonante(RegistroForm form) {
        this.revisarTelefono("telefono", form.getTelefono());
        this.revisarTelefono("whatsapp", form.getWhatsapp());
        if ("telefono".equals(form.getMedioPredeterminado())) {
            this.exigir("telefono", form.getTelefono(), "Cargá el teléfono para recibir los avisos por SMS");
        }
        if ("whatsapp".equals(form.getMedioPredeterminado())) {
            this.exigir("whatsapp", form.getWhatsapp(), "Cargá el WhatsApp para recibir los avisos por ahí");
        }
        return this;
    }

    Faltantes revisarRepresentantes(List<RepresentanteForm> representantes, boolean conNombre) {
        for (int i = 0; i < representantes.size(); i++) {
            RepresentanteForm representante = representantes.get(i);
            if (representante == null || representante.estaVacio()) {
                continue;
            }
            String campo = "representantes[" + i + "].";
            if (conNombre) {
                this.exigir(campo + "nombre", representante.getNombre(), "Falta el nombre");
                this.exigir(campo + "apellido", representante.getApellido(), "Falta el apellido");
            }
            this.exigir(campo + "email", representante.getEmail(), "Falta el correo");
            if (representante.getEmail() != null && !representante.getEmail().isBlank()
                    && !ContactoEmail.esValido(representante.getEmail().trim())) {
                porCampo.put(campo + "email", "Revisá el formato del correo");
            }
        }
        return this;
    }

    private Faltantes revisarTelefono(String campo, String valor) {
        if (valor != null && !valor.isBlank() && !NumeroDeTelefono.esValido(valor)) {
            porCampo.put(campo, "Escribilo con el código de área, por ejemplo +54 11 5555-5555");
        }
        return this;
    }

    Faltantes exigirCalleYNumero(String campo, String valor) {
        if (valor == null || valor.isBlank()) {
            porCampo.put(campo, "La dirección es obligatoria");
        } else if (CalleYNumero.de(valor).isEmpty()) {
            porCampo.put(campo, "Escribí la calle y la altura, por ejemplo Av. Medrano 951");
        }
        return this;
    }

    Faltantes revisarDocumento(String campo, TipoDocumento tipo, String valor) {
        if (valor != null && !valor.isBlank()) {
            String motivo = tipo.motivoDelRechazo(tipo.normalizar(valor));
            if (motivo != null) {
                porCampo.put(campo, Character.toUpperCase(motivo.charAt(0)) + motivo.substring(1));
            }
        }
        return this;
    }

    Map<String, String> comoMapa() {
        return porCampo;
    }
}
