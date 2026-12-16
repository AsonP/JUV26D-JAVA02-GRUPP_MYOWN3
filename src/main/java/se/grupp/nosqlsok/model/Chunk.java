package se.grupp.nosqlsok.model;

import java.util.List;

public class Chunk {

    private final int index;
    private final String text;
    private String filename;
    private List<Double> embedding;

    public Chunk(int index, String text) {
        this.index = index;
        this.text = text;
    }

    public Chunk(int index, String text, String filename, List<Double> embedding) {
        this.index = index;
        this.text = text;
        this.filename = filename;
        this.embedding = embedding;
    }

    public int getIndex() {
        return index;
    }

    public String getText() {
        return text;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public List<Double> getEmbedding() {
        return embedding;
    }

    public void setEmbedding(List<Double> embedding) {
        this.embedding = embedding;
    }
}
