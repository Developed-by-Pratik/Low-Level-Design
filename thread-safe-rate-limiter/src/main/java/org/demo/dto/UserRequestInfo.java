package org.demo.dto;

import java.time.Duration;
import java.time.LocalDateTime;

public class UserRequestInfo {

    private int requestCount = 0;
    private LocalDateTime windowStartTime = LocalDateTime.now();

    public synchronized boolean tryConsume(int limit, int windowSeconds) {

        LocalDateTime now = LocalDateTime.now();

        long elapsedSeconds = Duration.between(
                windowStartTime, now
        ).getSeconds();

        if (elapsedSeconds >= windowSeconds) {
            requestCount = 0;
            windowStartTime = now;
        }

        if (requestCount >= limit) return false;

        requestCount++;
        return true;
    }
}