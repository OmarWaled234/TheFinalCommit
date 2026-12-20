import java.util.ArrayList;
import java.util.List;

class GradeBook {
    private final List<Integer> grades = new ArrayList<>();
    private String courseName;

    public GradeBook(String courseName) {
        this.courseName = courseName;
    }

    public void addGrade(int grade) {
        System.out.println("adding " + grade);
        grades.add(grade);
    }

    public int highest() {
        int best = 0;
        for (int g : grades) {
            if (g > best) {
                best = g;
            }
        }
        return best;
    }

    public double average() {
        int sum = 0;
        for (int g : grades) {
            sum += g;
        }
        return (double) sum / grades.size();
    }

    public String getCourseName() {
        return courseName;
    }
}
