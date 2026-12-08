package com.library.strategy;

import java.math.BigDecimal;

/** Strategy: how a fine is calculated for a book returned late. One implementation per fine rule. */
public interface FineStrategy {
    /** @param daysOverdue number of days late (0 or more); returns the fine in VND with 2 decimals. */
    BigDecimal calculate(long daysOverdue);
}
