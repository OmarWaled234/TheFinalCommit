package linetracker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/*
 * runs after UnchangedLineMatcher on whatever is still free on both sides.
 * matches runs of identical lines ("blocks") instead of single lines, since a
 * moved method is usually one block and a block is much better evidence when
 * the file has duplicates.
 * ranking: most non-trivial lines, then longest, then smallest change in
 * relative position (only matters for duplicated code).
 * a block of only trivial lines ("}", blanks) is never matched, there's no way
 * to tell which copy it came from
 */
final class MovedLineDetector {

    // so a file with 500 blank lines doesn't blow up the candidate list
    static final int MAX_CANDIDATES_PER_LINE = 200;

    private final List<Line> oldLines;
    private final List<Line> newLines;
    private final MatchState st;

    private MovedLineDetector(List<Line> oldLines, List<Line> newLines, MatchState st) {
        this.oldLines = oldLines;
        this.newLines = newLines;
        this.st = st;
    }

    static void detect(List<Line> oldLines, List<Line> newLines, MatchState result) {
        new MovedLineDetector(oldLines, newLines, result).run();
    }

    // 0-based starts, real = number of non-trivial lines
    private record Block(int o, int n, int len, int real, double dist) {
    }

    private void run() {
        PriorityQueue<Block> queue = new PriorityQueue<>((a, b) -> {
            if (a.real() != b.real()) return Integer.compare(b.real(), a.real());
            if (a.len() != b.len()) {
                return Integer.compare(b.len(), a.len());
            }
            return Double.compare(a.dist(), b.dist());
        });
        queue.addAll(findBlocks());

        while (!queue.isEmpty()) {
            Block b = queue.poll();
            List<Block> parts = freeRuns(b);

            boolean whole = parts.size() == 1 && parts.get(0).len() == b.len();
            if (!whole) {
                // a better block took some of it, re-rank what's left
                for (Block p : parts) {
                    if (p.real() > 0) queue.add(p);
                }
                continue;
            }
            for (int k = 0; k < b.len(); k++) {
                st.map(b.o() + k + 1, b.n() + k + 1, MappingType.MOVED);
            }
        }

        extendMovedBlocks();
    }

