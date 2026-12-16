package se.grupp.nosqlsok.service;

import se.grupp.nosqlsok.model.Chunk;

import java.util.ArrayList;
import java.util.List;

public class ChunkService {

    private static final int CHUNK_SIZE = 150;
    private static final int OVERLAP = 20;
    private static final int MIN_LAST_CHUNK_WORDS = 40;

    public List<Chunk> createChunks(String text) {
        List<Chunk> chunks = new ArrayList<>();
        String[] words = text.trim().split("\\s+");

        if (words.length == 0 || (words.length == 1 && words[0].isEmpty())) {
            return chunks;
        }

        int index = 0;
        int chunkNumber = 0;

        while (index < words.length) {
            int remaining = words.length - index;

            // Om det som återstår är för kort, baka in det i föregående chunk istället
            if (remaining < MIN_LAST_CHUNK_WORDS && !chunks.isEmpty()) {
                Chunk previous = chunks.remove(chunks.size() - 1);
                StringBuilder merged = new StringBuilder(previous.getText().trim());
                for (int i = index; i < words.length; i++) {
                    merged.append(" ").append(words[i]);
                }
                chunks.add(new Chunk(previous.getIndex(), merged.toString()));
                break;
            }

            int end = Math.min(index + CHUNK_SIZE, words.length);
            StringBuilder chunkText = new StringBuilder();
            for (int i = index; i < end; i++) {
                chunkText.append(words[i]).append(" ");
            }

            chunks.add(new Chunk(chunkNumber++, chunkText.toString().trim()));
            index += (CHUNK_SIZE - OVERLAP);
        }

        return chunks;
    }
}
