package librarysystem;

import java.util.HashMap;
import java.util.Map;

class SparseInventoryMatrix {
    private Map<String, String> matrix = new HashMap<>();

    private String getKey(long bookId, int copyNum) {
        return bookId + ":" + copyNum;
    }

    public void borrowCopy(long bookId, int copyNum) {
        matrix.put(getKey(bookId, copyNum), "Borrowed");
    }

    public void returnCopy(long bookId, int copyNum) {
        matrix.remove(getKey(bookId, copyNum));
    }

    public boolean isCopyOccupied(long bookId, int copyNum) {
        return matrix.containsKey(getKey(bookId, copyNum));
    }

    public int getBorrowedCount(long bookId, int totalCopies) {
        int count = 0;
        for (int i = 1; i <= totalCopies; i++) {
            if (matrix.containsKey(getKey(bookId, i))) {
                count++;
            }
        }
        return count;
    }

    public String serialize() {
        StringBuilder sb = new StringBuilder();
        for (String key : matrix.keySet()) {
            sb.append(key).append(",");
        }
        return sb.toString();
    }

    public void deserialize(String data) {
        matrix.clear();
        if (data == null || data.isEmpty()) return;
        String[] keys = data.split(",");
        for (String k : keys) {
            if (!k.trim().isEmpty()) matrix.put(k, "Borrowed");
        }
    }
}