    // the prefix/suffix trim in the unchanged matcher grabs the first identical
    // "}" it sees, so a moved method often ends up without its closing brace.
    // each moved block can claim the line just before/after it if the text matches
    // and the line is free or only held by a trivial UNCHANGED match.
    // whatever gets bumped is re-paired if possible
    private void extendMovedBlocks() {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int i = 0; i < oldLines.size(); i++) {
                if (st.typeOf(i + 1) != MappingType.MOVED) continue;
                int j = st.newLineFor(i + 1) - 1;
                changed |= tryClaim(i + 1, j + 1);
                changed |= tryClaim(i - 1, j - 1);
            }
        }
    }

    private boolean tryClaim(int i, int j) {
        if (i < 0 || j < 0 || i >= oldLines.size() || j >= newLines.size()) return false;
        if (!same(i, j)) return false;
        if (st.newLineFor(i + 1) == j + 1) return false;
        if (!stealable(i, true) || !stealable(j, false)) {
            return false;
        }

        int lostNew = st.newLineFor(i + 1) - 1;   // -1 if old i was free
        int lostOld = st.oldLineFor(j + 1) - 1;   // -1 if new j was free
        if (lostNew >= 0) st.unmap(i + 1);
        if (lostOld >= 0) st.unmap(lostOld + 1);

        st.map(i + 1, j + 1, MappingType.MOVED);

        // the two orphans might just fit each other
        if (lostOld >= 0 && lostNew >= 0 && same(lostOld, lostNew)) {
            st.map(lostOld + 1, lostNew + 1, MappingType.UNCHANGED);
            return true;
        }
        if (lostOld >= 0) repairOld(lostOld);
        if (lostNew >= 0) repairNew(lostNew);
        return true;
    }

    // follow where the neighbours went and try the spot next to that
    private void repairOld(int i) {
        for (int d : new int[]{-1, 1}) {
            int nb = i + d;
            if (nb < 0 || nb >= oldLines.size() || st.typeOf(nb + 1) == null) continue;
            int j = st.newLineFor(nb + 1) - 1 - d;
            if (j >= 0 && j < newLines.size() && newFree(j) && same(i, j)) {
                st.map(i + 1, j + 1, st.typeOf(nb + 1));
                return;
            }
        }
    }

    private void repairNew(int j) {
        for (int d : new int[]{-1, 1}) {
            int nb = j + d;
            if (nb < 0 || nb >= newLines.size()) continue;
            if (!st.isNewMatched(nb + 1)) continue;

            int i = st.oldLineFor(nb + 1) - 1 - d;
            boolean fits = i >= 0 && i < oldLines.size() && oldFree(i) && same(i, j);
            if (fits) {
                st.map(i + 1, j + 1, st.typeOf(i + d + 1));
                return;
            }
        }
    }

    // locked lines (mapped by another stage) are never taken
    private boolean stealable(int idx, boolean oldSide) {
        boolean locked = oldSide ? st.isOldLocked(idx + 1) : st.isNewLocked(idx + 1);
        if (locked) return false;

        int oi = oldSide ? idx : st.oldLineFor(idx + 1) - 1;
        if (oi < 0 || !st.isOldMatched(oi + 1)) return true;
        return st.typeOf(oi + 1) == MappingType.UNCHANGED
                && TrivialLines.isTrivial(oldLines.get(oi).normalized);
    }

    private boolean oldFree(int i) {
        return !st.isOldMatched(i + 1);
    }

    private boolean newFree(int j) {
        return !st.isNewMatched(j + 1);
    }

    private boolean same(int i, int j) {
        return oldLines.get(i).normalized.equals(newLines.get(j).normalized);
    }

    private List<Block> findBlocks() {
        Map<String, List<Integer>> freeNew = new HashMap<>();
        for (int j = 0; j < newLines.size(); j++) {
            if (!newFree(j)) continue;
            freeNew.computeIfAbsent(newLines.get(j).normalized, k -> new ArrayList<>()).add(j);
        }

        List<Block> blocks = new ArrayList<>();
        for (int i = 0; i < oldLines.size(); i++) {
            if (!oldFree(i)) continue;
            List<Integer> cands = freeNew.get(oldLines.get(i).normalized);
            if (cands == null || cands.size() > MAX_CANDIDATES_PER_LINE) continue;

            for (int j : cands) {
                // only start where the pair above doesn't already continue the block
                if (i > 0 && j > 0 && oldFree(i - 1) && newFree(j - 1) && same(i - 1, j - 1)) continue;

                int len = 0;
                while (i + len < oldLines.size() && j + len < newLines.size()
                        && oldFree(i + len) && newFree(j + len) && same(i + len, j + len)) {
                    len++;
                }
                Block b = makeBlock(i, j, len);
                if (b.real() > 0) blocks.add(b);
            }
        }
        return blocks;
    }

    private Block makeBlock(int o, int n, int len) {
        int real = 0;
        for (int k = 0; k < len; k++) {
            if (!TrivialLines.isTrivial(oldLines.get(o + k).normalized)) real++;
        }
        double relOld = oldLines.isEmpty() ? 0 : (double) o / oldLines.size();
        double relNew = newLines.isEmpty() ? 0 : (double) n / newLines.size();
        return new Block(o, n, len, real, Math.abs(relOld - relNew));
    }

    // splits a block into the stretches where both sides are still free
    private List<Block> freeRuns(Block b) {
        List<Block> runs = new ArrayList<>();
        int k = 0;
        while (k < b.len()) {
            while (k < b.len() && !(oldFree(b.o() + k) && newFree(b.n() + k))) k++;
            int start = k;
            while (k < b.len() && oldFree(b.o() + k) && newFree(b.n() + k)) k++;
            if (k > start) runs.add(makeBlock(b.o() + start, b.n() + start, k - start));
        }
        return runs;
    }
}
