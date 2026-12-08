package com.library.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LoanTest {
    private static final LocalDate BORROW = LocalDate.of(2026, 11, 10);
    private static final LocalDate DUE = LocalDate.of(2026, 11, 24);

    private Loan newLoan() { return new Loan(1, 1, 1, BORROW, DUE); }

    @Test
    void newLoan_isNotReturned() {
        assertFalse(newLoan().isReturned());
    }

    @Test
    void onDueDate_isNotOverdue() {
        assertFalse(newLoan().isOverdue(DUE));
    }

    @Test
    void dayAfterDue_isOverdue() {
        assertTrue(newLoan().isOverdue(DUE.plusDays(1)));
    }

    @Test
    void daysOverdue_countsFromDueDate() {
        assertEquals(14, newLoan().daysOverdue(LocalDate.of(2026, 12, 8)));
    }

    @Test
    void daysOverdue_neverNegativeBeforeDue() {
        assertEquals(0, newLoan().daysOverdue(BORROW));
    }

    @Test
    void returnedLoan_isNotOverdueAndMeasuresToReturnDate() {
        Loan l = newLoan();
        l.markReturned(DUE.plusDays(3), new BigDecimal("3000.00"));
        assertTrue(l.isReturned());
        assertFalse(l.isOverdue(DUE.plusDays(30)));
        assertEquals(3, l.daysOverdue(DUE.plusDays(30)));
    }

    @Test
    void markReturnedTwice_rejected() {
        Loan l = newLoan();
        l.markReturned(DUE, BigDecimal.ZERO);
        assertThrows(IllegalStateException.class, () -> l.markReturned(DUE, BigDecimal.ZERO));
    }

    @Test
    void dueBeforeBorrow_rejected() {
        assertThrows(IllegalArgumentException.class, () -> new Loan(1, 1, 1, DUE, BORROW));
    }
}
