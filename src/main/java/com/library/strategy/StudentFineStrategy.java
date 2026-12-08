package com.library.strategy;

import java.math.BigDecimal;

/** Student rule: 1000 VND per overdue day. */
public class StudentFineStrategy extends PerDayFineStrategy {
    public StudentFineStrategy() {
        super(new BigDecimal("1000"));
    }
}
