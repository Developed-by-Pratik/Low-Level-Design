LLD Day 1: Thread-safe Rate Limiter
Why this one first: it showed up in the loops from last night's briefing (Cigna's gateway rate limiter, Airtel's thread-safe rate limiter), and it tests exactly what 3-year LLD rounds test: classes, interfaces, SOLID, and thread safety. Your LLD tracker was 2/10 on Dec 27, so this is the gap to close first.
Timebox: 45 minutes. Talk out loud the whole time, like the interviewer is sitting there.
1. Clarifying questions to ask first (2 min)
   Asking these before coding is half the marks at 3 years:
   Limit per user, per IP, or per API key? (Assume per user ID.)
   Fixed window, sliding window, or token bucket? (Propose token bucket, it allows short bursts.)
   Single server or distributed? (Start single server, mention Redis at the end.)
   What happens when the limit is hit: reject, or queue? (Reject with 429.)
   Should limits be configurable per user tier (free vs premium)?
2. The design to draw (5 min)
```
RateLimiter (interface)
  boolean allowRequest(String userId)

TokenBucketRateLimiter implements RateLimiter
  ConcurrentHashMap<String, TokenBucket> buckets
  int capacity, refillTokensPerSecond

TokenBucket
  double tokens
  long lastRefillTime
  synchronized boolean tryConsume()
```
Key point to say out loud: the map is concurrent so different users never block each other, and each bucket locks only itself, so contention stays per user. One global lock would work but kills throughput, and interviewers listen for that trade-off.
3. Core logic (the part to code)
Refill is lazy: no background thread. On each request, compute how many tokens time has earned since the last check, cap at capacity, then try to spend one.
```java
public class TokenBucket {
    private final int capacity;
    private final double refillRatePerSecond;
    private double tokens;
    private long lastRefillNanos;

    public TokenBucket(int capacity, double refillRatePerSecond) {
        this.capacity = capacity;
        this.refillRatePerSecond = refillRatePerSecond;
        this.tokens = capacity;              // start full, allow initial burst
        this.lastRefillNanos = System.nanoTime();
    }

    public synchronized boolean tryConsume() {
        refill();
        if (tokens >= 1) {
            tokens -= 1;
            return true;
        }
        return false;
    }

    private void refill() {
        long now = System.nanoTime();
        double elapsedSeconds = (now - lastRefillNanos) / 1_000_000_000.0;
        tokens = Math.min(capacity, tokens + elapsedSeconds * refillRatePerSecond);
        lastRefillNanos = now;
    }
}
```
```java
public class TokenBucketRateLimiter implements RateLimiter {
    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final int capacity;
    private final double refillRatePerSecond;

    public TokenBucketRateLimiter(int capacity, double refillRatePerSecond) {
        this.capacity = capacity;
        this.refillRatePerSecond = refillRatePerSecond;
    }

    @Override
    public boolean allowRequest(String userId) {
        TokenBucket bucket = buckets.computeIfAbsent(userId,
                id -> new TokenBucket(capacity, refillRatePerSecond));
        return bucket.tryConsume();
    }
}
```
Details worth naming: `computeIfAbsent` is atomic, so two threads racing for a new user create one bucket, not two. `nanoTime` instead of `currentTimeMillis` because it is monotonic and immune to clock changes.
4. Follow-ups they will ask, with one-line answers
Fixed window vs sliding window vs token bucket? Fixed window is simplest but allows 2x burst at the boundary. Sliding window is accurate but stores timestamps. Token bucket allows controlled bursts with O(1) memory per user.
Memory growth? One bucket per user forever. Fix: evict buckets idle beyond a TTL, or use a scheduled cleanup. Name it before they ask.
Distributed across servers? Move buckets to Redis, use a Lua script so refill-plus-consume stays atomic. Local buckets per server over-allow by the server count.
Different limits per tier? Pass a config object or a strategy per tier instead of hardcoding capacity. That is the Open/Closed point.
Fairness / starvation? Token bucket is first-come; if fairness matters, queueing or leaky bucket smooths output instead.
5. Self-check before you call it done
[ ] I asked clarifying questions before coding
[ ] Interface first, implementation second
[ ] I explained why the lock is per bucket, not global
[ ] I named the memory leak (buckets never evicted) unprompted
[ ] I can say the Redis answer in two lines
Tomorrow's problem
Day 2: thread-safe LRU cache (HashMap + doubly linked list, then the concurrency story). It was in the HCLTech loop last night too.
January note: applying starts today per your plan, and the first scan lands at 10:18 AM. Jan 1 is a holiday for most companies, so if today's scan looks thin, that is the calendar, not the market. Judge January from next week.