import java.util.ArrayList;
import java.util.List;

class StudentRoster {
    private final List<String> students = new ArrayList<>();
    private final int capacity;

    public StudentRoster(int capacity) {
        this.capacity = capacity;
    }

    public boolean enroll(String name) {
        if (students.size() >= capacity) {
            return false;
        }
        students.add(name);
        return true;
    }

    public void drop(String name) {
        students.remove(name);
    }

    public int count() {
        return students.size();
    }

    public boolean isFull() {
        return students.size() >= capacity;
    }

    public void printRoster() {
        System.out.println("Roster:");
        for (String s : students) {
            System.out.println(" - " + s);
        }
    }
}
