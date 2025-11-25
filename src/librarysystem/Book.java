package librarysystem;

class Book {
    long id;
    String title;
    String author;
    int year;
    String genre;
    String isbn;
    int totalCopies;
    int availableCopies;
    long addedAt;

    public Book(long id, String title, String author, int year, String genre, String isbn, int totalCopies) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.year = year;
        this.genre = genre;
        this.isbn = isbn;
        this.totalCopies = totalCopies;
        this.availableCopies = totalCopies; 
        this.addedAt = System.currentTimeMillis();
    }

    public String toDataString() {
        return String.format("%d|%s|%s|%d|%s|%s|%d|%d", 
            id, title, author, year, genre, isbn, totalCopies, addedAt);
    }

    public static Book fromDataString(String line) {
        try {
            String[] p = line.split("\\|");
            Book b = new Book(
                Long.parseLong(p[0]), p[1], p[2], 
                Integer.parseInt(p[3]), p[4], p[5], 
                Integer.parseInt(p[6])
            );
            b.addedAt = Long.parseLong(p[7]);
            return b;
        } catch (Exception e) { return null; }
    }
}
