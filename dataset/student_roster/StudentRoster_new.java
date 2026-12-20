import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

class StudentRoster {
    private final List<String> students = new ArrayList<>();
    private final int capacity;

    public StudentRoster(int capacity) {
        this.capacity = capacity;
    }

    public boolean isFull() {
        return students.size() >= capacity;
    }

    public boolean enroll(String name) {
        if (isFull() || students.contains(name)) {
            return false;
        }
        students.add(name);
        return true;
    }

    public int count() {
        return students.size();
    }

    public void printRoster() {
        List<String> sorted = new ArrayList<>(students);
        Collections.sort(sorted);
        System.out.println("Roster (" + count() + " students):");
        for (String student : sorted) {
            System.out.println(" - " + student);
        }
    }
}
