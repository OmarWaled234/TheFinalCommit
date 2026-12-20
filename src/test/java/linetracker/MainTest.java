package linetracker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {
    @TempDir
    Path dir;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return Main.run(args, new PrintStream(out, true), new PrintStream(err, true));
    }

    private String file(String name, String content) throws IOException {
        Path p = dir.resolve(name);
        Files.writeString(p, content);
        return p.toString();
    }

    @Test
    void printsMappings() throws IOException {
        int code = run(file("a.txt", "x\n"), file("b.txt", "y\n"));
        assertEquals(0, code);
        assertTrue(out.toString().contains("1 -> -1 DELETED"));
        assertTrue(out.toString().contains("- -> 1 ADDED"));
    }

    @Test
    void savesWithOutputOption() throws IOException {
        String saved = dir.resolve("out.txt").toString();
        assertEquals(0, run(file("a.txt", "x\n"), file("b.txt", "x\n"), "-o", saved));
        assertEquals(out.toString().replace("Saved to " + saved + System.lineSeparator(), ""),
                Files.readString(Path.of(saved)));
    }

    @Test
    void missingFileGivesError() throws IOException {
        assertEquals(1, run(file("a.txt", "x"), dir.resolve("nope.txt").toString()));
        assertTrue(err.toString().contains("File not found"));
    }

    @Test
    void wrongArgumentsShowUsage() {
        assertEquals(2, run("only-one.txt"));
        assertTrue(err.toString().contains("Usage"));
        assertEquals(2, run("a", "b", "--bogus"));
        assertEquals(2, run("a", "b", "-o"));
    }

    @Test
    void helpPrintsUsage() {
        assertEquals(0, run("--help"));
        assertTrue(out.toString().contains("Usage"));
    }
}
