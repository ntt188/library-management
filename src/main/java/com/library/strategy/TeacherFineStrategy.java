package com.library.strategy;

import java.math.BigDecimal;

/** Teacher rule: 500 VND per overdue day (half of the student rate; a deliberate business rule). */
public class TeacherFineStrategy extends PerDayFineStrategy {
    public TeacherFineStrategy() {
        super(new BigDecimal("500"));
    }
}
