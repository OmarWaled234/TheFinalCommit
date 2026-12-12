package linetracker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Turns mappings into text, one per line:
 *
 *   1 -> 1 UNCHANGED
 *   3 -> 5,6 SPLIT
 *   4 -> 8 MOVED
 *   7 -> -1 DELETED
 *   - -> 9 ADDED
 */
public class MappingExporter {

    public static String toText(List<LineMapping> mappings) {
        StringBuilder sb = new StringBuilder();
        for (LineMapping m : mappings) {
            sb.append(m).append("\n");
        }
        return sb.toString();
    }

    /** Prints the mappings to the console. */
    public static void print(List<LineMapping> mappings) {
        System.out.print(toText(mappings));
    }

    /** Saves the mappings to a text file. */
    public static void save(List<LineMapping> mappings, String path) throws IOException {
        Files.writeString(Path.of(path), toText(mappings));
    }
}
