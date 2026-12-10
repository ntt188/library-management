package com.library.repository.jdbc;

import com.library.domain.Loan;
import com.library.exception.BookNotAvailableException;
import com.library.exception.BorrowLimitExceededException;
import com.library.exception.DataAccessException;
import com.library.repository.LoanRepository;
import com.library.util.ConnectionProvider;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** MySQL implementation of LoanRepository using plain JDBC. */
public class JdbcLoanRepository implements LoanRepository {
    private static final String COLUMNS =
            "id, book_id, member_id, borrow_date, due_date, return_date, fine_amount";

    private final ConnectionProvider db;

    public JdbcLoanRepository(ConnectionProvider db) {
        this.db = db;
    }

    @Override
    public Loan saveBorrow(Loan loan, int maxActiveLoans) {
        String insert = "INSERT INTO loan (book_id, member_id, borrow_date, due_date) VALUES (?, ?, ?, ?)";
        // The "available_copies > 0" guard stops two members taking the last copy at the same time.
        String decrease = "UPDATE book SET available_copies = available_copies - 1 WHERE id = ? AND available_copies > 0";
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psLoan = conn.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement psBook = conn.prepareStatement(decrease)) {
                // Lock the member row first: concurrent borrows of the same member now wait for each other,
                // so the count below is always up to date (without this, 10 parallel requests got 9 loans, limit 3).
                int open = lockMemberAndCountOpenLoans(conn, loan.getMemberId());
                if (open >= maxActiveLoans) {
                    conn.rollback();
                    throw new BorrowLimitExceededException("Member " + loan.getMemberId() + " already has " + open
                            + " unreturned loans (limit " + maxActiveLoans + ")");
                }
                psBook.setInt(1, loan.getBookId());
                if (psBook.executeUpdate() == 0) {
                    conn.rollback();
                    throw new BookNotAvailableException("No copy of book " + loan.getBookId() + " is available");
                }
                psLoan.setInt(1, loan.getBookId());
                psLoan.setInt(2, loan.getMemberId());
                psLoan.setDate(3, Date.valueOf(loan.getBorrowDate()));
                psLoan.setDate(4, Date.valueOf(loan.getDueDate()));
                psLoan.executeUpdate();
                int newId;
                try (ResultSet keys = psLoan.getGeneratedKeys()) {
                    keys.next();
                    newId = keys.getInt(1);
                }
                conn.commit();
                return new Loan(newId, loan.getBookId(), loan.getMemberId(), loan.getBorrowDate(), loan.getDueDate());
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save borrow: " + e.getMessage(), e);
        }
    }

    /** SELECT ... FOR UPDATE on the member row, then counts that member's unreturned loans (same transaction). */
    private int lockMemberAndCountOpenLoans(Connection conn, int memberId) throws SQLException {
        try (PreparedStatement lock = conn.prepareStatement("SELECT id FROM member WHERE id = ? FOR UPDATE");
             PreparedStatement count = conn.prepareStatement(
                     "SELECT COUNT(*) FROM loan WHERE member_id = ? AND return_date IS NULL")) {
            lock.setInt(1, memberId);
            lock.executeQuery().close();
            count.setInt(1, memberId);
            try (ResultSet rs = count.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    @Override
    public void saveReturn(Loan loan) {
        String updateLoan = "UPDATE loan SET return_date = ?, fine_amount = ? WHERE id = ? AND return_date IS NULL";
        String increase = "UPDATE book SET available_copies = available_copies + 1 WHERE id = ?";
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psLoan = conn.prepareStatement(updateLoan);
                 PreparedStatement psBook = conn.prepareStatement(increase)) {
                psLoan.setDate(1, Date.valueOf(loan.getReturnDate()));
                psLoan.setBigDecimal(2, loan.getFineAmount());
                psLoan.setInt(3, loan.getId());
                if (psLoan.executeUpdate() == 0) {
                    throw new SQLException("Loan " + loan.getId() + " not found or already returned");
                }
                psBook.setInt(1, loan.getBookId());
                psBook.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot save return: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Loan> findById(int id) {
        List<Loan> result = query("SELECT " + COLUMNS + " FROM loan WHERE id = ?", id, null);
        return result.isEmpty() ? Optional.empty() : Optional.of(result.get(0));
    }

    @Override
    public List<Loan> findActiveByMemberId(int memberId) {
        return query("SELECT " + COLUMNS + " FROM loan WHERE member_id = ? AND return_date IS NULL ORDER BY id",
                memberId, null);
    }

    @Override
    public List<Loan> findOverdue(LocalDate today) {
        return query("SELECT " + COLUMNS + " FROM loan WHERE return_date IS NULL AND due_date < ? ORDER BY due_date",
                null, today);
    }

    private List<Loan> query(String sql, Integer intParam, LocalDate dateParam) {
        List<Loan> loans = new ArrayList<>();
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            if (intParam != null) {
                ps.setInt(1, intParam);
            }
            if (dateParam != null) {
                ps.setDate(1, Date.valueOf(dateParam));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    loans.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot read loans", e);
        }
        return loans;
    }

    private Loan map(ResultSet rs) throws SQLException {
        Date returnDate = rs.getDate("return_date");
        return new Loan(rs.getInt("id"), rs.getInt("book_id"), rs.getInt("member_id"),
                rs.getDate("borrow_date").toLocalDate(), rs.getDate("due_date").toLocalDate(),
                returnDate == null ? null : returnDate.toLocalDate(), rs.getBigDecimal("fine_amount"));
    }
}
