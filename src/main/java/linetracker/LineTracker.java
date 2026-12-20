package linetracker;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Runs the whole technique: exact pass, similarity pass, then leftovers become DELETED / ADDED.
public class LineTracker {
    private final ModifiedSplitMatcher similarity;

    public LineTracker() {
        this(new ModifiedSplitMatcher());
    }

    public LineTracker(ModifiedSplitMatcher similarity) {
        this.similarity = similarity;
    }

    public List<LineMapping> track(String oldPath, String newPath) throws IOException {
        return track(FileLoader.load(oldPath), FileLoader.load(newPath));
    }

    public List<LineMapping> track(List<Line> oldLines, List<Line> newLines) {
        Set<Integer> takenOld = new HashSet<>();
        Set<Integer> takenNew = new HashSet<>();
        List<LineMapping> result = new ArrayList<>();

        keepValid(ExactMatcher.match(oldLines, newLines), oldLines.size(), newLines.size(),
                takenOld, takenNew, result);
        keepValid(similarity.match(oldLines, newLines, new ArrayList<>(result)), oldLines.size(),
                newLines.size(), takenOld, takenNew, result);

        for (Line line : oldLines) {
            if (!takenOld.contains(line.number)) {
                result.add(new LineMapping(line.number, List.of(), MappingType.DELETED));
            }
        }
        for (Line line : newLines) {
            if (!takenNew.contains(line.number)) {
                result.add(new LineMapping(0, line.number, MappingType.ADDED));
            }
        }

        result.sort(Comparator
                .comparingInt((LineMapping m) -> m.oldLine == 0 ? Integer.MAX_VALUE : m.oldLine)
                .thenComparingInt(m -> m.newLines.isEmpty() ? 0 : m.newLines.get(0)));
        return result;
    }

    // Drops any mapping that is out of range or reuses a line, so one stage can't corrupt the output.
    private static void keepValid(List<LineMapping> found, int oldSize, int newSize,
                                  Set<Integer> takenOld, Set<Integer> takenNew, List<LineMapping> out) {
        for (LineMapping m : found) {
            if (m == null || m.oldLine < 1 || m.oldLine > oldSize || takenOld.contains(m.oldLine)
                    || m.newLines.isEmpty()) {
                continue;
            }
            Set<Integer> seen = new HashSet<>();
            boolean ok = true;
            for (int n : m.newLines) {
                if (n < 1 || n > newSize || takenNew.contains(n) || !seen.add(n)) {
                    ok = false;
                    break;
                }
            }
            if (ok) {
                takenOld.add(m.oldLine);
                takenNew.addAll(m.newLines);
                out.add(m);
            }
        }
    }
}
