package ar.edu.utn.frba.ddsi.donaciones.repositories.jpa;

import jakarta.persistence.Query;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

// Lo que se escribe en el buscador de donantes, separado en palabras. Cada palabra tiene que
// aparecer en el nombre, en el documento o en algún medio de contacto, en cualquier orden:
// "Vega Mateo" encuentra a Mateo Vega y "mateo vega 2107" se queda con los de ese DNI.
class CriterioDeBusqueda {
    private final List<String> palabras;

    CriterioDeBusqueda(String texto) {
        this.palabras = Arrays.stream(texto.trim().toLowerCase(Locale.ROOT).split("\\s+"))
                .filter(palabra -> !palabra.isEmpty())
                .toList();
    }

    String condiciones(String alias, String nombre, String documento) {
        StringBuilder jpql = new StringBuilder(" WHERE ").append(alias).append(".fechaBaja IS NULL");
        for (int i = 0; i < palabras.size(); i++) {
            jpql.append(" AND (")
                    .append("LOWER(").append(nombre).append(") LIKE :palabra").append(i);
            if (numero(palabras.get(i)) != null) {
                jpql.append(" OR ").append(documento).append(" LIKE :numero").append(i);
            }
            jpql.append(" OR EXISTS (SELECT 1 FROM Donante d JOIN d.contactosDisponibles c WHERE d.id = ")
                    .append(alias).append(".id AND LOWER(c.valor) LIKE :palabra").append(i).append("))");
        }
        return jpql.toString();
    }

    void completar(Query consulta) {
        for (int i = 0; i < palabras.size(); i++) {
            consulta.setParameter("palabra" + i, "%" + palabras.get(i) + "%");
            String numero = numero(palabras.get(i));
            if (numero != null) {
                consulta.setParameter("numero" + i, "%" + numero + "%");
            }
        }
    }

    // Los documentos se guardan sin separadores: "21.076.477" se busca como 21076477.
    private static String numero(String palabra) {
        if (!palabra.matches(".*\\d.*")) {
            return null;
        }
        return palabra.replaceAll("[^0-9a-z]", "").toUpperCase(Locale.ROOT);
    }
}
