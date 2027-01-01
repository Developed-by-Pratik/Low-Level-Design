package org.demo.service;

public class SlidingWindowRateLimiter implements RateLimiter {

    @Override
    public boolean allowRequest(String userId) {
        // Implement sliding window logic here
        return false;
    }
}
