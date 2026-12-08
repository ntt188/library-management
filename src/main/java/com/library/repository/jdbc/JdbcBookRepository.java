package com.library.repository.jdbc;

import com.library.domain.Book;
import com.library.exception.DataAccessException;
import com.library.repository.BookRepository;
import com.library.util.DatabaseConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** MySQL implementation of BookRepository using plain JDBC. */
public class JdbcBookRepository implements BookRepository {
    private static final String COLUMNS = "id, isbn, title, category_id, total_copies, available_copies";

    private final DatabaseConnection db;

    public JdbcBookRepository(DatabaseConnection db) {
        this.db = db;
    }

    @Override
    public Book save(Book book) {
        String sql = "INSERT INTO book (isbn, title, category_id, total_copies, available_copies) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setInt(3, book.getCategoryId());
            ps.setInt(4, book.getTotalCopies());
            ps.setInt(5, book.getAvailableCopies());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return new Book(keys.getInt(1), book.getTitle(), book.getIsbn(), book.getCategoryId(),
                        book.getTotalCopies(), book.getAvailableCopies());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save book (check that the category id exists): " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Book> findById(int id) {
        String sql = "SELECT " + COLUMNS + " FROM book WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot read book " + id, e);
        }
    }

    @Override
    public List<Book> findAll() {
        return query("SELECT " + COLUMNS + " FROM book ORDER BY id", null);
    }

    @Override
    public List<Book> findByTitleContaining(String keyword) {
        return query("SELECT " + COLUMNS + " FROM book WHERE title LIKE ? ORDER BY title", "%" + keyword + "%");
    }

    @Override
    public boolean existsByIsbn(String isbn) {
        String sql = "SELECT 1 FROM book WHERE isbn = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot check ISBN", e);
        }
    }

    private List<Book> query(String sql, String param) {
        List<Book> books = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            if (param != null) {
                ps.setString(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot read books", e);
        }
        return books;
    }

    private Book map(ResultSet rs) throws SQLException {
        return new Book(rs.getInt("id"), rs.getString("title"), rs.getString("isbn"),
                rs.getInt("category_id"), rs.getInt("total_copies"), rs.getInt("available_copies"));
    }
}
