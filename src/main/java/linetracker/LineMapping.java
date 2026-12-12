package linetracker;

import java.util.ArrayList;
import java.util.List;

/**
 * One result of the matching: an old line and the new line(s) it became.
 *
 * Examples:
 *   old 4 -> new 8        new LineMapping(4, 8, MappingType.MOVED)
 *   old 3 -> new 5 and 6  new LineMapping(3, List.of(5, 6), MappingType.SPLIT)
 *   old 7 was deleted     new LineMapping(7, List.of(), MappingType.DELETED)
 *   new 9 was added       new LineMapping(0, 9, MappingType.ADDED)
 *
 * oldLine is 0 when there is no old line (ADDED).
 * newLines is empty when there is no new line (DELETED).
 */
public class LineMapping {
    public final int oldLine;
    public final List<Integer> newLines;
    public final MappingType type;

    public LineMapping(int oldLine, List<Integer> newLines, MappingType type) {
        this.oldLine = oldLine;
        this.newLines = new ArrayList<>(newLines);
        this.type = type;
    }

    /** Shortcut for the usual case of one old line to one new line. */
    public LineMapping(int oldLine, int newLine, MappingType type) {
        this(oldLine, List.of(newLine), type);
    }

    /** Prints like "3 -> 5,6 SPLIT", "7 -> -1 DELETED" or "- -> 9 ADDED". */
    @Override
    public String toString() {
        String oldPart = (oldLine == 0) ? "-" : String.valueOf(oldLine);
        String newPart = "-1"; // the project spec uses -1 for "no new line"
        if (!newLines.isEmpty()) {
            List<String> numbers = new ArrayList<>();
            for (int n : newLines) {
                numbers.add(String.valueOf(n));
            }
            newPart = String.join(",", numbers);
        }
        return oldPart + " -> " + newPart + " " + type;
    }
}
