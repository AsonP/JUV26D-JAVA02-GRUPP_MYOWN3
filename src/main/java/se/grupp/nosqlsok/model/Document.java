package se.grupp.nosqlsok.model;

import java.time.LocalDateTime;

public class Document {

    private String filename;
    private String path;
    private String content;
    private String hash;
    private LocalDateTime importedAt;

    public Document(String filename,
                    String path,
                    String content,
                    String hash) {
        this(filename, path, content, hash, LocalDateTime.now());
    }

    public Document(String filename,
                    String path,
                    String content,
                    String hash,
                    LocalDateTime importedAt) {
        this.filename = filename;
        this.path = path;
        this.content = content;
        this.hash = hash;
        this.importedAt = importedAt != null ? importedAt : LocalDateTime.now();
    }

    public String getFilename() {
        return filename;
    }

    public String getPath() {
        return path;
    }

    public String getContent() {
        return content;
    }

    public String getHash() {
        return hash;
    }

    public LocalDateTime getImportedAt() {
        return importedAt;
    }

    @Override
    public String toString() {
        return filename;
    }
}
