import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class LibraryCatalog {
    private final Map<String, String> titles = new HashMap<>();
    private final Map<String, Boolean> borrowed = new HashMap<>();

    public int size() {
        return titles.size();
    }

    public String titleOf(String isbn) {
        return titles.get(isbn);
    }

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

    public void returnBook(String isbn) {
        borrowed.put(isbn, false);
    }

    public List<String> availableTitles() {
        List<String> result = new ArrayList<>();
        for (String isbn : titles.keySet()) {
            if (!borrowed.get(isbn)) {
                result.add(titles.get(isbn));
            }
        }
        return result;
    }
}
