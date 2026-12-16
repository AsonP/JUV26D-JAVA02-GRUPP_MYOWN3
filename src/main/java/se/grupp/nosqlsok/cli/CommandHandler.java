package se.grupp.nosqlsok.cli;

import se.grupp.nosqlsok.config.MongoConfig;
import se.grupp.nosqlsok.config.RedisConfig;
import se.grupp.nosqlsok.model.Document;
import se.grupp.nosqlsok.model.SearchResult;
import se.grupp.nosqlsok.repository.MongoRepository;
import se.grupp.nosqlsok.repository.RedisRepository;
import se.grupp.nosqlsok.service.ImportService;
import se.grupp.nosqlsok.service.SearchService;

import java.util.List;
import java.util.Scanner;

public class CommandHandler {

    private final Scanner scanner = new Scanner(System.in);
    private final ImportService importService = new ImportService();
    private final MongoConfig mongoConfig;
    private final RedisConfig redisConfig;
    private final SearchService searchService;

    private boolean redisConnected = false;
    private boolean mongoConnected = false;

    public CommandHandler() {
        this.mongoConfig = new MongoConfig();
        this.mongoConnected = mongoConfig.ping();

        this.redisConfig = new RedisConfig();
        this.redisConnected = redisConfig.ping();

        MongoRepository mongoRepository = this.mongoConnected
                ? new MongoRepository(mongoConfig.getDatabase())
                : null;

        RedisRepository redisRepository = this.redisConnected
                ? new RedisRepository(redisConfig.getJedis())
                : null;

        this.searchService = new SearchService(
                mongoRepository,
                this.mongoConnected,
                redisRepository,
                this.redisConnected
        );
    }

