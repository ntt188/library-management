package com.library.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.library.domain.Book;
import com.library.exception.InvalidInputException;
import com.library.service.impl.BookServiceImpl;
import com.library.support.FakeRepositories.FakeBookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookServiceTest {
    private BookService service;

    @BeforeEach
    void setUp() {
        service = new BookServiceImpl(new FakeBookRepository());
    }

    @Test
    void addBook_allCopiesAvailable() {
        Book b = service.addBook("Clean Code", "111", 1, 3);
        assertEquals(3, b.getTotalCopies());
        assertEquals(3, b.getAvailableCopies());
        assertEquals(1, service.listAll().size());
    }

    @Test
    void addBook_blankTitle_rejected() {
        assertThrows(InvalidInputException.class, () -> service.addBook(" ", "111", 1, 1));
    }

    @Test
    void addBook_blankIsbn_rejected() {
        assertThrows(InvalidInputException.class, () -> service.addBook("T", "", 1, 1));
    }

    @Test
    void addBook_zeroCopies_rejected() {
        assertThrows(InvalidInputException.class, () -> service.addBook("T", "111", 1, 0));
    }

    @Test
    void addBook_duplicateIsbn_rejected() {
        service.addBook("A", "111", 1, 1);
        assertThrows(InvalidInputException.class, () -> service.addBook("B", " 111 ", 1, 1));
    }

    @Test
    void search_isCaseInsensitive() {
        service.addBook("Clean Code", "111", 1, 1);
        service.addBook("Refactoring", "222", 1, 1);
        assertEquals(1, service.searchByTitle("clean").size());
    }

    @Test
    void search_blankKeyword_rejected() {
        assertThrows(InvalidInputException.class, () -> service.searchByTitle("  "));
    }
}
