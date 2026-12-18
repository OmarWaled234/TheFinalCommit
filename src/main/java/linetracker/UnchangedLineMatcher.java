package linetracker;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 * lines that kept their text and their order. same idea as patience diff:
 *   1. pair off identical lines at the start and end of the range
 *   2. anchor on lines that show up exactly once in the old range and once in
 *      the new one, keep the longest chain that's in order on both sides (LIS)
 *   3. repeat inside each gap between anchors
 *   4. no unique lines left -> plain LCS table, if the gap is small enough
 * shifts come for free since everything is matched in order (shift = new - old).
 * anything that moved out of order is left for MovedLineDetector
 */
final class UnchangedLineMatcher {

    // biggest gap (old x new lines) we'll build an LCS table for
    static final long LCS_CELL_LIMIT = 4_000_000L;

    private final List<Line> oldLines;
    private final List<Line> newLines;
    private final MatchState st;

    private UnchangedLineMatcher(List<Line> oldLines, List<Line> newLines, MatchState st) {
        this.oldLines = oldLines;
        this.newLines = newLines;
        this.st = st;
    }

    // lines that are already taken get skipped
    static void match(List<Line> oldLines, List<Line> newLines, MatchState result) {
        new UnchangedLineMatcher(oldLines, newLines, result).run();
    }

    // half-open, 0-based
    private record Range(int os, int oe, int ns, int ne) {
        boolean isEmpty() {
            return os >= oe || ns >= ne;
        }
    }

    private void run() {
        // own stack instead of recursion so a huge file can't overflow
        Deque<Range> todo = new ArrayDeque<>();
        todo.push(new Range(0, oldLines.size(), 0, newLines.size()));

        while (!todo.isEmpty()) {
            Range r = todo.pop();
            if (r.isEmpty()) continue;

            int os = r.os(), oe = r.oe();
            int ns = r.ns(), ne = r.ne();

            while (os < oe && ns < ne && same(os, ns)) link(os++, ns++);
            while (os < oe && ns < ne && same(oe - 1, ne - 1)) link(--oe, --ne);
            if (os >= oe || ns >= ne) continue;

            List<int[]> anchors = uniqueAnchors(os, oe, ns, ne);
            if (anchors.isEmpty()) {
                // no anchors left. if the gap is too big we just leave it,
                // the move detector and the similarity matcher still get a shot at it
                if ((long) (oe - os) * (ne - ns) <= LCS_CELL_LIMIT) {
                    lcs(os, oe, ns, ne);
                }
                continue;
            }

            int po = os, pn = ns;
            for (int[] a : anchors) {
                link(a[0], a[1]);
                todo.push(new Range(po, a[0], pn, a[1]));
                po = a[0] + 1;
                pn = a[1] + 1;
            }
            todo.push(new Range(po, oe, pn, ne));
        }
    }

    private boolean same(int i, int j) {
        return oldLines.get(i).normalized.equals(newLines.get(j).normalized);
    }

    private void link(int i, int j) {
        if (st.isOldMatched(i + 1) || st.isNewMatched(j + 1)) return;
        st.map(i + 1, j + 1, MappingType.UNCHANGED);
    }

    // trivial lines like "}" are skipped, a unique "}" doesn't prove anything
    private List<int[]> uniqueAnchors(int os, int oe, int ns, int ne) {
        Map<String, int[]> seen = new HashMap<>();   // text -> {oldCount, newCount, oldIdx, newIdx}
        for (int i = os; i < oe; i++) {
            String t = oldLines.get(i).normalized;
            if (TrivialLines.isTrivial(t)) continue;
            int[] c = seen.computeIfAbsent(t, k -> new int[]{0, 0, -1, -1});
            c[0]++;
            c[2] = i;
        }
        for (int j = ns; j < ne; j++) {
            int[] c = seen.get(newLines.get(j).normalized);
            if (c == null) continue;
            c[1]++;
            c[3] = j;
        }

        List<int[]> pairs = new ArrayList<>();
        for (int[] c : seen.values()) {
            if (c[0] == 1 && c[1] == 1) pairs.add(new int[]{c[2], c[3]});
        }
        if (pairs.isEmpty()) {
            return pairs;
        }
        pairs.sort((a, b) -> Integer.compare(a[0], b[0]));
        return longestIncreasingByNew(pairs);
    }

    // patience sorting LIS on the new index, pairs have to be sorted by old index already
    static List<int[]> longestIncreasingByNew(List<int[]> pairs) {
        int n = pairs.size();
        int[] tails = new int[n];   // tails[len] = index of the smallest tail for that length
        int[] prev = new int[n];
        int len = 0;

        for (int k = 0; k < n; k++) {
            int v = pairs.get(k)[1];
            int lo = 0, hi = len;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (pairs.get(tails[mid])[1] < v) lo = mid + 1;
                else hi = mid;
            }
            prev[k] = lo > 0 ? tails[lo - 1] : -1;
            tails[lo] = k;
            if (lo == len) len++;
        }

        int[][] chain = new int[len][];
        int cur = tails[len - 1];
        for (int pos = len - 1; pos >= 0; pos--) {
            chain[pos] = pairs.get(cur);
            cur = prev[cur];
        }
        return List.of(chain);
    }

    private void lcs(int os, int oe, int ns, int ne) {
        int n = oe - os, m = ne - ns;
        int[][] dp = new int[n + 1][m + 1];
        for (int i = n - 1; i >= 0; i--) {
            for (int j = m - 1; j >= 0; j--) {
                dp[i][j] = same(os + i, ns + j)
                        ? dp[i + 1][j + 1] + 1
                        : Math.max(dp[i + 1][j], dp[i][j + 1]);
            }
        }

        // walk back through the table and link the matches
        int i = 0, j = 0;
        while (i < n && j < m) {
            if (same(os + i, ns + j)) {
                link(os + i, ns + j);
                i++;
                j++;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                i++;
            } else {
                j++;
            }
        }
    }
}
