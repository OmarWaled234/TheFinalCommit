package linetracker;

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
