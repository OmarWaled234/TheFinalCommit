package linetracker;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExactMatcherTest {

    private static List<Line> lines(String... text) {
        List<Line> out = new ArrayList<>();
        int num = 1;
        for (String s : text) {
            out.add(new Line(num++, s, FileLoader.normalize(s)));
        }
        return out;
    }

    // slot k = new line for old line k+1, -1 if it got nothing
    private static int[] asArray(List<LineMapping> mappings, int oldCount) {
        int[] arr = new int[oldCount];
        Arrays.fill(arr, -1);
        for (LineMapping m : mappings) arr[m.oldLine - 1] = m.newLines.get(0);
        return arr;
    }

    private static long count(List<LineMapping> mappings, MappingType type) {
        long c = 0;
        for (LineMapping m : mappings) {
            if (m.type == type) c++;
        }
        return c;
    }

    @Test
    void identicalFilesMapOneToOne() {
        List<Line> a = lines("int a = 1;", "int b = 2;", "return a + b;");
        List<LineMapping> res = ExactMatcher.match(a, a);
        assertArrayEquals(new int[]{1, 2, 3}, asArray(res, 3));
        assertEquals(3, count(res, MappingType.UNCHANGED));
    }

    @Test
    void insertedLinesShiftTheRestDown() {
        List<Line> before = lines("int a = 1;", "int b = 2;", "return a + b;");
        List<Line> after = lines("// header", "// more header", "int a = 1;", "int b = 2;", "return a + b;");
        assertArrayEquals(new int[]{3, 4, 5}, asArray(ExactMatcher.match(before, after), 3));
    }

    @Test
    void deletedLineGetsNoMapping() {
        List<LineMapping> got = ExactMatcher.match(
                lines("int a = 1;", "log(\"debug\");", "int b = 2;"),
                lines("int a = 1;", "int b = 2;"));
        assertArrayEquals(new int[]{1, -1, 2}, asArray(got, 3));
        assertEquals(2, got.size());
    }

    @Test
    void whitespaceOnlyChangesStillCountAsUnchanged() {
        List<Line> a = lines("if (x) {", "  y = 1;", "}");
        List<Line> b = lines("if (x) {", "        y   =   1;", "}");
        assertArrayEquals(new int[]{1, 2, 3}, asArray(ExactMatcher.match(a, b), 3));
    }

    @Test
    void movedMethodIsDetectedAsAMove() {
        List<Line> a = lines(
                "class A {",
                "void first() {",
                "doFirst();",
                "}",
                "void second() {",
                "doSecond();",
                "}",
                "}");
        List<Line> b = lines(
                "class A {",
                "void second() {",
                "doSecond();",
                "}",
                "void first() {",
                "doFirst();",
                "}",
                "}");
        List<LineMapping> m = ExactMatcher.match(a, b);
        assertArrayEquals(new int[]{1, 5, 6, 7, 2, 3, 4, 8}, asArray(m, 8));
        // only one method can stay in order, the other one has to be the move
        assertEquals(3, count(m, MappingType.MOVED));
    }

    @Test
    void movedLineIsPairedWithTheRightDuplicateUsingItsBlock() {
        List<Line> a = lines("setup();", "int total = 0;", "total += price;", "save(total);", "cleanup();");
        // the lone "int total = 0;" at the top is the decoy
        List<Line> b = lines("int total = 0;", "setup();", "cleanup();", "int total = 0;", "total += price;", "save(total);");
        int[] r = asArray(ExactMatcher.match(a, b), 5);
        assertEquals(4, r[1]);
        assertEquals(5, r[2]);
        assertEquals(6, r[3]);
    }

    @Test
    void loneTrivialLinesAreNotMovedOnTheirOwn() {
        List<Line> a = lines("}", "alpha();", "beta();");
        List<Line> b = lines("alpha();", "beta();", "gamma();", "}");
        assertArrayEquals(new int[]{-1, 1, 2}, asArray(ExactMatcher.match(a, b), 3));
    }

    @Test
    void emptyFilesWork() {
        assertTrue(ExactMatcher.match(lines(), lines()).isEmpty());
        assertTrue(ExactMatcher.match(lines("a();", "b();"), lines()).isEmpty());
    }

    @Test
    void mappingsAreInOldLineOrderAndPrintInTheSharedFormat() {
        List<LineMapping> m = ExactMatcher.match(lines("alpha();", "beta();"), lines("beta();", "alpha();"));
        assertEquals(1, m.get(0).oldLine);
        assertEquals(2, m.get(1).oldLine);

        String text = MappingExporter.toText(m);
        assertTrue(text.contains("1 -> 2 "));
        assertTrue(text.contains("2 -> 1 "));
    }

    @Test
    void linesAlreadyInTheListAreLeftAlone() {
        List<Line> a = lines("a();", "b();", "c();");
        List<Line> b = lines("a();", "b();", "c();");
        List<LineMapping> mappings = new ArrayList<>();
        mappings.add(new LineMapping(2, List.of(3), MappingType.MODIFIED));
        ExactMatcher.addMatches(a, b, mappings);

        assertEquals(MappingType.MODIFIED, mappings.get(0).type);
        int[] r = asArray(mappings, 3);
        assertEquals(1, r[0]);
        assertEquals(3, r[1]);
        assertEquals(-1, r[2]);   // new 3 was already taken by the MODIFIED entry
    }

    @Test
    void largeFileDoesNotOverflowOrHang() {
        int size = 20_000;
        String[] old = new String[size];
        String[] neu = new String[size + 1];
        neu[0] = "// new first line";
        for (int i = 0; i < size; i++) {
            old[i] = "stmt" + i + "();";
            neu[i + 1] = old[i];
        }
        List<LineMapping> m = ExactMatcher.match(lines(old), lines(neu));
        assertEquals(20_000, count(m, MappingType.UNCHANGED));
        assertEquals(20_000, asArray(m, 20_000)[19_998]);
    }

    @Test
    void lisKeepsTheLongestOrderedChain() {
        List<int[]> pairs = List.of(new int[]{0, 3}, new int[]{1, 0}, new int[]{2, 1}, new int[]{3, 2});
        List<int[]> chain = UnchangedLineMatcher.longestIncreasingByNew(pairs);
        assertEquals(3, chain.size());
        assertEquals(1, chain.get(0)[0]);
    }
}
