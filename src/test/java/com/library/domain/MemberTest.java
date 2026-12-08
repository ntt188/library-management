package com.library.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class MemberTest {
    private static final LocalDate JOINED = LocalDate.of(2026, 1, 1);

    /** Every Member subclass must be listed here. A new subclass added to this list is checked by all LSP tests. */
    static Stream<Member> allMemberTypes() {
        return Stream.of(new Student(1, "S", "s@x.com", JOINED), new Teacher(2, "T", "t@x.com", JOINED));
    }

    // ---- Liskov Substitution: every subclass honours the Member contract ----

    @ParameterizedTest
    @MethodSource("allMemberTypes")
    void lsp_maxBooksAndLoanDaysArePositive(Member m) {
        assertTrue(m.getMaxBooks() > 0, m.getType() + " maxBooks must be > 0");
        assertTrue(m.getLoanDays() > 0, m.getType() + " loanDays must be > 0");
    }

    @ParameterizedTest
    @MethodSource("allMemberTypes")
    void lsp_limitIsReachedExactlyAtMaxBooks(Member m) {
        assertFalse(m.hasReachedLimit(m.getMaxBooks() - 1));
        assertTrue(m.hasReachedLimit(m.getMaxBooks()));
        assertTrue(m.hasReachedLimit(m.getMaxBooks() + 1));
    }

    @ParameterizedTest
    @MethodSource("allMemberTypes")
    void lsp_dueDateIsBorrowDatePlusLoanDays(Member m) {
        LocalDate borrow = LocalDate.of(2026, 12, 8);
        assertEquals(borrow.plusDays(m.getLoanDays()), m.dueDateFrom(borrow));
    }

    @ParameterizedTest
    @MethodSource("allMemberTypes")
    void lsp_typeIsNotBlank(Member m) {
        assertFalse(m.getType().isBlank());
    }

    // ---- Concrete rules ----

    @Test
    void student_maxThreeBooks_fourteenDays() {
        Member s = new Student(1, "S", "s@x.com", JOINED);
        assertEquals("STUDENT", s.getType());
        assertEquals(3, s.getMaxBooks());
        assertEquals(14, s.getLoanDays());
    }

    @Test
    void teacher_maxFiveBooks_thirtyDays() {
        Member t = new Teacher(1, "T", "t@x.com", JOINED);
        assertEquals("TEACHER", t.getType());
        assertEquals(5, t.getMaxBooks());
        assertEquals(30, t.getLoanDays());
    }

    @Test
    void dueDate_crossesMonthAndYearBoundary() {
        Member s = new Student(1, "S", "s@x.com", JOINED);
        assertEquals(LocalDate.of(2027, 1, 7), s.dueDateFrom(LocalDate.of(2026, 12, 24)));
    }
}
