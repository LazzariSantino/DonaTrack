package ar.edu.utn.frba.ddsi.logistica.health;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("mongo")
public class MongoHealthIndicator implements HealthIndicator {

    private final MongoClient mongoClient;
    private final String baseDeDatos;

    public MongoHealthIndicator(MongoClient mongoClient, @Value("${mongodb.database}") String baseDeDatos) {
        this.mongoClient = mongoClient;
        this.baseDeDatos = baseDeDatos;
    }

    @Override
    public Health health() {
        try {
            mongoClient.getDatabase(baseDeDatos).runCommand(new Document("ping", 1));
            return Health.up().withDetail("baseDeDatos", baseDeDatos).build();
        } catch (MongoException e) {
            return Health.down()
                    .withDetail("baseDeDatos", baseDeDatos)
                    .withDetail("error", e.getClass().getSimpleName() + ": " + e.getMessage())
                    .build();
        }
    }
}
