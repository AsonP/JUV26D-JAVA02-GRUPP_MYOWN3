package se.grupp.nosqlsok.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.SearchIndexModel;
import com.mongodb.client.model.SearchIndexType;
import com.mongodb.client.model.search.SearchPath;
import com.mongodb.client.model.search.VectorSearchOptions;
import org.bson.conversions.Bson;
import se.grupp.nosqlsok.model.Chunk;
import se.grupp.nosqlsok.model.Document;
import se.grupp.nosqlsok.model.SearchResult;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MongoRepository {

    private final MongoCollection<org.bson.Document> documentCollection;
    private final MongoCollection<org.bson.Document> chunkCollection;

    public MongoRepository(MongoDatabase database) {
        this.documentCollection = database.getCollection("documents");
        this.chunkCollection = database.getCollection("chunks");
    }

    public void ensureVectorIndex(int dimensions) {
        try {
            for (org.bson.Document index : chunkCollection.listSearchIndexes()) {
                if ("vector_index".equals(index.getString("name"))) {
                    return;
                }
            }

            org.bson.Document definition = new org.bson.Document("fields", List.of(
                    new org.bson.Document("type", "vector")
                            .append("path", "embedding")
                            .append("numDimensions", dimensions)
                            .append("similarity", "cosine")
            ));

            chunkCollection.createSearchIndexes(List.of(
                    new SearchIndexModel("vector_index", definition, SearchIndexType.vectorSearch())
            ));
        } catch (Exception ignored) {
            // Indexet kan redan vara under skapande eller hanteras via fallback
        }
    }

    public void save(Document doc) {
        org.bson.Document bson = new org.bson.Document()
                .append("filename", doc.getFilename())
                .append("path", doc.getPath())
                .append("content", doc.getContent())
                .append("hash", doc.getHash())
                .append("importedAt", doc.getImportedAt().toString());

        documentCollection.replaceOne(
                Filters.eq("filename", doc.getFilename()),
                bson,
                new ReplaceOptions().upsert(true)
        );
    }

    public void saveChunks(String filename, List<Chunk> chunks) {
        chunkCollection.deleteMany(Filters.eq("filename", filename));

        List<org.bson.Document> bsonChunks = new ArrayList<>();
        for (Chunk chunk : chunks) {
            if (chunk.getEmbedding() != null && !chunk.getEmbedding().isEmpty()) {
                bsonChunks.add(new org.bson.Document()
                        .append("filename", filename)
                        .append("chunkIndex", chunk.getIndex())
                        .append("text", chunk.getText())
                        .append("embedding", chunk.getEmbedding()));
            }
        }

        if (!bsonChunks.isEmpty()) {
            ensureVectorIndex(bsonChunks.get(0).getList("embedding", Double.class).size());
            chunkCollection.insertMany(bsonChunks);
        }
    }

    public List<SearchResult> vectorSearch(List<Double> queryVector, int limit) {
        try {
                int candidateLimit = limit * 3;
                Bson vectorSearchStage = Aggregates.vectorSearch(
                            SearchPath.fieldPath("embedding"),
                            queryVector,
                        "vector_index", candidateLimit,
                        VectorSearchOptions.approximateVectorSearchOptions(limit * 30L)
                );

            Bson projectStage = new org.bson.Document("$project", new org.bson.Document()
                    .append("filename", 1)
                    .append("documentName", 1)
                    .append("chunkIndex", 1)
                    .append("text", 1)
                    .append("score", new org.bson.Document("$meta", "vectorSearchScore")));

            List<SearchResult> results = new ArrayList<>();
            for (org.bson.Document doc : chunkCollection.aggregate(List.of(vectorSearchStage, projectStage))) {
                String filename = doc.getString("filename");
                if (filename == null) {
                    filename = doc.getString("documentName");
                }
                if (filename == null) {
                    continue;
                }

                results.add(new SearchResult(
                        filename,
                        doc.getInteger("chunkIndex", 0),
                        doc.getString("text"),
                        doc.getDouble("score") != null ? doc.getDouble("score") : 0.0
                ));

                if (results.size() == limit) {
                    break;
                }
            }
            if (!results.isEmpty()) {
                return results;
            }
        } catch (Exception ignored) {
            // Faller tillbaka till lokal cosinuslikhet om indexet håller på att byggas
        }

        return fallbackCosineSearch(queryVector, limit);
    }



    private List<SearchResult> fallbackCosineSearch(List<Double> queryVector, int limit) {
        List<SearchResult> scored = new ArrayList<>();
        for (org.bson.Document doc : chunkCollection.find()) {
            String filename = doc.getString("filename");
            if (filename == null) {
                filename = doc.getString("documentName");
            }
            if (filename == null) {
                continue;
            }

            List<Double> embedding = doc.getList("embedding", Double.class);
            if (embedding != null && embedding.size() == queryVector.size()) {
                double score = cosineSimilarity(queryVector, embedding);
                scored.add(new SearchResult(
                        filename,
                        doc.getInteger("chunkIndex", 0),
                        doc.getString("text"),
                        score
                ));
            }
        }
        scored.sort(Comparator.comparingDouble(SearchResult::getScore).reversed());
        return scored.stream().limit(limit).toList();
    }

    private double cosineSimilarity(List<Double> a, List<Double> b) {
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < a.size(); i++) {
            dot += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        return (normA == 0 || normB == 0) ? 0.0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    public List<Document> findAll() {
        List<Document> result = new ArrayList<>();
        for (org.bson.Document bson : documentCollection.find()) {
            String filename = bson.getString("filename");
            if (filename == null) {
                continue;
            }
            String path = bson.getString("path");
            String content = bson.getString("content");
            String hash = bson.getString("hash");

            LocalDateTime importedAt = LocalDateTime.now();
            try {
                String importedAtStr = bson.getString("importedAt");
                if (importedAtStr != null) {
                    importedAt = LocalDateTime.parse(importedAtStr);
                }
            } catch (Exception ignored) {
            }

            result.add(new Document(filename, path, content, hash, importedAt));
        }
        return result;
    }

    public long countChunks() {
        return collectionCount(chunkCollection);
    }

    private long collectionCount(MongoCollection<org.bson.Document> collection) {
        return collection.countDocuments();
    }
}
