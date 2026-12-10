package com.library.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.library.domain.Book;
import com.library.domain.Loan;
import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.exception.BookNotAvailableException;
import com.library.exception.BookNotFoundException;
import com.library.exception.BorrowLimitExceededException;
import com.library.exception.LoanAlreadyReturnedException;
import com.library.exception.LoanNotFoundException;
import com.library.exception.MemberNotFoundException;
import com.library.factory.FineStrategyFactory;
import com.library.service.impl.BorrowServiceImpl;
import com.library.strategy.StudentFineStrategy;
import com.library.strategy.TeacherFineStrategy;
import com.library.support.FakeRepositories.FakeBookRepository;
import com.library.support.FakeRepositories.FakeLoanRepository;
import com.library.support.FakeRepositories.FakeMemberRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BorrowServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    /** Fixed clock: "today" never changes, so date-based tests are repeatable. */
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);

    private FakeBookRepository books;
    private FakeMemberRepository members;
    private FakeLoanRepository loans;
    private BorrowService service;

    @BeforeEach
    void setUp() {
        books = new FakeBookRepository();
        members = new FakeMemberRepository();
        loans = new FakeLoanRepository(books);
        FineStrategyFactory fines = new FineStrategyFactory()
                .register("STUDENT", new StudentFineStrategy())
                .register("TEACHER", new TeacherFineStrategy());
        service = new BorrowServiceImpl(books, members, loans, fines, clock);

        members.add(new Student(1, "Student", "s@x.com", TODAY));
        members.add(new Teacher(2, "Teacher", "t@x.com", TODAY));
        for (int i = 1; i <= 6; i++) {
            books.save(new Book(0, "Book " + i, "ISBN" + i, 1, 2, 2));
        }
    }

    private int copies(int bookId) { return books.findById(bookId).orElseThrow().getAvailableCopies(); }

    /** Existing unreturned loan due 14 days before TODAY; takes one copy out of stock like a real loan. */
    private Loan overdueLoan(int id, int memberId, int bookId) {
        books.setAvailable(bookId, copies(bookId) - 1);
        return loans.add(new Loan(id, bookId, memberId, TODAY.minusDays(28), TODAY.minusDays(14)));
    }

    // ---- borrow ----

    @Test
    void borrow_student_setsFourteenDayDueDateAndDecreasesStock() {
        Loan loan = service.borrowBook(1, 1);
        assertEquals(TODAY, loan.getBorrowDate());
        assertEquals(TODAY.plusDays(14), loan.getDueDate());
        assertEquals(1, copies(1));
    }

    @Test
    void borrow_teacher_setsThirtyDayDueDate() {
        assertEquals(TODAY.plusDays(30), service.borrowBook(2, 1).getDueDate());
    }

    @Test
    void borrow_unknownMember_rejected() {
        assertThrows(MemberNotFoundException.class, () -> service.borrowBook(99, 1));
    }

    @Test
    void borrow_unknownBook_rejected() {
        assertThrows(BookNotFoundException.class, () -> service.borrowBook(1, 99));
    }

    @Test
    void borrow_noCopyLeft_rejectedAndNothingSaved() {
        service.borrowBook(1, 1);
        service.borrowBook(2, 1);   // 2 copies used
        assertThrows(BookNotAvailableException.class, () -> service.borrowBook(1, 1));
        assertEquals(2, loans.saveBorrowCalls);
        assertEquals(0, copies(1));
    }

    @Test
    void borrow_studentFourthBook_rejectedAtLimit() {
        service.borrowBook(1, 1);
        service.borrowBook(1, 2);
        service.borrowBook(1, 3);
        assertThrows(BorrowLimitExceededException.class, () -> service.borrowBook(1, 4));
        assertEquals(3, loans.saveBorrowCalls);
        assertEquals(2, copies(4));
    }

    @Test
    void borrow_passesTheMemberTypeLimitToTheRepositoryGuard() {
        // The repository re-checks the limit inside its transaction (Task 09 race fix); the number must come from Member.
        service.borrowBook(1, 1);
        assertEquals(3, loans.lastMaxActiveLoans);   // Student
        service.borrowBook(2, 2);
        assertEquals(5, loans.lastMaxActiveLoans);   // Teacher
    }

    @Test
    void borrow_teacherFourthBook_allowed_sixthRejected() {
        for (int book = 1; book <= 5; book++) {
            service.borrowBook(2, book);
        }
        assertThrows(BorrowLimitExceededException.class, () -> service.borrowBook(2, 6));
    }

    // ---- return and fine ----

    @Test
    void return_onTime_noFineAndStockRestored() {
        Loan loan = service.borrowBook(1, 1);
        Loan returned = service.returnBook(loan.getId());
        assertEquals(new BigDecimal("0.00"), returned.getFineAmount());
        assertEquals(2, copies(1));
    }

    @Test
    void return_studentFourteenDaysLate_fine14000() {
        overdueLoan(10, 1, 1);
        assertEquals(new BigDecimal("14000.00"), service.returnBook(10).getFineAmount());
    }

    @Test
    void return_teacherFourteenDaysLate_fine7000() {
        overdueLoan(11, 2, 1);
        assertEquals(new BigDecimal("7000.00"), service.returnBook(11).getFineAmount());
    }

    @Test
    void return_twice_rejected() {
        Loan loan = service.borrowBook(1, 1);
        service.returnBook(loan.getId());
        assertThrows(LoanAlreadyReturnedException.class, () -> service.returnBook(loan.getId()));
        assertEquals(2, copies(1));   // stock not increased a second time
    }

    @Test
    void return_unknownLoan_rejected() {
        assertThrows(LoanNotFoundException.class, () -> service.returnBook(999));
    }

    // ---- overdue list ----

    @Test
    void listOverdue_containsOnlyUnreturnedLateLoans() {
        overdueLoan(20, 1, 1);
        service.borrowBook(2, 2);                       // not overdue
        overdueLoan(21, 2, 3);
        service.returnBook(21);                         // late but returned
        List<Loan> overdue = service.listOverdueLoans();
        assertEquals(1, overdue.size());
        assertEquals(20, overdue.get(0).getId());
    }
}
