package librarysystem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class BSTNode {
    Book book;
    BSTNode left, right;
    public BSTNode(Book book) { this.book = book; }
}

class BinarySearchTree {
    BSTNode root;

    public void insert(Book book) {
        root = insertRec(root, book);
    }

    private BSTNode insertRec(BSTNode root, Book book) {
        if (root == null) return new BSTNode(book);
        if (book.title.compareToIgnoreCase(root.book.title) < 0)
            root.left = insertRec(root.left, book);
        else
            root.right = insertRec(root.right, book);
        return root;
    }

    public List<Book> inOrderTraversal() {
        List<Book> list = new ArrayList<>();
        inOrderRec(root, list);
        return list;
    }

    private void inOrderRec(BSTNode root, List<Book> list) {
        if (root != null) {
            inOrderRec(root.left, list);
            list.add(root.book);
            inOrderRec(root.right, list);
        }
    }
}

// --- DICCIONARIO (HASH MAP) ---
class GenreDictionary {
    private Map<String, List<Book>> index = new HashMap<>();

    public void add(Book book) {
        if (!index.containsKey(book.genre)) {
            index.put(book.genre, new ArrayList<>());
        }
        index.get(book.genre).add(book);
    }

    public List<Book> getByGenre(String genre) {
        if (genre.equals("Todos")) return new ArrayList<>();
        return index.getOrDefault(genre, new ArrayList<>());
    }

    public List<String> getAllGenres() {
        List<String> genres = new ArrayList<>(index.keySet());
        Collections.sort(genres);
        return genres;
    }
}