package org.demo;

import org.demo.service.FixedWindowRateLimiter;
import org.demo.service.RateLimiter;
import org.demo.service.TokenBucketRateLimiter;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {
    static void main() {
//        RateLimiter limiter = new FixedWindowRateLimiter();

        /*
        RateLimiter limiter = new TokenBucketRateLimiter(5, 1);

        for(int i = 0; i < 10; i++) {

            if (i == 5) {
                try {
                    Thread.sleep(2000); // Sleep for 2 seconds to allow token refill
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }

            boolean allowed = limiter.allowRequest("user1");
            System.out.println("Request " + (i + 1) + ": " + (allowed ? "Allowed" : "Denied"));
        }

        */

        RateLimiter limiter = new TokenBucketRateLimiter(5, 1);

        ExecutorService executor = Executors.newFixedThreadPool(10);
        for (int i = 0; i < 10; i++) {
            executor.submit(() -> {
                boolean allowed = limiter.allowRequest("user1");
                System.out.println(Thread.currentThread().getName() + ": " + (allowed ? "Allowed" : "Denied"));
            });
        }
        executor.shutdown();
    }
}
