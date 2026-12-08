package com.library.domain;

/** A book and its stock. Fields are private; the constructor validates the data (encapsulation). */
public class Book {
    private final int id;
    private final String title;
    private final String isbn;
    private final int categoryId;
    private final int totalCopies;
    private final int availableCopies;

    public Book(int id, String title, String isbn, int categoryId, int totalCopies, int availableCopies) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title must not be blank");
        }
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("ISBN must not be blank");
        }
        if (totalCopies < 0 || availableCopies < 0 || availableCopies > totalCopies) {
            throw new IllegalArgumentException("Invalid copies: available=" + availableCopies
                    + ", total=" + totalCopies);
        }
        this.id = id;
        this.title = title.trim();
        this.isbn = isbn.trim();
        this.categoryId = categoryId;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
    }

    public boolean isAvailable() {
        return availableCopies > 0;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getIsbn() { return isbn; }
    public int getCategoryId() { return categoryId; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }

    @Override
    public String toString() {
        return String.format("Book #%d \"%s\" (ISBN %s) - %d/%d available",
                id, title, isbn, availableCopies, totalCopies);
    }
}
