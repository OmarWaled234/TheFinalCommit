package linetracker;

import java.util.ArrayList;
import java.util.Arrays;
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
 * 0.6 * Levenshtein + 0.4 * cosine; that score alone decides whether the pair
 * qualifies (modified/split threshold). Qualifying pairs are then ranked by
 * score plus a small bonus for matching surrounding lines (context), and
 * assigned best-first, one-to-one, so a new line is never used twice.
 */
public final class ModifiedSplitMatcher {

    public static final double DEFAULT_MODIFIED_THRESHOLD = 0.60;
    public static final double DEFAULT_SPLIT_THRESHOLD = 0.75;
    public static final int DEFAULT_MAX_SPLIT_LINES = 5;
    /** Largest bonus context can add to a candidate's ranking score. 0 turns context off. */
    public static final double DEFAULT_CONTEXT_WEIGHT = 0.10;

    private final double modifiedThreshold;
    private final double splitThreshold;
    private final int maxSplitLines;
    private final double contextWeight;

    public ModifiedSplitMatcher() {
        this(DEFAULT_MODIFIED_THRESHOLD, DEFAULT_SPLIT_THRESHOLD, DEFAULT_MAX_SPLIT_LINES, DEFAULT_CONTEXT_WEIGHT);
    }

    public ModifiedSplitMatcher(double modifiedThreshold, double splitThreshold, int maxSplitLines) {
        this(modifiedThreshold, splitThreshold, maxSplitLines, DEFAULT_CONTEXT_WEIGHT);
    }

    public ModifiedSplitMatcher(double modifiedThreshold, double splitThreshold, int maxSplitLines,
                                double contextWeight) {
        this.modifiedThreshold = modifiedThreshold;
        this.splitThreshold = splitThreshold;
        this.maxSplitLines = Math.max(2, maxSplitLines);
        this.contextWeight = Math.max(0.0, contextWeight);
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

        // nearest non-blank line before / after every line, used for the context bonus
        int[] prevOld = nearestNonBlank(oldLines, true);
        int[] nextOld = nearestNonBlank(oldLines, false);
        int[] prevNew = nearestNonBlank(newLines, true);
        int[] nextNew = nearestNonBlank(newLines, false);
        PairScores pairs = new PairScores(oldLines, newLines);   // remembers every 60/40 score it computes

        // ---- 1. score every plausible candidate -------------------------------------------
        List<Candidate> candidates = new ArrayList<>();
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
                    double score = pairs.get(i, j);
                    if (score >= modifiedThreshold) {
                        double rank = score + contextBonus(pairs, prevOld, nextOld, i, prevNew, nextNew, j, j);
                        candidates.add(new Candidate(score, rank, i, j, 1));
                    }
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
                    if (score >= splitThreshold) {
                        double rank = score + contextBonus(pairs, prevOld, nextOld, i, prevNew, nextNew, j, j + k);
                        candidates.add(new Candidate(score, rank, i, j, k + 1));
                    }
                }
            }
        }

        // ---- 2. assign best-first, one-to-one ---------------------------------------------
        candidates.sort(Comparator.comparingDouble(Candidate::rank).reversed()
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

    // ---- context ----------------------------------------------------------------------------

    /**
     * Bonus (0 .. contextWeight) for a candidate whose surroundings also look alike: the nearest
     * non-blank line before the old line is compared with the one before the first new line, and the
     * line after the old line with the one after the last new line (so a split is judged from the
     * outside edges of its group). A neighbour pair counts only if it is itself similar enough to
     * be a modified match; a pair with a file boundary on one side only counts as no support.
     */
    private double contextBonus(PairScores pairs, int[] prevOld, int[] nextOld, int i,
                                int[] prevNew, int[] nextNew, int first, int last) {
        if (contextWeight == 0.0) return 0.0;
        double sum = 0.0;
        int sides = 0;
        int[][] sidePairs = {
                {prevOld[i], prevNew[first]},
                {nextOld[i], nextNew[last]}
        };
        for (int[] p : sidePairs) {
            if (p[0] < 0 && p[1] < 0) continue;     // boundary in both files: nothing to compare
            sides++;
            if (p[0] < 0 || p[1] < 0) continue;     // boundary on one side only: no support
            double sim = pairs.get(p[0], p[1]);
            if (sim >= modifiedThreshold) sum += sim;
        }
        return sides == 0 ? 0.0 : contextWeight * (sum / sides);
    }

    /** For every index, the index of the nearest non-blank line before (or after) it, or -1. */
    private static int[] nearestNonBlank(List<Line> lines, boolean backwards) {
        int[] out = new int[lines.size()];
        int last = -1;
        if (backwards) {
            for (int i = 0; i < lines.size(); i++) {
                out[i] = last;
                if (!lines.get(i).normalized.isEmpty()) last = i;
            }
        } else {
            for (int i = lines.size() - 1; i >= 0; i--) {
                out[i] = last;
                if (!lines.get(i).normalized.isEmpty()) last = i;
            }
        }
        return out;
    }

    /**
     * The 60/40 score of (old line i, new line j), computed at most once. A neighbour pair is usually
     * also a candidate pair somewhere else, so this saves most of the extra work context would cost.
     * Falls back to computing every time when the two files are too large for a table.
     */
    private static final class PairScores {
        private static final long MAX_CELLS = 4_000_000L;
        private final List<Line> oldLines;
        private final List<Line> newLines;
        private final double[] memo;
        private final int width;

        PairScores(List<Line> oldLines, List<Line> newLines) {
            this.oldLines = oldLines;
            this.newLines = newLines;
            this.width = newLines.size();
            long cells = (long) oldLines.size() * newLines.size();
            if (cells <= MAX_CELLS) {
                memo = new double[(int) cells];
                Arrays.fill(memo, Double.NaN);
            } else {
                memo = null;
            }
        }

        double get(int i, int j) {
            String a = oldLines.get(i).normalized;
            String b = newLines.get(j).normalized;
            if (a.equals(b)) return 1.0;
            if (memo == null) return Similarity.combined(a, b);
            int k = i * width + j;
            double v = memo[k];
            if (Double.isNaN(v)) {
                v = Similarity.combined(a, b);
                memo[k] = v;
            }
            return v;
        }
    }

    private static boolean isFree(Line line, Set<Integer> used) {
        return !used.contains(line.number) && !line.normalized.isEmpty();
    }

    /** Smallest shorter/longer length ratio that can still reach the threshold. */
    private static double minLengthRatio(double threshold) {
        return Math.max(0.0, (threshold - Similarity.COSINE_WEIGHT) / Similarity.LEVENSHTEIN_WEIGHT);
    }

    /** score = 60/40 similarity (decides if it qualifies); rank = score + context bonus (decides who wins). */
    private record Candidate(double score, double rank, int oldIdx, int newIdx, int count) {}
}