package com.library.service;

import com.library.domain.Member;
import java.util.List;

/** Business operations on members. */
public interface MemberService {
    Member registerMember(String name, String email);
    List<Member> listAll();
}
