package com.library.strategy;

import java.math.BigDecimal;

/** Fine = fixed amount per overdue day. Reused by member types that differ only by the rate. */
public class PerDayFineStrategy implements FineStrategy {
    private final BigDecimal ratePerDay;

    public PerDayFineStrategy(BigDecimal ratePerDay) {
        if (ratePerDay == null || ratePerDay.signum() < 0) {
            throw new IllegalArgumentException("Rate per day must not be negative");
        }
        this.ratePerDay = ratePerDay;
    }

    @Override
    public BigDecimal calculate(long daysOverdue) {
        return ratePerDay.multiply(BigDecimal.valueOf(Math.max(0, daysOverdue))).setScale(2);
    }
}
