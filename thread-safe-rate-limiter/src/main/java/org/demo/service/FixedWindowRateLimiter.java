package org.demo.service;

import org.demo.dto.UserRequestInfo;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class FixedWindowRateLimiter implements RateLimiter {

    private final Map<String, UserRequestInfo> userRequests
            = new ConcurrentHashMap<>();

    private final int LIMIT = 5;
    private final int WINDOW_SECONDS = 60;

    @Override
    public boolean allowRequest(String userId) {

        UserRequestInfo info = userRequests.computeIfAbsent(
                userId, id -> new UserRequestInfo()
        );

        return info.tryConsume(LIMIT, WINDOW_SECONDS);
    }
}
