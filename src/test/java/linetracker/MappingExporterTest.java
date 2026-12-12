package linetracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MappingExporterTest {
    @TempDir
    Path tmp;

    private final List<LineMapping> mappings = List.of(
            new LineMapping(1, 1, MappingType.UNCHANGED),
            new LineMapping(3, List.of(5, 6), MappingType.SPLIT),
            new LineMapping(4, 8, MappingType.MOVED),
            new LineMapping(7, List.of(), MappingType.DELETED),
            new LineMapping(0, 9, MappingType.ADDED));

    private final String expected =
            "1 -> 1 UNCHANGED\n"
            + "3 -> 5,6 SPLIT\n"
            + "4 -> 8 MOVED\n"
            + "7 -> -1 DELETED\n"
            + "- -> 9 ADDED\n";

    @Test
    void formatsEveryMappingType() {
        assertEquals(expected, MappingExporter.toText(mappings));
    }

    @Test
    void savesToFile() throws Exception {
        Path out = tmp.resolve("result.txt");
        MappingExporter.save(mappings, out.toString());
        assertEquals(expected, Files.readString(out));
    }
}
