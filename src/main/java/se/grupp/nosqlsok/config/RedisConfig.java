package se.grupp.nosqlsok.config;

import io.github.cdimascio.dotenv.Dotenv;
import redis.clients.jedis.JedisPooled;

public class RedisConfig {

    private final JedisPooled jedis;
    private final String host;
    private final int port;

    public RedisConfig() {
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();

        this.host = dotenv.get("REDIS_HOST", "localhost").trim();
        this.port = Integer.parseInt(dotenv.get("REDIS_PORT", "6379").trim());
        this.jedis = new JedisPooled(this.host, this.port);
    }

    public JedisPooled getJedis() {
        return jedis;
    }

    public boolean ping() {
        try {
            return "PONG".equalsIgnoreCase(jedis.ping());
        } catch (Exception e) {
            return false;
        }
    }

    public void close() {
        if (jedis != null) {
            jedis.close();
        }
    }
}
