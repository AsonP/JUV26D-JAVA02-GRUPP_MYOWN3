package se.grupp.nosqlsok.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.cdimascio.dotenv.Dotenv;
import redis.clients.jedis.JedisPooled;
import se.grupp.nosqlsok.model.SearchResult;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class RedisRepository {

    private static final String HISTORY_KEY = "nosqlsok:history";
    private static final String CACHE_PREFIX = "nosqlsok:cache:";
    private static final String STATS_SEARCHES_KEY = "nosqlsok:stats:searches";
    private static final String STATS_HITS_KEY = "nosqlsok:stats:cache_hits";
    private static final String STATS_MISSES_KEY = "nosqlsok:stats:cache_misses";

    private final JedisPooled jedis;
    private final ObjectMapper objectMapper;
    private final long cacheTtlSeconds;

    public RedisRepository(JedisPooled jedis) {
        this.jedis = jedis;
        this.objectMapper = new ObjectMapper();

        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();

        this.cacheTtlSeconds = Long.parseLong(
                dotenv.get("CACHE_TTL_SECONDS", "300").trim()
        );
    }

    public void recordSearch(String type, String query) {
        String entry = "[" + type + "] " + query;
        jedis.lpush(HISTORY_KEY, entry);
        jedis.ltrim(HISTORY_KEY, 0, 19); // Behåll de 20 senaste sökningarna
        jedis.incr(STATS_SEARCHES_KEY);
    }

    public List<String> getSearchHistory(int limit) {
        List<String> history = jedis.lrange(HISTORY_KEY, 0, limit - 1);
        return history != null ? history : Collections.emptyList();
    }

    public List<SearchResult> getCachedVectorSearch(String query) {
        try {
            String key = buildCacheKey(query);
            String json = jedis.get(key);
            if (json == null) {
                jedis.incr(STATS_MISSES_KEY);
                return null;
            }
            jedis.incr(STATS_HITS_KEY);
            return objectMapper.readValue(json, new TypeReference<List<SearchResult>>() {});
        } catch (Exception e) {
            return null;
        }
    }

    public void cacheVectorSearch(String query, List<SearchResult> results) {
        try {
            String key = buildCacheKey(query);
            String json = objectMapper.writeValueAsString(results);
            jedis.setex(key, cacheTtlSeconds, json);
        } catch (Exception ignored) {
        }
    }

    public void clearCache() {
        try {
            Set<String> keys = jedis.keys(CACHE_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                jedis.del(keys.toArray(new String[0]));
            }
        } catch (Exception ignored) {
        }
    }

    public long getTotalSearches() {
        return getLongStat(STATS_SEARCHES_KEY);
    }

    public long getCacheHits() {
        return getLongStat(STATS_HITS_KEY);
    }

    public long getCacheMisses() {
        return getLongStat(STATS_MISSES_KEY);
    }

    public int getCachedQueryCount() {
        Set<String> keys = jedis.keys(CACHE_PREFIX + "*");
        return keys != null ? keys.size() : 0;
    }

    public long getCacheTtlSeconds() {
        return cacheTtlSeconds;
    }

    private long getLongStat(String key) {
        String val = jedis.get(key);
        return val != null ? Long.parseLong(val) : 0L;
    }

    private String buildCacheKey(String query) {
        return CACHE_PREFIX + "vector:" + query.trim().toLowerCase();
    }
}

