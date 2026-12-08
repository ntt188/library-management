package com.library.domain;

/** A book in the library. Skeleton only; behaviour is added in Task 03. */
public class Book {
    private final int id;
    private final String title;
    private final String isbn;
    private int availableCopies;

    public Book(int id, String title, String isbn, int availableCopies) {
        this.id = id;
        this.title = title;
        this.isbn = isbn;
        this.availableCopies = availableCopies;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getIsbn() { return isbn; }
    public int getAvailableCopies() { return availableCopies; }
    public void setAvailableCopies(int availableCopies) { this.availableCopies = availableCopies; }
}
