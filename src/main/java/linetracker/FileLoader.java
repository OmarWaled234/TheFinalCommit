package linetracker;

import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads a file into a list of Line objects. */
public class FileLoader {

    /** If true, normalize() also lower-cases the text. Off by default. */
    public static boolean ignoreCase = false;

    /**
     * Loads every line of the file. Line numbers start at 1.
     * Throws IOException with a clear message if the file is missing, a folder, or unreadable.
     */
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

        // readAllLines handles \n, \r\n and \r line endings.
        List<String> rawLines;
        try {
            rawLines = Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (MalformedInputException e) {
            // Not valid UTF-8 (e.g. an old Windows file), so read it as Latin-1 instead.
            rawLines = Files.readAllLines(file, StandardCharsets.ISO_8859_1);
        }

        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < rawLines.size(); i++) {
            String text = rawLines.get(i);
            if (i == 0 && text.startsWith("﻿")) {
                text = text.substring(1); // drop the invisible byte-order mark some editors add
            }
            lines.add(new Line(i + 1, text, normalize(text)));
        }
        return lines;
    }

    /**
     * Cleans up a line for matching: trims both ends and turns runs of spaces/tabs into
     * one space. Example: "   int   x =  1; " becomes "int x = 1;".
     */
    public static String normalize(String text) {
        String result = text.trim().replaceAll("\\s+", " ");
        if (ignoreCase) {
            result = result.toLowerCase();
        }
        return result;
    }
}
