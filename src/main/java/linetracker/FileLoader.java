package linetracker;

import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class FileLoader {
    public static boolean ignoreCase = false;

    public static List<Line> load(String path) throws IOException {
        if (path == null || path.isBlank()) {
            throw new IOException("No file path given");
        }
        Path file = Path.of(path);
        if (!Files.exists(file)) {
            throw new IOException("File not found: " + path);
        }
        if (Files.isDirectory(file)) {
            throw new IOException("Expected a file but got a folder: " + path);
        }
        if (!Files.isReadable(file)) {
            throw new IOException("Cannot read file: " + path);
        }

        List<String> rawLines;
        try {
            rawLines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (MalformedInputException e) {
            rawLines = Files.readAllLines(file, StandardCharsets.ISO_8859_1);
        }

        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < rawLines.size(); i++) {
            String text = rawLines.get(i);
            if (i == 0 && text.startsWith("﻿")) {
                text = text.substring(1);
            }
            lines.add(new Line(i + 1, text, normalize(text)));
        }
        return lines;
    }

    public static String normalize(String text) {
        String result = text.trim().replaceAll("\\s+", " ");
        if (ignoreCase) {
            result = result.toLowerCase();
        }
        return result;
    }
}
