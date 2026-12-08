package com.library.factory;

import com.library.exception.InvalidInputException;
import com.library.strategy.FineStrategy;
import java.util.LinkedHashMap;
import java.util.Map;

/** Factory: finds the FineStrategy for a member type. New rules are added with {@link #register}. */
public class FineStrategyFactory {
    private final Map<String, FineStrategy> strategies = new LinkedHashMap<>();

    public FineStrategyFactory register(String memberType, FineStrategy strategy) {
        strategies.put(memberType.trim().toUpperCase(), strategy);
        return this;
    }

    public FineStrategy forMemberType(String memberType) {
        FineStrategy strategy = strategies.get(memberType == null ? "" : memberType.trim().toUpperCase());
        if (strategy == null) {
            throw new InvalidInputException("No fine rule for member type " + memberType);
        }
        return strategy;
    }
}
