package com.library.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FineStrategyTest {
    @ParameterizedTest
    @CsvSource({"0,0.00", "1,1000.00", "14,14000.00"})
    void student_1000PerDay(long days, String expected) {
        assertEquals(new BigDecimal(expected), new StudentFineStrategy().calculate(days));
    }

    @ParameterizedTest
    @CsvSource({"0,0.00", "1,500.00", "14,7000.00"})
    void teacher_500PerDay(long days, String expected) {
        assertEquals(new BigDecimal(expected), new TeacherFineStrategy().calculate(days));
    }

    @Test
    void negativeDays_treatedAsZero() {
        assertEquals(new BigDecimal("0.00"), new StudentFineStrategy().calculate(-5));
    }

    @Test
    void negativeRate_rejected() {
        assertThrows(IllegalArgumentException.class, () -> new PerDayFineStrategy(new BigDecimal("-1")));
    }

    @Test
    void customRule_canBeAddedWithoutChangingExistingOnes() {
        FineStrategy flat = days -> days > 0 ? new BigDecimal("50000.00") : new BigDecimal("0.00");
        assertEquals(new BigDecimal("50000.00"), flat.calculate(3));
    }
}
