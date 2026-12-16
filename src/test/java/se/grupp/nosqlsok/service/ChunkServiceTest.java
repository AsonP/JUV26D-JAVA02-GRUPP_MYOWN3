package se.grupp.nosqlsok.service;

import org.junit.jupiter.api.Test;
import se.grupp.nosqlsok.model.Chunk;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChunkServiceTest {

    private final ChunkService chunkService = new ChunkService();

    @Test
    void createChunks_shortText_returnsSingleChunk() {
        String text = "Venedig är en stad byggd på öar och kanaler.";
        List<Chunk> chunks = chunkService.createChunks(text);

        assertEquals(1, chunks.size());
        assertEquals(0, chunks.get(0).getIndex());
        assertEquals(text, chunks.get(0).getText());
    }

    @Test
    void createChunks_longText_splitsIntoMultipleOverlappingChunks() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 250; i++) {
            sb.append("ord").append(i).append(" ");
        }

        List<Chunk> chunks = chunkService.createChunks(sb.toString());

        assertEquals(2, chunks.size());
        assertEquals(0, chunks.get(0).getIndex());
        assertEquals(1, chunks.get(1).getIndex());
        assertTrue(chunks.get(1).getText().contains("ord131"));
    }

    @Test
    void createChunks_emptyText_returnsEmptyList() {
        assertTrue(chunkService.createChunks("   ").isEmpty());
    }
}
