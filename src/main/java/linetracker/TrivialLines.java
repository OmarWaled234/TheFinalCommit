package linetracker;

import java.util.Set;

// lines like "}", "" or "break;" are everywhere, so matching one to some random
// copy elsewhere is a guess. they still get matched inside a bigger block, just not alone
final class TrivialLines {

    private static final Set<String> COMMON = Set.of(
            "break;", "continue;", "return;", "else", "else {", "} else {",
            "try {", "} finally {", "default:", "end", "pass", "fi", "done",
            "*/", "/*", "/**", "*");

    private TrivialLines() {
    }

    static boolean isTrivial(String normalized) {
        if (normalized == null || COMMON.contains(normalized)) return true;

        // fewer than 3 letters/digits = not enough to go on
        int alnum = 0;
        for (char ch : normalized.toCharArray()) {
            if (Character.isLetterOrDigit(ch) && ++alnum >= 3) return false;
        }
        return true;
    }
}
