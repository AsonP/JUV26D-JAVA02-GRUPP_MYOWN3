package se.grupp.nosqlsok.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class SearchResult {

    private final String filename;
    private final int chunkIndex;
    private final String text;
    private final double score;

    @JsonCreator
    public SearchResult(
            @JsonProperty("filename") String filename,
            @JsonProperty("chunkIndex") int chunkIndex,
            @JsonProperty("text") String text,
            @JsonProperty("score") double score) {
        this.filename = filename;
        this.chunkIndex = chunkIndex;
        this.text = text;
        this.score = score;
    }

    public String getFilename() {
        return filename;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public String getText() {
        return text;
    }

    public double getScore() {
        return score;
    }
}
