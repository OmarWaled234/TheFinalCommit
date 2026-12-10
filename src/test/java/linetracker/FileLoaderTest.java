package linetracker;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FileLoaderTest {
    @TempDir
    Path tmp;

    @AfterEach
    void reset() {
        FileLoader.ignoreCase = false;
    }

    private String write(String content) throws IOException {
        Path file = tmp.resolve("test.java");
        Files.writeString(file, content);
        return file.toString();
    }

    @Test
    void keepsLineNumbersAndOriginalText() throws IOException {
        List<Line> lines = FileLoader.load(write("int x;\n  int   y = 2;\n}\n"));
        assertEquals(3, lines.size());
        assertEquals(2, lines.get(1).number);
        assertEquals("  int   y = 2;", lines.get(1).text);
        assertEquals("int y = 2;", lines.get(1).normalized);
    }

    @Test
    void keepsBlankLines() throws IOException {
        List<Line> lines = FileLoader.load(write("a\n\nb"));
        assertEquals(3, lines.size());
        assertEquals("", lines.get(1).text);
    }

    @Test
    void emptyFileHasNoLines() throws IOException {
        assertEquals(0, FileLoader.load(write("")).size());
    }

    @Test
    void handlesWindowsLineEndings() throws IOException {
        List<Line> lines = FileLoader.load(write("one\r\ntwo\r\n"));
        assertEquals(2, lines.size());
        assertEquals("two", lines.get(1).text);
    }

    @Test
    void readsNonUtf8Files() throws IOException {
        Path file = tmp.resolve("latin.java");
        Files.write(file, "// café".getBytes(StandardCharsets.ISO_8859_1));
        assertEquals("// café", FileLoader.load(file.toString()).get(0).text);
    }

    @Test
    void dropsByteOrderMark() throws IOException {
        assertEquals("hi", FileLoader.load(write("﻿hi")).get(0).text);
    }

    @Test
    void missingFileGivesClearError() {
        IOException e = assertThrows(IOException.class, () -> FileLoader.load("no/such/file.java"));
        assertTrue(e.getMessage().startsWith("File not found"));
    }

    @Test
    void folderIsRejected() {
        IOException e = assertThrows(IOException.class, () -> FileLoader.load(tmp.toString()));
        assertTrue(e.getMessage().contains("folder"));
    }

    @Test
    void emptyPathIsRejected() {
        assertThrows(IOException.class, () -> FileLoader.load(""));
        assertThrows(IOException.class, () -> FileLoader.load(null));
    }

    @Test
    void normalizeTrimsAndCollapsesSpaces() {
        assertEquals("int x = 1;", FileLoader.normalize("\t int  x =\t1;  "));
    }

    @Test
    void normalizeCanIgnoreCase() {
        FileLoader.ignoreCase = true;
        assertEquals("select * from t", FileLoader.normalize("SELECT * FROM T"));
    }
}
