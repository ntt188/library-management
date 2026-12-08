package com.library.service;

import com.library.domain.Book;
import java.util.List;

/** Business operations on books. */
public interface BookService {
    Book addBook(String title, String isbn, int categoryId, int copies);
    List<Book> searchByTitle(String keyword);
    List<Book> listAll();
}
