package com.library.domain;

import java.time.LocalDate;

/**
 * A library member. Abstract: concrete types (Student, Teacher) define their own
 * borrowing rules, so the service never needs "if (type == ...)" checks (polymorphism).
 */
public abstract class Member {
    private final int id;
    private final String name;
    private final String email;
    private final LocalDate joinedDate;

    protected Member(int id, String name, String email, LocalDate joinedDate) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.joinedDate = joinedDate;
    }

    /** Value stored in column member.member_type, e.g. "STUDENT". */
    public abstract String getType();

    /** Maximum number of books this member may borrow at the same time. */
    public abstract int getMaxBooks();

    /** Number of days from borrow date to due date. */
    public abstract int getLoanDays();

    /** True if a member who already has {@code activeLoans} books may not borrow another one. */
    public boolean hasReachedLimit(int activeLoans) {
        return activeLoans >= getMaxBooks();
    }

    /** Due date for a book borrowed on {@code borrowDate}. */
    public LocalDate dueDateFrom(LocalDate borrowDate) {
        return borrowDate.plusDays(getLoanDays());
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public LocalDate getJoinedDate() { return joinedDate; }

    @Override
    public String toString() {
        return String.format("Member #%d %s <%s> [%s, max %d books, %d days]",
                id, name, email, getType(), getMaxBooks(), getLoanDays());
    }
}
