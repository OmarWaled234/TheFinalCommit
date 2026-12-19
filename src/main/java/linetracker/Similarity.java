package linetracker;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Line similarity used to detect MODIFIED and SPLIT lines.
 *
 * score = 0.6 * normalized Levenshtein similarity + 0.4 * cosine similarity
 */
public final class Similarity {

    public static final double LEVENSHTEIN_WEIGHT = 0.6;
    public static final double COSINE_WEIGHT = 0.4;

    // Language-independent tokens: identifiers/numbers/words, or any single symbol.
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}_]+|[^\\s\\p{L}\\p{N}_]");

    private Similarity() {}

    /** Classic edit distance (insert, delete, substitute), two-row DP. */
    public static int levenshteinDistance(String a, String b) {
        if (a.length() < b.length()) {
            String t = a; a = b; b = t;          // keep b as the shorter string
        }
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }

    /** 1 - distance / max(length). 1.0 means identical, 0.0 means nothing in common. */
    public static double levenshteinSimilarity(String a, String b) {
        int max = Math.max(a.length(), b.length());
        if (max == 0) return 1.0;
        return 1.0 - (double) levenshteinDistance(a, b) / max;
    }

    /** Cosine similarity of the two lines' token-frequency vectors. */
    public static double cosine(String a, String b) {
        Map<String, Integer> va = termFrequencies(a);
        Map<String, Integer> vb = termFrequencies(b);
        if (va.isEmpty() || vb.isEmpty()) return 0.0;
        double dot = 0, normA = 0, normB = 0;
        for (Map.Entry<String, Integer> e : va.entrySet()) {
            normA += (double) e.getValue() * e.getValue();
            Integer other = vb.get(e.getKey());
            if (other != null) dot += (double) e.getValue() * other;
        }
        for (int v : vb.values()) normB += (double) v * v;
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    /** The 60/40 score used for MODIFIED lines. */
    public static double combined(String a, String b) {
        return LEVENSHTEIN_WEIGHT * levenshteinSimilarity(a, b)
             + COSINE_WEIGHT * cosine(a, b);
    }

    /**
     * Same 60/40 score, but the Levenshtein part ignores whitespace so that
     * "foo(a," + "b)" still matches "foo(a, b)" no matter where the break fell.
     * Used for SPLIT candidates.
     */
    public static double combinedIgnoringSpaces(String a, String b) {
        return LEVENSHTEIN_WEIGHT * levenshteinSimilarity(stripSpaces(a), stripSpaces(b))
             + COSINE_WEIGHT * cosine(a, b);
    }

    /** Best score two strings of these lengths could possibly reach (used to skip hopeless pairs). */
    static double upperBound(int lenA, int lenB) {
        int max = Math.max(lenA, lenB);
        if (max == 0) return 1.0;
        return LEVENSHTEIN_WEIGHT * ((double) Math.min(lenA, lenB) / max) + COSINE_WEIGHT;
    }

    static String stripSpaces(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isWhitespace(s.charAt(i))) sb.append(s.charAt(i));
        }
        return sb.toString();
    }

    private static Map<String, Integer> termFrequencies(String s) {
        Map<String, Integer> tf = new HashMap<>();
        Matcher m = TOKEN.matcher(s);
        while (m.find()) tf.merge(m.group(), 1, Integer::sum);
        return tf;
    }
}