package com.library.repository.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.library.domain.Book;
import com.library.domain.Loan;
import com.library.domain.Member;
import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.exception.BookNotAvailableException;
import com.library.exception.BorrowLimitExceededException;
import com.library.exception.DataAccessException;
import com.library.factory.MemberFactory;
import com.library.support.TestDatabase;
import com.library.util.ConnectionProvider;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The JDBC repositories against a REAL MySQL test database (library_test).
 * Skipped, not failed, when that database does not exist yet: see database/create_test_db.sql and docs/TEST_STRATEGY.md.
 * Covers what the fake-repository tests cannot: SQL text, constraints, transaction rollback and real concurrency.
 */
class JdbcRepositoryIntegrationTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private final ConnectionProvider db = TestDatabase.provider();
    private final MemberFactory memberFactory = new MemberFactory().register("STUDENT", Student::new).register("TEACHER", Teacher::new);
    private JdbcBookRepository books;
    private JdbcMemberRepository members;
    private JdbcLoanRepository loans;
    private int emailCounter;

    @BeforeAll
    static void createSchema() throws Exception {
        if (TestDatabase.skipReason() != null) {
            System.err.println("[JDBC integration tests SKIPPED] " + TestDatabase.skipReason());
        }
        assumeTrue(TestDatabase.skipReason() == null, TestDatabase.skipReason());
        TestDatabase.createSchema();
    }

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.resetData();
        books = new JdbcBookRepository(db);
        members = new JdbcMemberRepository(db, memberFactory);
        loans = new JdbcLoanRepository(db);
    }

    private Book newBook(String title, int copies) {
        return books.save(new Book(0, title, "ISBN-" + title, 1, copies, copies));
    }

    private Member newStudent() {
        return members.save(new Student(0, "S", "s" + (emailCounter++) + "@x.com", TODAY));
    }

    private Loan newLoan(Member m, Book b) {
        return new Loan(0, b.getId(), m.getId(), TODAY, m.dueDateFrom(TODAY));
    }

    private int stock(Book b) { return books.findById(b.getId()).orElseThrow().getAvailableCopies(); }

    // ---- book and member repositories ----

    @Test
    void book_saveFindSearchAndIsbnCheck() {
        Book saved = newBook("Clean Code", 3);
        assertTrue(saved.getId() > 0);
        assertEquals("Clean Code", books.findById(saved.getId()).orElseThrow().getTitle());
        assertEquals(1, books.findByTitleContaining("clean").size());
        assertEquals(0, books.findByTitleContaining("nothing like this").size());
        assertEquals(1, books.findAll().size());
        assertTrue(books.existsByIsbn("ISBN-Clean Code"));
        assertFalse(books.existsByIsbn("other"));
    }

    @Test
    void book_unknownCategoryAndDuplicateIsbn_areRejectedByTheDatabase() {
        assertThrows(DataAccessException.class, () -> books.save(new Book(0, "X", "ISBN-X", 999, 1, 1)));
        newBook("Dup", 1);
        assertThrows(DataAccessException.class, () -> books.save(new Book(0, "Dup again", "ISBN-Dup", 1, 1, 1)));
    }

    @Test
    void member_saveAndRead_buildsTheRightSubclass() {
        Member s = members.save(new Student(0, "An", "an@x.com", TODAY));
        Member t = members.save(new Teacher(0, "Bao", "bao@x.com", TODAY));
        assertTrue(members.findById(s.getId()).orElseThrow() instanceof Student);
        assertTrue(members.findById(t.getId()).orElseThrow() instanceof Teacher);
        assertEquals(2, members.findAll().size());
        assertTrue(members.existsByEmail("an@x.com"));
        assertFalse(members.existsByEmail("none@x.com"));
        assertThrows(DataAccessException.class, () -> members.save(new Student(0, "Dup", "an@x.com", TODAY)));
    }

    // ---- loans and transactions ----

    @Test
    void saveBorrow_insertsLoanAndDecreasesStockTogether() throws Exception {
        Member m = newStudent();
        Book b = newBook("B", 2);
        Loan saved = loans.saveBorrow(newLoan(m, b), 3);
        assertTrue(saved.getId() > 0);
        assertEquals(1, stock(b));
        assertEquals(1, TestDatabase.count("loan"));
        assertEquals(TODAY.plusDays(14), loans.findById(saved.getId()).orElseThrow().getDueDate());
    }

    @Test
    void saveBorrow_lastCopyGone_rollsBackAndLeavesNoLoanRow() throws Exception {
        Book b = newBook("One copy", 1);
        loans.saveBorrow(newLoan(newStudent(), b), 3);
        assertThrows(BookNotAvailableException.class, () -> loans.saveBorrow(newLoan(newStudent(), b), 3));
        assertEquals(1, TestDatabase.count("loan"));
        assertEquals(0, stock(b));
    }

    @Test
    void saveBorrow_atMemberLimit_isRefusedAndChangesNothing() throws Exception {
        Member m = newStudent();
        Book first = newBook("First", 2);
        Book second = newBook("Second", 2);
        loans.saveBorrow(newLoan(m, first), 1);
        assertThrows(BorrowLimitExceededException.class, () -> loans.saveBorrow(newLoan(m, second), 1));
        assertEquals(1, TestDatabase.count("loan"));
        assertEquals(2, stock(second));
    }

    @Test
    void saveReturn_storesReturnDateAndFine_andRestoresStock() {
        Member m = newStudent();
        Book b = newBook("B", 1);
        Loan loan = loans.saveBorrow(newLoan(m, b), 3);
        loan.markReturned(TODAY.plusDays(20), new BigDecimal("6000.00"));
        loans.saveReturn(loan);
        Loan read = loans.findById(loan.getId()).orElseThrow();
        assertEquals(TODAY.plusDays(20), read.getReturnDate());
        assertEquals(0, new BigDecimal("6000").compareTo(read.getFineAmount()));
        assertEquals(1, stock(b));
    }

    @Test
    void findActiveAndFindOverdue_useReturnDateAndDueDate() {
        Member m = newStudent();
        Book b1 = newBook("B1", 2);
        Book b2 = newBook("B2", 2);
        Loan open = loans.saveBorrow(newLoan(m, b1), 3);          // due TODAY+14
        Loan done = loans.saveBorrow(newLoan(m, b2), 3);
        done.markReturned(TODAY.plusDays(1), BigDecimal.ZERO);
        loans.saveReturn(done);
        assertEquals(1, loans.findActiveByMemberId(m.getId()).size());
        assertEquals(0, loans.findOverdue(TODAY.plusDays(14)).size());   // due date is not before itself
        List<Loan> overdue = loans.findOverdue(TODAY.plusDays(15));
        assertEquals(1, overdue.size());
        assertEquals(open.getId(), overdue.get(0).getId());
    }

    // ---- constraints written in schema.sql ----

    @Test
    void schemaChecks_rejectImpossibleRows() throws Exception {
        newBook("B", 1);
        assertThrows(SQLException.class, () -> TestDatabase.execute(
                "INSERT INTO book (isbn, title, category_id, total_copies, available_copies) VALUES ('X1', 'T', 1, 1, 5)"));
        Member m = newStudent();
        Book b = newBook("B2", 1);
        assertThrows(SQLException.class, () -> TestDatabase.execute(
                "INSERT INTO loan (book_id, member_id, borrow_date, due_date) VALUES (" + b.getId() + ", " + m.getId()
                        + ", '2026-12-08', '2026-12-01')"));
    }

    // ---- real concurrency (these were hand-run probes in Task 09) ----

    @Test
    void concurrent_manyMembersTakeTheLastCopy_exactlyOneWins() throws Exception {
        Book b = newBook("Last copy", 1);
        List<Member> racers = new ArrayList<>();
        for (int i = 0; i < 20; i++) { racers.add(newStudent()); }
        int[] outcome = race(racers.size(), i -> loans.saveBorrow(newLoan(racers.get(i), b), 3));
        assertEquals(1, outcome[0], "successes");
        assertEquals(19, outcome[1], "refused: no copy left");
        assertEquals(0, stock(b));
        assertEquals(1, TestDatabase.count("loan"));
    }

    @Test
    void concurrent_oneStudentBorrowsManyBooks_neverExceedsTheLimit() throws Exception {
        Member m = newStudent();
        List<Book> many = new ArrayList<>();
        for (int i = 0; i < 10; i++) { many.add(newBook("Book " + i, 5)); }
        int[] outcome = race(many.size(), i -> loans.saveBorrow(newLoan(m, many.get(i)), 3));
        assertEquals(3, outcome[0], "successes (the limit)");
        assertEquals(7, outcome[1], "refused: limit reached");
        assertEquals(3, TestDatabase.count("loan"));
    }

    private interface Borrow { void run(int i); }

    /** Starts n threads at the same moment. Returns {successes, BookNotAvailable or BorrowLimit refusals}; fails on anything else. */
    private int[] race(int n, Borrow action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int idx = i;
            results.add(pool.submit(() -> {
                go.await();
                try {
                    action.run(idx);
                    return 1;
                } catch (BookNotAvailableException | BorrowLimitExceededException e) {
                    return 0;
                }
            }));
        }
        go.countDown();
        int ok = 0;
        for (Future<Integer> f : results) { ok += f.get(); }
        pool.shutdown();
        return new int[] {ok, n - ok};
    }
}
