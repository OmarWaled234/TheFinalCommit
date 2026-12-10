package linetracker;

/**
 * One line of a source file.
 *
 * number     - the line number, starting at 1 (like in an editor)
 * text       - the line exactly as it is in the file
 * normalized - a cleaned-up copy used for matching (see FileLoader.normalize)
 */
public class Line {
    public final int number;
    public final String text;
    public final String normalized;

    public Line(int number, String text, String normalized) {
        this.number = number;
        this.text = text;
        this.normalized = normalized;
    }

    @Override
    public String toString() {
        return number + ": " + text;
    }
}
