package linetracker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Finds MODIFIED lines (one old line -> one similar new line) and SPLIT lines
 * (one old line -> several consecutive new lines) among lines that the
 * UNCHANGED / MOVED passes did not already claim.
 *
 * Every (old line, new line or window of new lines) pair is scored with
 * 0.6 * Levenshtein + 0.4 * cosine. Candidates are then assigned best-first,
 * one-to-one, so a new line is never used twice.
 */
public final class ModifiedSplitMatcher {

    public static final double DEFAULT_MODIFIED_THRESHOLD = 0.60;
    public static final double DEFAULT_SPLIT_THRESHOLD = 0.75;
    public static final int DEFAULT_MAX_SPLIT_LINES = 5;

    private final double modifiedThreshold;
    private final double splitThreshold;
    private final int maxSplitLines;

    public ModifiedSplitMatcher() {
        this(DEFAULT_MODIFIED_THRESHOLD, DEFAULT_SPLIT_THRESHOLD, DEFAULT_MAX_SPLIT_LINES);
    }

    public ModifiedSplitMatcher(double modifiedThreshold, double splitThreshold, int maxSplitLines) {
        this.modifiedThreshold = modifiedThreshold;
        this.splitThreshold = splitThreshold;
        this.maxSplitLines = Math.max(2, maxSplitLines);
    }

    /**
     * Convenience overload: pass the mappings found so far (UNCHANGED, MOVED, ...).
     * Lines already used by any mapping other than ADDED/DELETED are skipped.
     * Returns only the new MODIFIED and SPLIT mappings; the caller adds them to its list.
     */
    public List<LineMapping> match(List<Line> oldLines, List<Line> newLines, List<LineMapping> existing) {
        Set<Integer> usedOld = new HashSet<>();
        Set<Integer> usedNew = new HashSet<>();
        for (LineMapping m : existing) {
            if (m.type == MappingType.ADDED || m.type == MappingType.DELETED) continue;
            usedOld.add(m.oldLine);
            usedNew.addAll(m.newLines);
        }
        return match(oldLines, newLines, usedOld, usedNew);
    }

    public List<LineMapping> match(List<Line> oldLines, List<Line> newLines,
                                   Set<Integer> alreadyUsedOld, Set<Integer> alreadyUsedNew) {
        Set<Integer> usedOld = new HashSet<>(alreadyUsedOld);
        Set<Integer> usedNew = new HashSet<>(alreadyUsedNew);

        // ---- 1. score every plausible candidate -------------------------------------------
        List<Candidate> candidates = new ArrayList<>();
        double minModRatio = minLengthRatio(modifiedThreshold);
        double minSplitRatio = minLengthRatio(splitThreshold);

        for (int i = 0; i < oldLines.size(); i++) {
            Line old = oldLines.get(i);
            if (!isFree(old, usedOld)) continue;
            String oldText = old.normalized;
            int oldLen = oldText.length();
            int oldStrippedLen = Similarity.stripSpaces(oldText).length();

            for (int j = 0; j < newLines.size(); j++) {
                Line first = newLines.get(j);
                if (!isFree(first, usedNew)) continue;

                // MODIFIED: one old line -> one new line
                int newLen = first.normalized.length();
                if (Similarity.upperBound(oldLen, newLen) >= modifiedThreshold) {
                    double score = Similarity.combined(oldText, first.normalized);
                    if (score >= modifiedThreshold) candidates.add(new Candidate(score, i, j, 1));
                }

                // SPLIT: one old line -> the next 2..maxSplitLines consecutive new lines
                StringBuilder joined = new StringBuilder(first.normalized);
                int strippedLen = Similarity.stripSpaces(first.normalized).length();
                for (int k = 1; k < maxSplitLines && j + k < newLines.size(); k++) {
                    Line next = newLines.get(j + k);
                    if (!isFree(next, usedNew)) break;
                    joined.append(' ').append(next.normalized);
                    strippedLen += Similarity.stripSpaces(next.normalized).length();
                    if (oldStrippedLen > 0 && strippedLen > oldStrippedLen / Math.max(minSplitRatio, 0.01)) break;
                    if (Similarity.upperBound(oldStrippedLen, strippedLen) < splitThreshold) continue;
                    double score = Similarity.combinedIgnoringSpaces(oldText, joined.toString());
                    if (score >= splitThreshold) candidates.add(new Candidate(score, i, j, k + 1));
                }
            }
        }

        // ---- 2. assign best-first, one-to-one ---------------------------------------------
        candidates.sort(Comparator.comparingDouble(Candidate::score).reversed()
                .thenComparingInt(Candidate::count)                       // prefer simpler explanation on ties
                .thenComparingInt(c -> Math.abs(c.oldIdx() - c.newIdx()))); // then the closer position

        List<LineMapping> result = new ArrayList<>();
        for (Candidate c : candidates) {
            Line old = oldLines.get(c.oldIdx());
            if (usedOld.contains(old.number)) continue;
            boolean clash = false;
            for (int k = 0; k < c.count(); k++) {
                if (usedNew.contains(newLines.get(c.newIdx() + k).number)) { clash = true; break; }
            }
            if (clash) continue;

            usedOld.add(old.number);
            if (c.count() == 1) {
                int n = newLines.get(c.newIdx()).number;
                usedNew.add(n);
                result.add(new LineMapping(old.number, n, MappingType.MODIFIED));
            } else {
                List<Integer> nums = new ArrayList<>();
                for (int k = 0; k < c.count(); k++) {
                    int n = newLines.get(c.newIdx() + k).number;
                    usedNew.add(n);
                    nums.add(n);
                }
                result.add(new LineMapping(old.number, nums, MappingType.SPLIT));
            }
        }
        result.sort(Comparator.comparingInt(m -> m.oldLine));
        return result;
    }

    private static boolean isFree(Line line, Set<Integer> used) {
        return !used.contains(line.number) && !line.normalized.isEmpty();
    }

    /** Smallest shorter/longer length ratio that can still reach the threshold. */
    private static double minLengthRatio(double threshold) {
        return Math.max(0.0, (threshold - Similarity.COSINE_WEIGHT) / Similarity.LEVENSHTEIN_WEIGHT);
    }

    private record Candidate(double score, int oldIdx, int newIdx, int count) {}
}