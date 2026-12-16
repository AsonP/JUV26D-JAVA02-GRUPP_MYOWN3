package se.grupp.nosqlsok.service;

import se.grupp.nosqlsok.model.Document;
import se.grupp.nosqlsok.util.FileUtil;
import se.grupp.nosqlsok.util.HashUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class ImportService {

    /**
     * Importerar en enskild fil.
     */
    public Document importFile(String path)
            throws IOException {

        String content =
                FileUtil.readFile(Path.of(path));

        String hash =
                HashUtil.sha256(content);

        return new Document(
                Path.of(path)
                        .getFileName()
                        .toString(),
                path,
                content,
                hash
        );
    }

    /**
     * Importerar alla .txt- och .md-filer
     * i en katalog och dess underkataloger.
     */
    public List<Document> importDirectory(
            String directoryPath)
            throws IOException {

        List<Document> documents =
                new ArrayList<>();

        Path directory =
                Path.of(directoryPath);

        if (!Files.exists(directory)) {
            throw new IOException(
                    "Katalogen finns inte: "
                            + directoryPath);
        }

        if (!Files.isDirectory(directory)) {
            throw new IOException(
                    "Sökvägen är inte en katalog: "
                            + directoryPath);
        }

        try (Stream<Path> paths =
                     Files.walk(directory)) {

            paths.filter(Files::isRegularFile)
                    .filter(this::isSupportedFile)
                    .forEach(path -> {

                        try {

                            Document document =
                                    importFile(
                                            path.toString());

                            documents.add(document);

                            System.out.println(
                                    "Importerad: "
                                            + document.getFilename());

                        } catch (IOException e) {

                            System.out.println(
                                    "Kunde inte läsa fil: "
                                            + path);
                        }
                    });
        }

        return documents;
    }

    /**
     * Kontrollerar om filtypen stöds.
     */
    private boolean isSupportedFile(
            Path path) {

        String filename =
                path.getFileName()
                        .toString()
                        .toLowerCase();

        return filename.endsWith(".txt")
                || filename.endsWith(".md");
    }
}