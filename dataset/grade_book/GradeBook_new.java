import java.util.ArrayList;
import java.util.List;

class GradeBook {
    private final List<Integer> grades = new ArrayList<>();
    private String courseName;

    public GradeBook(String courseName) {
        this.courseName = courseName;
    }

    public String getCourseName() {
        return courseName;
    }

    public void addGrade(int grade) {
        grades.add(grade);
    }

    public double average() {
        if (grades.isEmpty()) {
            return 0.0;
        }
        int sum = 0;
        for (int g : grades) {
            sum += g;
        }
        return (double) sum / grades.size();
    }

    public int highest() {
        int best = Integer.MIN_VALUE;
        for (int g : grades) {
            if (g > best) {
                best = g;
            }
        }
        return best;
    }
}
