package org.demo.service;

import org.demo.dto.TokenBucket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TokenBucketRateLimiter implements RateLimiter {

    private final Map<String, TokenBucket> buckets
            = new ConcurrentHashMap<>();

    private final int capacity;
    private final double refillRatePerSecond;

    public TokenBucketRateLimiter(int capacity,
                                  double refillRatePerSecond) {
        this.capacity = capacity;
        this.refillRatePerSecond = refillRatePerSecond;
    }

    @Override
    public boolean allowRequest(String userId) {
        TokenBucket tokenBucket = buckets.computeIfAbsent(
                userId, id -> new TokenBucket(capacity, refillRatePerSecond)
        );
        return tokenBucket.tryConsume();
    }
}