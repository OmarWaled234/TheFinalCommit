package linetracker;

import java.util.ArrayList;
import java.util.List;

public class LineMapping {
    public final int oldLine;
    public final List<Integer> newLines;
    public final MappingType type;

    public LineMapping(int oldLine, List<Integer> newLines, MappingType type) {
        this.oldLine = oldLine;
        this.newLines = new ArrayList<>(newLines);
        this.type = type;
    }

    public LineMapping(int oldLine, int newLine, MappingType type) {
        this(oldLine, List.of(newLine), type);
    }

    @Override
    public String toString() {
        String oldPart = (oldLine == 0) ? "-" : String.valueOf(oldLine);
        String newPart = "-1";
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
