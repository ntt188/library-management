package com.library.factory;

import com.library.domain.Member;
import com.library.exception.InvalidInputException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Factory: creates the right Member subclass from a type name.
 * New member types are added with {@link #register}, so this class is not edited (Open/Closed).
 */
public class MemberFactory {
    /** How to build one kind of member. */
    @FunctionalInterface
    public interface Creator {
        Member create(int id, String name, String email, LocalDate joinedDate);
    }

    private final Map<String, Creator> creators = new LinkedHashMap<>();

    public MemberFactory register(String type, Creator creator) {
        creators.put(type.trim().toUpperCase(), creator);
        return this;
    }

    public Member create(int id, String name, String email, String type, LocalDate joinedDate) {
        Creator creator = creators.get(type == null ? "" : type.trim().toUpperCase());
        if (creator == null) {
            throw new InvalidInputException("Member type must be one of " + creators.keySet());
        }
        return creator.create(id, name, email, joinedDate);
    }
}
