package com.library.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.library.domain.Member;
import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.exception.InvalidInputException;
import com.library.factory.MemberFactory;
import com.library.service.impl.MemberServiceImpl;
import com.library.support.FakeRepositories.FakeMemberRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class MemberServiceTest {
    private MemberService service;
    private FakeMemberRepository repo;

    @BeforeEach
    void setUp() {
        repo = new FakeMemberRepository();
        MemberFactory factory = new MemberFactory().register("STUDENT", Student::new).register("TEACHER", Teacher::new);
        Clock clock = Clock.fixed(Instant.parse("2026-12-08T10:00:00Z"), ZoneOffset.UTC);
        service = new MemberServiceImpl(repo, factory, clock);
    }

    @Test
    void register_student_savedWithTodayAsJoinedDate() {
        Member m = service.registerMember("  An ", "an@x.com", "student");
        assertInstanceOf(Student.class, m);
        assertEquals("An", m.getName());
        assertEquals(LocalDate.of(2026, 12, 8), m.getJoinedDate());
        assertTrue(m.getId() > 0);
    }

    @Test
    void register_teacher_createsTeacher() {
        assertInstanceOf(Teacher.class, service.registerMember("Binh", "b@x.com", "TEACHER"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void register_blankName_rejected(String name) {
        assertThrows(InvalidInputException.class, () -> service.registerMember(name, "a@x.com", "STUDENT"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"no-at-sign"})
    void register_badEmail_rejected(String email) {
        assertThrows(InvalidInputException.class, () -> service.registerMember("A", email, "STUDENT"));
    }

    @Test
    void register_duplicateEmail_rejected() {
        service.registerMember("A", "dup@x.com", "STUDENT");
        assertThrows(InvalidInputException.class, () -> service.registerMember("B", "dup@x.com", "TEACHER"));
        assertEquals(1, service.listAll().size());
    }

    @Test
    void register_unknownType_rejected() {
        assertThrows(InvalidInputException.class, () -> service.registerMember("A", "a@x.com", "ALIEN"));
    }
}
