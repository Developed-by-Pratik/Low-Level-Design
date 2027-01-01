package org.demo.service;

public interface RateLimiter {
    boolean allowRequest(String userId);
}
