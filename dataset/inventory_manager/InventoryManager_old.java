package store;

import java.util.HashMap;
import java.util.Map;

public class InventoryManager {

    private final Map<String, Integer> stock = new HashMap<>();
    private int lowStockLimit = 5;

    public void addItem(String sku, int qty) {
        if (qty <= 0) {
            throw new IllegalArgumentException("qty must be positive");
        }
        stock.merge(sku, qty, Integer::sum);
        System.out.println("added " + sku);
    }

    public boolean removeItem(String sku, int qty) {
        Integer current = stock.get(sku);
        if (current == null || current < qty) {
            return false;
        }
        stock.put(sku, current - qty);
        return true;
    }

    public int countOf(String sku) {
        return stock.getOrDefault(sku, 0);
    }

    public boolean isLow(String sku) {
        return countOf(sku) < lowStockLimit;
    }

    public void setLowStockLimit(int limit) {
        lowStockLimit = limit;
    }
}
