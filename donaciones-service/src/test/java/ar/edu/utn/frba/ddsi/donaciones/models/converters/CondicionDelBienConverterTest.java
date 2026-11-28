package ar.edu.utn.frba.ddsi.donaciones.models.converters;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Durable;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donaciones.Perecedero;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// La columna guarda un nombre y al leerla vuelve el objeto que decide: la ida y la vuelta
// tienen que dar la misma condición.
class CondicionDelBienConverterTest {

    private final CondicionDelBienConverter converter = new CondicionDelBienConverter();

    @Test
    void elPerecederoVaYVuelve() {
        String columna = converter.convertToDatabaseColumn(new Perecedero());
        assertEquals("PERECEDERO", columna);
        assertInstanceOf(Perecedero.class, converter.convertToEntityAttribute(columna));
    }

    @Test
    void elDurableVaYVuelve() {
        String columna = converter.convertToDatabaseColumn(new Durable());
        assertEquals("DURABLE", columna);
        assertInstanceOf(Durable.class, converter.convertToEntityAttribute(columna));
    }

    @Test
    void sinCondicionNoHayColumnaNiObjeto() {
        assertNull(converter.convertToDatabaseColumn(null));
        assertNull(converter.convertToEntityAttribute(null));
    }

    @Test
    void unValorDesconocidoEnLaBaseSeRechazaDiciendoCual() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> converter.convertToEntityAttribute("REFRIGERADO"));
        assertTrue(error.getMessage().contains("REFRIGERADO"));
    }
}