    public void start() {
        printMenu();

        while (true) {
            System.out.print("> ");
            String command = scanner.nextLine().trim();

            try {
                if (command.startsWith("import-file ")) {
                    handleImportFile(command);
                } else if (command.startsWith("import-dir ")) {
                    handleImportDirectory(command);
                } else if (command.equals("list")) {
                    handleList();
                } else if (command.startsWith("search ")) {
                    handleSearch(command);
                } else if (command.startsWith("show ")) {
                    handleShow(command);
                } else if (command.startsWith("vector-search ")) {
                    handleVectorSearch(command);
                } else if (command.equals("history")) {
                    handleHistory();
                } else if (command.equals("stats")) {
                    handleStats();
                } else if (command.equals("cache-info")) {
                    handleCacheInfo();
                } else if (command.equals("help")) {
                    printMenu();
                } else if (command.equals("status")) {
                    handleStatus();
                } else if (command.equals("exit")) {
                    mongoConfig.close();
                    redisConfig.close();
                    System.out.println("\nProgrammet avslutas.");
                    break;
                } else if (!command.isBlank()) {
                    System.out.println("\nOkänt kommando. Skriv help.");
                }
            } catch (Exception e) {
                System.out.println("\nFel: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("====================================================");
        System.out.println("                  NoSQL SÖK CLI");
        System.out.println("====================================================");
        System.out.println();
        System.out.println("Dokumenthantering");
        System.out.println("-----------------");
        System.out.println("  import-file <fil>");
        System.out.println("  import-dir  <katalog>");
        System.out.println("  list");
        System.out.println();
        System.out.println("Sökning");
        System.out.println("-------");
        System.out.println("  search <sökord>          Fulltextsökning");
        System.out.println("  show   <filnamn>         Visa dokument");
        System.out.println("  vector-search <fråga>    Semantisk sökning");
        System.out.println();
        System.out.println("Redis");
        System.out.println("-----");
        System.out.println("  history                  Sökhistorik");
        System.out.println("  stats                    Statistik");
        System.out.println("  cache-info               Cacheinformation");
        System.out.println();
        System.out.println("System");
        System.out.println("------");
        System.out.println("  help");
        System.out.println("  status");
        System.out.println("  exit");
        System.out.println("====================================================");
        System.out.println();
    }

    private void handleImportFile(String command) throws Exception {
        String path = command.substring(12).trim();
        Document document = importService.importFile(path);
        searchService.addDocument(document);
        this.mongoConnected = searchService.isMongoConnected();

        System.out.println("\n[INFO] Importerad: " + document.getFilename());
        if (mongoConnected) {
            System.out.println("[INFO] Sparad permanent i MongoDB.");
        }
    }

    private void handleImportDirectory(String command) throws Exception {
        String path = command.substring(11).trim();
        List<Document> documents = importService.importDirectory(path);
        documents.forEach(searchService::addDocument);
        this.mongoConnected = searchService.isMongoConnected();

        System.out.println();
        System.out.println("[INFO] Importerade " + documents.size() + " dokument.");
        System.out.println("[INFO] Totalt antal dokument: " + searchService.getDocumentCount());
        if (mongoConnected) {
            System.out.println("[INFO] Samtliga dokument sparade i MongoDB.");
        }
    }

    private void handleList() {
        List<Document> documents = searchService.getDocuments();

        System.out.println();
        System.out.println("====================================================");
        System.out.println("DOKUMENT");
        System.out.println("====================================================");
        System.out.println("Antal dokument: " + documents.size());
        System.out.println();

        for (Document document : documents) {
            System.out.println(" - " + document.getFilename());
        }

        System.out.println();
    }

    private void handleSearch(String command) {
        String query = command.substring(7).trim();
        List<Document> results = searchService.search(query);

        System.out.println();
        System.out.println("====================================================");
        System.out.println("FULLTEXTSÖKNING");
        System.out.println("====================================================");
        System.out.println("Sökterm: " + query);
        System.out.println("Träffar: " + results.size());

        for (Document document : results) {
            System.out.println();
            System.out.println("Dokument: " + document.getFilename());
            System.out.println("----------------------------------------------------");
            System.out.println(createPreview(document.getContent(), 500));
            System.out.println("----------------------------------------------------");
        }

        System.out.println();
    }

    private void handleShow(String command) {
        String filename = command.substring(5).trim();
        Document document = searchService.findByFilename(filename);

        if (document == null) {
            System.out.println("\nDokumentet hittades inte.");
            return;
        }

        System.out.println();
        System.out.println("====================================================");
        System.out.println("DOKUMENT");
        System.out.println("====================================================");
        System.out.println("Fil: " + document.getFilename());
        System.out.println("----------------------------------------------------");
        System.out.println(document.getContent());
        System.out.println("----------------------------------------------------");
        System.out.println("Tecken: " + document.getContent().length());
        System.out.println();
    }

    private void handleVectorSearch(String command) throws Exception {
        String query = command.substring(14).trim();
        List<SearchResult> results = searchService.vectorSearch(query);

        System.out.println();
        System.out.println("====================================================");
        System.out.println("VEKTORSÖKNING");
        System.out.println("====================================================");
        System.out.println("Fråga:   " + query);
        System.out.println("Träffar: " + results.size());

        for (SearchResult result : results) {
            System.out.println();
            System.out.printf("Dokument: %s (chunk #%d, likhet: %.4f)%n",
                    result.getFilename(), result.getChunkIndex(), result.getScore());
            System.out.println("----------------------------------------------------");
            System.out.println(result.getText().trim());
            System.out.println("----------------------------------------------------");
        }

        System.out.println();
    }

    private void handleHistory() {
        this.redisConnected = redisConfig.ping();

        System.out.println();
        System.out.println("====================================================");
        System.out.println("SÖKHISTORIK");
        System.out.println("====================================================");

        if (!redisConnected) {
            System.out.println("Redis är inte ansluten.");
            System.out.println();
            return;
        }

        List<String> history = searchService.getSearchHistory();
        if (history.isEmpty()) {
            System.out.println("Ingen sökhistorik sparad ännu.");
        } else {
            for (int i = 0; i < history.size(); i++) {
                System.out.println((i + 1) + ". " + history.get(i));
            }
        }
        System.out.println();
    }

    private void handleStats() {
        this.mongoConnected = mongoConfig.ping();
        this.redisConnected = redisConfig.ping();

        System.out.println();
        System.out.println("====================================================");
        System.out.println("STATISTIK");
        System.out.println("====================================================");
        System.out.println();
        System.out.println("Dokument inlästa: " + searchService.getDocumentCount());
        System.out.println("Antal sökningar: " + searchService.getSearchCount());
        System.out.println("Redis: " + (redisConnected ? "Ansluten" : "Ej ansluten"));
        System.out.println("MongoDB: " + (mongoConnected ? "Ansluten" : "Ej ansluten"));
        System.out.println();
    }

    private void handleCacheInfo() {
        this.redisConnected = redisConfig.ping();

        System.out.println();
        System.out.println("====================================================");
        System.out.println("CACHEINFORMATION");
        System.out.println("====================================================");
        System.out.println("Redis: " + (redisConnected ? "Ansluten" : "Ej ansluten"));

        if (redisConnected && searchService.getRedisRepository() != null) {
            RedisRepository repo = searchService.getRedisRepository();
            System.out.println("TTL (livslängd):     " + repo.getCacheTtlSeconds() + " sekunder");
            System.out.println("Cachade sökfrågor:   " + repo.getCachedQueryCount());
            System.out.println("Cache-träffar:       " + repo.getCacheHits());
            System.out.println("Cache-missar:        " + repo.getCacheMisses());
        }
        System.out.println();
    }

    private void handleStatus() {
        this.mongoConnected = mongoConfig.ping();
        this.redisConnected = redisConfig.ping();

        System.out.println();
        System.out.println("====================================================");
        System.out.println("SYSTEMSTATUS");
        System.out.println("====================================================");
        System.out.println("MongoDB: " + (mongoConnected ? "Ansluten" : "Ej ansluten"));
        System.out.println("Redis:   " + (redisConnected ? "Ansluten" : "Ej ansluten"));
        System.out.println();
    }

    private String createPreview(String content, int maxLength) {
        if (content == null) {
            return "";
        }
        if (content.length() <= maxLength) {
            return content;
        }
        return content.substring(0, maxLength) + "...";
    }
}
