package linetracker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LineTrackerTest {
    private static List<Line> lines(String... texts) {
        List<Line> result = new ArrayList<>();
        for (int i = 0; i < texts.length; i++) {
            result.add(new Line(i + 1, texts[i], FileLoader.normalize(texts[i])));
        }
        return result;
    }

    private static String run(List<Line> oldLines, List<Line> newLines) {
        return MappingExporter.toText(new LineTracker().track(oldLines, newLines));
    }

    @Test
    void identicalFilesAreAllUnchanged() {
        assertEquals("1 -> 1 UNCHANGED\n2 -> 2 UNCHANGED\n",
                run(lines("int a = 1;", "int b = 2;"), lines("int a = 1;", "int b = 2;")));
    }

    @Test
    void insertedLineShiftsLaterLines() {
        assertEquals("1 -> 1 UNCHANGED\n2 -> 3 UNCHANGED\n- -> 2 ADDED\n",
                run(lines("int a = 1;", "int b = 2;"), lines("int a = 1;", "System.exit(0);", "int b = 2;")));
    }

    @Test
    void deletedLineMapsToMinusOne() {
        assertEquals("1 -> 1 UNCHANGED\n2 -> -1 DELETED\n3 -> 2 UNCHANGED\n",
                run(lines("int a = 1;", "launchMissiles();", "int b = 2;"), lines("int a = 1;", "int b = 2;")));
    }

    @Test
    void editedLineIsModified() {
        String out = run(lines("int total = count * price;"), lines("int total = count * unitPrice;"));
        assertEquals("1 -> 1 MODIFIED\n", out);
    }

    @Test
    void everyLineAppearsExactlyOnce() {
        List<Line> oldLines = lines("a();", "b();", "c();", "", "}", "d();");
        List<Line> newLines = lines("d();", "a();", "x();", "", "}", "c2();");
        List<LineMapping> result = new LineTracker().track(oldLines, newLines);

        Set<Integer> seenOld = new HashSet<>();
        Set<Integer> seenNew = new HashSet<>();
        for (LineMapping m : result) {
            if (m.oldLine != 0) assertTrue(seenOld.add(m.oldLine));
            for (int n : m.newLines) assertTrue(seenNew.add(n));
        }
        assertEquals(oldLines.size(), seenOld.size());
        assertEquals(newLines.size(), seenNew.size());
    }

    @Test
    void emptyFiles() {
        assertTrue(new LineTracker().track(lines(), lines()).isEmpty());
    }
}
