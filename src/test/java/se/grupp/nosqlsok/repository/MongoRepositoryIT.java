package se.grupp.nosqlsok.repository;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import se.grupp.nosqlsok.config.MongoConfig;
import se.grupp.nosqlsok.model.Chunk;
import se.grupp.nosqlsok.model.Document;
import se.grupp.nosqlsok.model.SearchResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MongoRepositoryIT {

    private static MongoConfig mongoConfig;
    private static MongoRepository mongoRepository;
    private static boolean connected;

    @BeforeAll
    static void setUp() {
        mongoConfig = new MongoConfig();
        connected = mongoConfig.ping();
        if (connected) {
            mongoRepository = new MongoRepository(mongoConfig.getDatabase());
        }
    }

    @AfterAll
    static void tearDown() {
        if (mongoConfig != null) {
            mongoConfig.close();
        }
    }

    @Test
    void saveAndFindAll_persistsDocumentInMongo() {
        Assumptions.assumeTrue(connected, "Hoppar över test – MongoDB är inte ansluten.");

        Document doc = new Document(
                "test-stad.txt",
                "dokument/test-stad.txt",
                "En teststad vid kusten.",
                "testhash123"
        );
        mongoRepository.save(doc);

        List<Document> all = mongoRepository.findAll();
        assertTrue(all.stream().anyMatch(d -> "test-stad.txt".equals(d.getFilename())));
    }

    @Test
    void saveChunksAndVectorSearch_returnsMatchingChunk() {
        Assumptions.assumeTrue(connected, "Hoppar över test – MongoDB är inte ansluten.");

        Chunk chunk = new Chunk(0, "En teststad vid kusten.", "test-stad.txt", List.of(0.1, 0.2, 0.3));
        mongoRepository.saveChunks("test-stad.txt", List.of(chunk));

        List<SearchResult> results = mongoRepository.vectorSearch(List.of(0.1, 0.2, 0.3), 1);
        assertFalse(results.isEmpty());
    }
}
