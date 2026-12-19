import java.util.ArrayList;
import java.util.List;

class StockTracker {
    private static final int LOW_STOCK_LIMIT = 5;
    private final List<String> names = new ArrayList<>();
    private final List<Integer> counts = new ArrayList<>();

    public void addItem(String itemName, int quantity) {
        names.add(itemName);
        counts.add(quantity);
    }

    public int totalCount() {
        int total = 0;
        for (int count : counts) {
            total += count;
        }
        return total;
    }

    public String describeItem(int index) {
        return "Item " + names.get(index)
                + " has " + counts.get(index)
                + " units in stock right now";
    }

    public boolean isEmpty() {
        return names.isEmpty();
    }
}
