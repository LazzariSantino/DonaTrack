package ar.edu.utn.frba.ddsi.logistica.config;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import dev.morphia.Datastore;
import dev.morphia.Morphia;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MorphiaConfig {

    @Bean
    public MongoClient mongoClient(@Value("${mongodb.uri}") String uri) {
        return MongoClients.create(uri);
    }

    @Bean
    public Datastore datastore(MongoClient mongoClient, @Value("${mongodb.database}") String database) {
        Datastore datastore = Morphia.createDatastore(mongoClient, database);
        datastore.getMapper().mapPackage("ar.edu.utn.frba.ddsi.logistica.models.entities");
        datastore.ensureIndexes();
        return datastore;
    }
}
