package com.library.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A borrowing record linking one Member to one Book. */
public class Loan {
    private final int id;
    private final int bookId;
    private final int memberId;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;      // null while the book is still borrowed
    private BigDecimal fineAmount;

    /** Creates a new loan that has not been returned yet. */
    public Loan(int id, int bookId, int memberId, LocalDate borrowDate, LocalDate dueDate) {
        this(id, bookId, memberId, borrowDate, dueDate, null, BigDecimal.ZERO);
    }

    public Loan(int id, int bookId, int memberId, LocalDate borrowDate, LocalDate dueDate,
                LocalDate returnDate, BigDecimal fineAmount) {
        if (dueDate.isBefore(borrowDate)) {
            throw new IllegalArgumentException("Due date must not be before borrow date");
        }
        this.id = id;
        this.bookId = bookId;
        this.memberId = memberId;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.fineAmount = fineAmount;
    }

    public boolean isReturned() {
        return returnDate != null;
    }

    /** True if the book is still out and today is after the due date. */
    public boolean isOverdue(LocalDate today) {
        return !isReturned() && today.isAfter(dueDate);
    }

    /** Days late: measured to the return date if returned, otherwise to {@code asOf}. Never negative. */
    public long daysOverdue(LocalDate asOf) {
        LocalDate end = isReturned() ? returnDate : asOf;
        return Math.max(0, ChronoUnit.DAYS.between(dueDate, end));
    }

    public void markReturned(LocalDate date, BigDecimal fine) {
        if (isReturned()) {
            throw new IllegalStateException("Loan " + id + " is already returned");
        }
        this.returnDate = date;
        this.fineAmount = fine;
    }

    public int getId() { return id; }
    public int getBookId() { return bookId; }
    public int getMemberId() { return memberId; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public BigDecimal getFineAmount() { return fineAmount; }

    @Override
    public String toString() {
        return String.format("Loan #%d book=%d member=%d borrowed=%s due=%s returned=%s fine=%s",
                id, bookId, memberId, borrowDate, dueDate,
                returnDate == null ? "-" : returnDate.toString(), fineAmount.toPlainString());
    }
}
