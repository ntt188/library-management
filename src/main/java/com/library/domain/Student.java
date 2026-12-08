package com.library.domain;

import java.time.LocalDate;

/** Student member: up to 3 books, 14 days. */
public class Student extends Member {
    public Student(int id, String name, String email, LocalDate joinedDate) {
        super(id, name, email, joinedDate);
    }

    @Override public String getType() { return "STUDENT"; }
    @Override public int getMaxBooks() { return 3; }
    @Override public int getLoanDays() { return 14; }
}
