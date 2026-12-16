package se.grupp.nosqlsok.repository;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import se.grupp.nosqlsok.config.RedisConfig;
import se.grupp.nosqlsok.model.SearchResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RedisRepositoryIT {

    private static RedisConfig redisConfig;
    private static RedisRepository redisRepository;
    private static boolean connected;

    @BeforeAll
    static void setUp() {
        redisConfig = new RedisConfig();
        connected = redisConfig.ping();
        if (connected) {
            redisRepository = new RedisRepository(redisConfig.getJedis());
        }
    }

    @AfterAll
    static void tearDown() {
        if (redisConfig != null) {
            redisConfig.close();
        }
    }

    @Test
    void recordSearchAndHistory_storesQueryInRedis() {
        Assumptions.assumeTrue(connected, "Hoppar över test – Redis är inte ansluten.");

        redisRepository.recordSearch("TEST", "testfråga-integration");
        List<String> history = redisRepository.getSearchHistory(5);

        assertFalse(history.isEmpty());
        assertEquals("[TEST] testfråga-integration", history.get(0));
    }

    @Test
    void cacheVectorSearch_returnsCachedResults() {
        Assumptions.assumeTrue(connected, "Hoppar över test – Redis är inte ansluten.");

        List<SearchResult> results = List.of(
                new SearchResult("marrakech.txt", 0, "Stad vid öken.", 0.85)
        );
        redisRepository.cacheVectorSearch("test-cache-fråga", results);

        List<SearchResult> cached = redisRepository.getCachedVectorSearch("test-cache-fråga");
        assertNotNull(cached);
        assertEquals(1, cached.size());
        assertEquals("marrakech.txt", cached.get(0).getFilename());
    }
}
