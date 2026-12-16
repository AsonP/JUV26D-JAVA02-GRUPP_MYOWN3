package se.grupp.nosqlsok.config;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import io.github.cdimascio.dotenv.Dotenv;
import org.bson.Document;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

public class MongoConfig {

    private final MongoClient mongoClient;
    private final MongoDatabase database;

    public MongoConfig() {
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();

        String user = dotenv.get("MONGO_USER", "").trim();
        String password = dotenv.get("MONGO_PASSWORD", "").trim();
        String host = dotenv.get("MONGO_HOST", "localhost").trim();
        String port = dotenv.get("MONGO_PORT", "27017").trim();
        String dbName = dotenv.get("MONGO_DATABASE", "nosqlsok").trim();

        String uri;
        if (!user.isEmpty() && !password.isEmpty()) {
            String encodedUser = URLEncoder.encode(user, StandardCharsets.UTF_8);
            String encodedPass = URLEncoder.encode(password, StandardCharsets.UTF_8);
            uri = String.format(
                    "mongodb://%s:%s@%s:%s/?authSource=admin&directConnection=true",
                    encodedUser, encodedPass, host, port
            );
        } else {
            uri = String.format("mongodb://%s:%s/?directConnection=true", host, port);
        }

        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToClusterSettings(builder ->
                        builder.serverSelectionTimeout(3, TimeUnit.SECONDS))
                .build();

        this.mongoClient = MongoClients.create(settings);
        this.database = mongoClient.getDatabase(dbName);
    }

    public MongoDatabase getDatabase() {
        return database;
    }

    public boolean ping() {
        try {
            database.runCommand(new Document("ping", 1));
            database.listCollectionNames().first();
            return true;
        } catch (Exception e) {
            System.out.println("[VARNING] MongoDB-anslutning misslyckades: " + e.getMessage());
            return false;
        }
    }

    public void close() {
        if (mongoClient != null) {
            mongoClient.close();
        }
    }
}
