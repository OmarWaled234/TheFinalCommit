import java.util.ArrayList;
import java.util.List;

class StockTracker {
    private final List<String> names = new ArrayList<>();
    private final List<Integer> counts = new ArrayList<>();

    public void addItem(String name, int count) {
        names.add(name);
        counts.add(count);
    }

    public boolean isEmpty() {
        return names.isEmpty();
    }

    public int totalCount() {
        int total = 0;
        for (int c : counts) {
            total += c;
        }
        return total;
    }

    public String describeItem(int index) {
        return "Item " + names.get(index) + " has " + counts.get(index) + " units in stock right now";
    }

    public void removeItem(int index) {
        names.remove(index);
        counts.remove(index);
    }
}