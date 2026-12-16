package se.grupp.nosqlsok.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SearchResultTest {

    @Test
    void searchResult_storesValuesAndSupportsJsonSerialization() throws Exception {
        SearchResult original = new SearchResult("marrakech.txt", 1, "Stad vid kanten av Sahara.", 0.82);

        assertEquals("marrakech.txt", original.getFilename());
        assertEquals(1, original.getChunkIndex());
        assertEquals("Stad vid kanten av Sahara.", original.getText());
        assertEquals(0.82, original.getScore(), 0.0001);

        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(original);
        SearchResult deserialized = mapper.readValue(json, SearchResult.class);

        assertEquals(original.getFilename(), deserialized.getFilename());
        assertEquals(original.getScore(), deserialized.getScore(), 0.0001);
    }
}
