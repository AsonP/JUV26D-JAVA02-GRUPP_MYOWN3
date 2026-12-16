package se.grupp.nosqlsok.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import se.grupp.nosqlsok.model.Document;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SearchServiceTest {

    private SearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new SearchService();
        searchService.addDocument(new Document(
                "marrakech.txt",
                "dokument/stader/marrakech.txt",
                "Marrakech ligger i Marocko nära Atlasbergen och Saharaöknen.",
                "hash1"
        ));
        searchService.addDocument(new Document(
                "venedig.md",
                "dokument/stader/venedig.md",
                "Venedig är byggd på öar med hundratals kanaler och broar.",
                "hash2"
        ));
    }

    @Test
    void addDocument_replacesDuplicateFilename() {
        searchService.addDocument(new Document(
                "venedig.md",
                "dokument/stader/venedig.md",
                "Uppdaterat innehåll om Venedig.",
                "hash3"
        ));

        assertEquals(2, searchService.getDocumentCount());
        assertEquals("Uppdaterat innehåll om Venedig.",
                searchService.findByFilename("venedig.md").getContent());
    }

    @Test
    void search_findsMatchingDocumentsCaseInsensitive() {
        List<Document> results = searchService.search("SAHARAÖKNEN");

        assertEquals(1, results.size());
        assertEquals("marrakech.txt", results.get(0).getFilename());
        assertEquals(1, searchService.getSearchCount());
    }

    @Test
    void findByFilename_returnsNullWhenMissing() {
        assertNull(searchService.findByFilename("finns-inte.txt"));
        assertNotNull(searchService.findByFilename("MARRAKECH.TXT"));
    }

    @Test
    void vectorSearch_withoutMongo_throwsClearException() {
        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                () -> searchService.vectorSearch("stad vid öken")
        );
        assertTrue(ex.getMessage().contains("MongoDB"));
    }
}
