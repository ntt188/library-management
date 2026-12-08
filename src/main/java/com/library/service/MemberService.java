package com.library.service;

import com.library.domain.Member;
import java.util.List;

/** Business operations on members. */
public interface MemberService {
    /** @param type "STUDENT" or "TEACHER" (case-insensitive) */
    Member registerMember(String name, String email, String type);
    List<Member> listAll();
}
