
package se.grupp.nosqlsok.service;

import io.github.cdimascio.dotenv.Dotenv;
import se.grupp.nosqlsok.model.Chunk;
import se.grupp.nosqlsok.model.Document;
import se.grupp.nosqlsok.model.SearchResult;
import se.grupp.nosqlsok.repository.MongoRepository;
import se.grupp.nosqlsok.repository.RedisRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SearchService {

    private final List<Document> documents = new ArrayList<>();
    private final MongoRepository mongoRepository;
    private final RedisRepository redisRepository;
    private final ChunkService chunkService;
    private final EmbeddingService embeddingService;
    private final double minVectorScore;

    private boolean mongoConnected;
    private boolean redisConnected;
    private int localSearchCount = 0;

    public SearchService() {
        this(null, false, null, false);
    }

    public SearchService(MongoRepository mongoRepository,
                         boolean mongoConnected,
                         RedisRepository redisRepository,
                         boolean redisConnected) {
        this.mongoRepository = mongoRepository;
        this.mongoConnected = mongoConnected;
        this.redisRepository = redisRepository;
        this.redisConnected = redisConnected;
        this.chunkService = new ChunkService();
        this.embeddingService = new EmbeddingService();

        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();
        this.minVectorScore = Double.parseDouble(
                dotenv.get("VECTOR_MIN_SCORE", "0.74").trim()
        );

        if (this.mongoConnected && this.mongoRepository != null) {
            loadFromMongo();
        }
    }

    private void loadFromMongo() {
        try {
            List<Document> savedDocs = mongoRepository.findAll();
            documents.clear();
            documents.addAll(savedDocs);
        } catch (Exception e) {
            System.out.println("[VARNING] Kunde inte läsa befintliga dokument från MongoDB: " + e.getMessage());
        }
    }

    public void addDocument(Document document) {
        documents.removeIf(d -> d.getFilename().equalsIgnoreCase(document.getFilename()));
        documents.add(document);

        if (redisConnected && redisRepository != null) {
            redisRepository.clearCache();
        }

        if (mongoConnected && mongoRepository != null) {
            try {
                mongoRepository.save(document);

                if (embeddingService.isAvailable()) {
                    List<Chunk> chunks = chunkService.createChunks(document.getContent());
                    for (Chunk chunk : chunks) {
                        chunk.setFilename(document.getFilename());
                        chunk.setEmbedding(embeddingService.embed(chunk.getText()));
                    }
                    mongoRepository.saveChunks(document.getFilename(), chunks);
                }
            } catch (Exception e) {
                System.out.println("[VARNING] Kunde inte skapa embeddings för " + document.getFilename() + ": " + e.getMessage());
            }
        }
    }

    public List<Document> search(String query) {
        localSearchCount++;
        if (redisConnected && redisRepository != null) {
            try {
                redisRepository.recordSearch("FULLTEXT", query);
            } catch (Exception e) {
                redisConnected = false;
            }
        }

        return documents.stream()
                .filter(document ->
                        document.getContent()
                                .toLowerCase()
                                .contains(query.toLowerCase()))
                .toList();
    }

    public List<SearchResult> vectorSearch(String query) throws Exception {
        localSearchCount++;

        if (redisConnected && redisRepository != null) {
            try {
                redisRepository.recordSearch("VECTOR", query);
                List<SearchResult> cached = redisRepository.getCachedVectorSearch(query);
                if (cached != null) {
                    System.out.println("[CACHE HIT] Hämtade resultat från Redis.");
                    return cached;
                }
            } catch (Exception e) {
                redisConnected = false;
            }
        }

        if (!mongoConnected || mongoRepository == null) {
            throw new IllegalStateException("MongoDB är inte ansluten.");
        }
        if (!embeddingService.isAvailable()) {
            throw new IllegalStateException("Ollama svarar inte.");
        }

        List<Double> queryVector = embeddingService.embed(query);
        List<SearchResult> results = mongoRepository.vectorSearch(queryVector, 3).stream()
                .filter(r -> r.getScore() >= minVectorScore)
                .toList();

        if (redisConnected && redisRepository != null) {
            try {
                redisRepository.cacheVectorSearch(query, results);
            } catch (Exception e) {
                redisConnected = false;
            }
        }

        return results;
    }

    public List<String> getSearchHistory() {
        if (redisConnected && redisRepository != null) {
            try {
                return redisRepository.getSearchHistory(10);
            } catch (Exception e) {
                redisConnected = false;
            }
        }
        return Collections.emptyList();
    }

    public List<Document> getDocuments() {
        return documents;
    }

    public Document findByFilename(String filename) {
        return documents.stream()
                .filter(document ->
                        document.getFilename().equalsIgnoreCase(filename))
                .findFirst()
                .orElse(null);
    }

    public int getDocumentCount() {
        return documents.size();
    }

    public long getSearchCount() {
        if (redisConnected && redisRepository != null) {
            try {
                return redisRepository.getTotalSearches();
            } catch (Exception e) {
                redisConnected = false;
            }
        }
        return localSearchCount;
    }

    public RedisRepository getRedisRepository() {
        return redisRepository;
    }

    public boolean isMongoConnected() {
        return mongoConnected;
    }

    public boolean isRedisConnected() {
        return redisConnected;
    }
}
