package com.library.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.exception.InvalidInputException;
import com.library.strategy.StudentFineStrategy;
import com.library.strategy.TeacherFineStrategy;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class FactoryTest {
    private static final LocalDate D = LocalDate.of(2026, 12, 8);

    private MemberFactory members() {
        return new MemberFactory().register("STUDENT", Student::new).register("TEACHER", Teacher::new);
    }

    private FineStrategyFactory fines() {
        return new FineStrategyFactory()
                .register("STUDENT", new StudentFineStrategy())
                .register("TEACHER", new TeacherFineStrategy());
    }

    @Test
    void memberFactory_createsRightSubclass() {
        assertInstanceOf(Student.class, members().create(1, "A", "a@x.com", "STUDENT", D));
        assertInstanceOf(Teacher.class, members().create(1, "A", "a@x.com", "TEACHER", D));
    }

    @Test
    void memberFactory_isCaseAndSpaceInsensitive() {
        assertInstanceOf(Teacher.class, members().create(1, "A", "a@x.com", " teacher ", D));
    }

    @Test
    void memberFactory_unknownOrNullType_rejected() {
        assertThrows(InvalidInputException.class, () -> members().create(1, "A", "a@x.com", "ALIEN", D));
        assertThrows(InvalidInputException.class, () -> members().create(1, "A", "a@x.com", null, D));
    }

    @Test
    void fineFactory_returnsStrategyPerType() {
        assertEquals(new BigDecimal("1000.00"), fines().forMemberType("STUDENT").calculate(1));
        assertEquals(new BigDecimal("500.00"), fines().forMemberType("TEACHER").calculate(1));
    }

    @Test
    void fineFactory_unknownType_rejected() {
        assertThrows(InvalidInputException.class, () -> fines().forMemberType("ALIEN"));
    }
}
