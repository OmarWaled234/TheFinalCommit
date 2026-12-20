import java.util.HashMap;
import java.util.Map;

class LibraryCatalog {
    private final Map<String, String> titles = new HashMap<>();
    private final Map<String, Boolean> borrowed = new HashMap<>();

    public void addBook(String isbn, String title) {
        titles.put(isbn, title);
        borrowed.put(isbn, false);
    }

    public boolean borrow(String isbn) {
        if (!titles.containsKey(isbn) || borrowed.get(isbn)) {
            return false;
        }
        borrowed.put(isbn, true);
        return true;
    }

    public void giveBack(String isbn) {
        borrowed.put(isbn, false);
    }

    public int size() {
        return titles.size();
    }

    public String titleOf(String isbn) {
        return titles.get(isbn);
    }

    public void printAll() {
        for (Map.Entry<String, String> entry : titles.entrySet()) {
            System.out.println(entry.getKey() + " " + entry.getValue());
        }
    }
}
