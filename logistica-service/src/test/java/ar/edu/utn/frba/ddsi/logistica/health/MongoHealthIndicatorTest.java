package ar.edu.utn.frba.ddsi.logistica.health;

import com.mongodb.MongoSecurityException;
import com.mongodb.MongoCredential;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MongoHealthIndicatorTest {

    private final MongoClient mongoClient = mock(MongoClient.class);
    private final MongoDatabase base = mock(MongoDatabase.class);
    private final MongoHealthIndicator indicador = new MongoHealthIndicator(mongoClient, "logistica");

    @Test
    void estaArribaSiMongoRespondeAlPing() {
        when(mongoClient.getDatabase("logistica")).thenReturn(base);
        when(base.runCommand(any(Document.class))).thenReturn(new Document("ok", 1));

        assertEquals(Status.UP, indicador.health().getStatus());
    }

    @Test
    void estaCaidoSiMongoRechazaLasCredenciales() {
        when(mongoClient.getDatabase("logistica")).thenReturn(base);
        when(base.runCommand(any(Document.class))).thenThrow(new MongoSecurityException(
                MongoCredential.createCredential("donatrack", "admin", "x".toCharArray()), "Exception authenticating"));

        Health salud = indicador.health();

        assertEquals(Status.DOWN, salud.getStatus());
        assertTrue(salud.getDetails().get("error").toString().startsWith("MongoSecurityException"));
    }
}
