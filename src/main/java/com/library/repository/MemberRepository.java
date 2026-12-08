package com.library.repository;

import com.library.domain.Member;
import java.util.List;
import java.util.Optional;

/** Data access contract for Member. */
public interface MemberRepository {
    /** Inserts a new member and returns it with the generated id. */
    Member save(Member member);
    Optional<Member> findById(int id);
    List<Member> findAll();
    boolean existsByEmail(String email);
}
