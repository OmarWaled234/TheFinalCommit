package linetracker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class MappingExporter {
    public static String toText(List<LineMapping> mappings) {
        StringBuilder sb = new StringBuilder();
        for (LineMapping m : mappings) {
            sb.append(m).append("\n");
        }
        return sb.toString();
    }

    public static void print(List<LineMapping> mappings) {
        System.out.print(toText(mappings));
    }

    public static void save(List<LineMapping> mappings, String path) throws IOException {
        Files.writeString(Path.of(path), toText(mappings));
    }
}
