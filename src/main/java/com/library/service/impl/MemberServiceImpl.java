package com.library.service.impl;

import com.library.domain.Member;
import com.library.domain.Student;
import com.library.domain.Teacher;
import com.library.exception.InvalidInputException;
import com.library.repository.MemberRepository;
import com.library.service.MemberService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

public class MemberServiceImpl implements MemberService {
    private final MemberRepository memberRepository;
    private final Clock clock;

    public MemberServiceImpl(MemberRepository memberRepository, Clock clock) {
        this.memberRepository = memberRepository;
        this.clock = clock;
    }

    @Override
    public Member registerMember(String name, String email, String type) {
        if (name == null || name.isBlank()) {
            throw new InvalidInputException("Name must not be blank");
        }
        if (email == null || !email.contains("@")) {
            throw new InvalidInputException("Email is not valid");
        }
        if (memberRepository.existsByEmail(email.trim())) {
            throw new InvalidInputException("Email " + email.trim() + " is already registered");
        }
        LocalDate today = LocalDate.now(clock);
        // Task 05 will move this switch into a MemberFactory.
        Member member = switch (type == null ? "" : type.trim().toUpperCase()) {
            case "STUDENT" -> new Student(0, name.trim(), email.trim(), today);
            case "TEACHER" -> new Teacher(0, name.trim(), email.trim(), today);
            default -> throw new InvalidInputException("Member type must be STUDENT or TEACHER");
        };
        return memberRepository.save(member);
    }

    @Override
    public List<Member> listAll() {
        return memberRepository.findAll();
    }
}
