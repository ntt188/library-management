package com.library.service.impl;

import com.library.domain.Book;
import com.library.exception.InvalidInputException;
import com.library.repository.BookRepository;
import com.library.service.BookService;
import java.util.List;

public class BookServiceImpl implements BookService {
    private final BookRepository bookRepository;

    public BookServiceImpl(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    @Override
    public Book addBook(String title, String isbn, int categoryId, int copies) {
        if (title == null || title.isBlank()) {
            throw new InvalidInputException("Title must not be blank");
        }
        if (isbn == null || isbn.isBlank()) {
            throw new InvalidInputException("ISBN must not be blank");
        }
        if (copies <= 0) {
            throw new InvalidInputException("Number of copies must be greater than 0");
        }
        if (bookRepository.existsByIsbn(isbn.trim())) {
            throw new InvalidInputException("A book with ISBN " + isbn.trim() + " already exists");
        }
        return bookRepository.save(new Book(0, title, isbn, categoryId, copies, copies));
    }

    @Override
    public List<Book> searchByTitle(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            throw new InvalidInputException("Search keyword must not be blank");
        }
        return bookRepository.findByTitleContaining(keyword.trim());
    }

    @Override
    public List<Book> listAll() {
        return bookRepository.findAll();
    }
}
