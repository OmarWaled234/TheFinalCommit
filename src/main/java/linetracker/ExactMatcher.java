package linetracker;

import java.util.ArrayList;
import java.util.List;

/*
 * UNCHANGED and MOVED lines (exact text matches only).
 *
 *   List<LineMapping> mappings = new ArrayList<>();
 *   ExactMatcher.addMatches(oldLines, newLines, mappings);
 *   // then the similarity matcher adds MODIFIED / SPLIT for old lines not in the list yet
 *
 * anything already in mappings when this runs is left alone
 */
public final class ExactMatcher {

    private ExactMatcher() {
    }

    public static List<LineMapping> match(List<Line> oldLines, List<Line> newLines) {
        List<LineMapping> out = new ArrayList<>();
        addMatches(oldLines, newLines, out);
        return out;
    }

    // appends one mapping per matched old line, sorted by old line
    public static void addMatches(List<Line> oldLines, List<Line> newLines, List<LineMapping> mappings) {
        int oldCount = oldLines.size(), newCount = newLines.size();
        MatchState st = new MatchState(oldCount, newCount);

        // lock whatever an earlier stage already placed
        for (LineMapping m : mappings) {
            if (m.oldLine >= 1 && m.oldLine <= oldCount) st.lockOld(m.oldLine);
            for (int n : m.newLines) {
                if (n >= 1 && n <= newCount) {
                    st.lockNew(n);
                }
            }
        }

        UnchangedLineMatcher.match(oldLines, newLines, st);
        MovedLineDetector.detect(oldLines, newLines, st);

        for (int old = 1; old <= st.oldCount(); old++) {
            MappingType type = st.typeOf(old);
            if (type == null) continue;
            mappings.add(new LineMapping(old, st.newLineFor(old), type));
        }
    }
}
