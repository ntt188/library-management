package com.library.repository;

import com.library.domain.Book;
import java.util.List;
import java.util.Optional;

/** Data access contract for Book. */
public interface BookRepository {
    /** Inserts a new book and returns it with the generated id. */
    Book save(Book book);
    Optional<Book> findById(int id);
    List<Book> findAll();
    List<Book> findByTitleContaining(String keyword);
    boolean existsByIsbn(String isbn);
}
