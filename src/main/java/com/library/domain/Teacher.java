package com.library.domain;

import java.time.LocalDate;

/** Teacher member: up to 5 books, 30 days. */
public class Teacher extends Member {
    public Teacher(int id, String name, String email, LocalDate joinedDate) {
        super(id, name, email, joinedDate);
    }

    @Override public String getType() { return "TEACHER"; }
    @Override public int getMaxBooks() { return 5; }
    @Override public int getLoanDays() { return 30; }
}
