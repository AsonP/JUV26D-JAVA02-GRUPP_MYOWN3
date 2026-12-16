package se.grupp.nosqlsok.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class FileUtil {

    private FileUtil() {
    }

    public static String readFile(Path path)
            throws IOException {

        return Files.readString(path);
    }
}