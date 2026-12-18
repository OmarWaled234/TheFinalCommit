package linetracker;

import java.util.Arrays;

/*
 * scratch state while ExactMatcher runs. the real shared result is still the
 * List<LineMapping> from docs/data-model.md, this never leaves the package.
 * lines that were already mapped before we started are "locked": they count as
 * taken and we never touch them. everything here takes 1-based line numbers
 */
final class MatchState {

    private final int[] oldToNew;   // 0-based inside, -1 = nothing
    private final int[] newToOld;
    private final MappingType[] types;   // null = not mapped by this stage
    private final boolean[] oldLocked;
    private final boolean[] newLocked;

    MatchState(int oldCount, int newCount) {
        oldToNew = new int[oldCount];
        newToOld = new int[newCount];
        types = new MappingType[oldCount];
        oldLocked = new boolean[oldCount];
        newLocked = new boolean[newCount];
        Arrays.fill(oldToNew, -1);
        Arrays.fill(newToOld, -1);
    }

    int oldCount() {
        return oldToNew.length;
    }

    void lockOld(int oldLine) {
        oldLocked[oldLine - 1] = true;
    }

    void lockNew(int newLine) {
        newLocked[newLine - 1] = true;
    }

    boolean isOldLocked(int oldLine) {
        return oldLocked[oldLine - 1];
    }

    boolean isNewLocked(int newLine) {
        return newLocked[newLine - 1];
    }

    // -1 for locked lines too, we don't know their partner
    int newLineFor(int oldLine) {
        int j = oldToNew[oldLine - 1];
        return j < 0 ? -1 : j + 1;
    }

    int oldLineFor(int newLine) {
        int i = newToOld[newLine - 1];
        if (i < 0) return -1;
        return i + 1;
    }

    MappingType typeOf(int oldLine) {
        return types[oldLine - 1];
    }

    // taken by us or by an earlier stage
    boolean isOldMatched(int oldLine) {
        return oldLocked[oldLine - 1] || oldToNew[oldLine - 1] >= 0;
    }

    boolean isNewMatched(int newLine) {
        return newLocked[newLine - 1] || newToOld[newLine - 1] >= 0;
    }

    void map(int oldLine, int newLine, MappingType type) {
        if (isOldMatched(oldLine)) throw new IllegalStateException("old line " + oldLine + " is already taken");
        if (isNewMatched(newLine)) {
            throw new IllegalStateException("new line " + newLine + " is already taken");
        }
        oldToNew[oldLine - 1] = newLine - 1;
        newToOld[newLine - 1] = oldLine - 1;
        types[oldLine - 1] = type;
    }

    void unmap(int oldLine) {
        int j = oldToNew[oldLine - 1];
        if (j >= 0) newToOld[j] = -1;
        oldToNew[oldLine - 1] = -1;
        types[oldLine - 1] = null;
    }
}
