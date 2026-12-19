package linetracker;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModifiedSplitMatcherTest {

    // Same rule as FileLoader: trim, and collapse runs of spaces/tabs into one space.
    private static String normalize(String text) {
        return text.trim().replaceAll("[ \\t]+", " ");
    }

    private static List<Line> lines(String... texts) {
        List<Line> out = new ArrayList<>();
        for (int i = 0; i < texts.length; i++) {
            out.add(new Line(i + 1, texts[i], normalize(texts[i])));
        }
        return out;
    }

    @Test
    void weightsAre60And40() {
        String a = "int total = price * qty;";
        String b = "int total = price * quantity;";
        double expected = 0.6 * Similarity.levenshteinSimilarity(a, b) + 0.4 * Similarity.cosine(a, b);
        assertEquals(expected, Similarity.combined(a, b), 1e-12);
        assertEquals(1.0, Similarity.combined(a, a), 1e-12);
    }

    @Test
    void levenshteinKnownValue() {
        assertEquals(3, Similarity.levenshteinDistance("kitten", "sitting"));
    }

    @Test
    void detectsModifiedLine() {
        List<Line> o = lines("int total = price * qty;", "return total;");
        List<Line> n = lines("int total = price * quantity;", "return total;");
        List<LineMapping> r = new ModifiedSplitMatcher().match(o, n, new ArrayList<>());
        // line 2 is UNCHANGED and would be claimed earlier; here it is also similar, so just check line 1
        LineMapping m = r.stream().filter(x -> x.oldLine == 1).findFirst().orElseThrow();
        assertEquals(MappingType.MODIFIED, m.type);
        assertEquals(List.of(1), m.newLines);
    }

    @Test
    void detectsSplitLine() {
        List<Line> o = lines("String result = compute(alpha, beta, gamma, delta);");
        List<Line> n = lines("String result = compute(alpha,", "beta, gamma,", "delta);");
        List<LineMapping> r = new ModifiedSplitMatcher().match(o, n, new ArrayList<>());
        assertEquals(1, r.size());
        assertEquals(MappingType.SPLIT, r.get(0).type);
        assertEquals(List.of(1, 2, 3), r.get(0).newLines);
    }

    @Test
    void ignoresUnrelatedLines() {
        List<Line> o = lines("import java.util.List;");
        List<Line> n = lines("System.out.println(\"done\");");
        assertTrue(new ModifiedSplitMatcher().match(o, n, new ArrayList<>()).isEmpty());
    }

    @Test
    void skipsLinesAlreadyMapped() {
        List<Line> o = lines("int x = 1;");
        List<Line> n = lines("int x = 1;", "int x = 2;");
        List<LineMapping> existing = new ArrayList<>();
        existing.add(new LineMapping(1, 1, MappingType.UNCHANGED));
        assertTrue(new ModifiedSplitMatcher().match(o, n, existing).isEmpty());
    }

    // Two old lines are equally similar to the new "compute(z)" line. Only the surroundings tell them
    // apart: the new line sits between start(); and finish();, exactly like old line 2.
    // New lines were inserted at the top, so by position alone old line 4 would look closer.
    @Test
    void contextDecidesBetweenEquallySimilarCandidates() {
        List<Line> o = lines("start();", "value = compute(x);", "finish();", "value = compute(y);", "end();");
        List<Line> n = lines("log(\"begin\");", "log(\"setup\");", "start();", "value = compute(z);", "finish();");
        List<LineMapping> exact = new ArrayList<>();
        exact.add(new LineMapping(1, 3, MappingType.UNCHANGED));
        exact.add(new LineMapping(3, 5, MappingType.UNCHANGED));

        List<LineMapping> withoutContext = new ModifiedSplitMatcher(0.60, 0.75, 5, 0.0).match(o, n, exact);
        assertEquals(1, withoutContext.size());
        assertEquals(4, withoutContext.get(0).oldLine);      // closest position wins the tie

        List<LineMapping> withContext = new ModifiedSplitMatcher().match(o, n, exact);
        assertEquals(1, withContext.size());
        assertEquals(2, withContext.get(0).oldLine);         // matching neighbours win
        assertEquals(List.of(4), withContext.get(0).newLines);
        assertEquals(MappingType.MODIFIED, withContext.get(0).type);
    }
}