package com.aiask.aiaskservice.util.ratelimit;

import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisSlidingWindowRateLimiter {

    // KEYS[1]=zset key, ARGV[1]=limit, ARGV[2]=windowMillis
    private static final String LUA = """
    local k = KEYS[1]
    local limit = tonumber(ARGV[1])
    local window = tonumber(ARGV[2])

    local t = redis.call('TIME')
    local nowMs = (tonumber(t[1]) * 1000) + math.floor(tonumber(t[2]) / 1000)
    local start = nowMs - window

    redis.call('ZREMRANGEBYSCORE', k, 0, start)
    local count = redis.call('ZCARD', k)

    if count >= limit then
        local oldest = redis.call('ZRANGE', k, 0, 0, 'WITHSCORES')
        local oldestTs = tonumber(oldest[2])
        local resetMs = (oldestTs + window) - nowMs
        return {0, limit, 0, resetMs}
    else
        -- 如担心同毫秒并发覆盖，可把 member 改为 nowMs..'-'..redis.call('INCR', k..':seq')
        redis.call('ZADD', k, nowMs, tostring(nowMs))
        count = count + 1
        redis.call('PEXPIRE', k, window)
        local first = redis.call('ZRANGE', k, 0, 0, 'WITHSCORES')
        local firstTs = tonumber(first[2])
        local resetMs = (firstTs + window) - nowMs
        local remaining = limit - count
        if resetMs < 0 then resetMs = 0 end
        return {1, limit, remaining, resetMs}
    end
    """;

    public static final class Decision {
        public final boolean allowed;
        public final long limit;
        public final long remaining;
        public final long resetMs;
        public Decision(boolean allowed, long limit, long remaining, long resetMs) {
            this.allowed = allowed; this.limit = limit; this.remaining = remaining; this.resetMs = resetMs;
        }
    }

    private final StringRedisTemplate redis;

    public RedisSlidingWindowRateLimiter(StringRedisTemplate redis) { this.redis = redis; }

    public Decision decide(String key, long limit, long windowSeconds) {
        long windowMs = windowSeconds * 1000L;
        return redis.execute((RedisCallback<Decision>) con -> {
            Object raw = con.scriptingCommands().eval(
                    LUA.getBytes(), ReturnType.MULTI, 1,
                    key.getBytes(),
                    String.valueOf(limit).getBytes(),
                    String.valueOf(windowMs).getBytes()
            );
            java.util.List<?> arr = (java.util.List<?>) raw;
            long allowed = toLong(arr.get(0));
            long lim = toLong(arr.get(1));
            long remaining = toLong(arr.get(2));
            long resetMs = toLong(arr.get(3));
            return new Decision(allowed == 1L, lim, remaining, resetMs);
        });
    }

    private static long toLong(Object o) {
        if (o == null) return 0L;
        if (o instanceof Long l) return l;
        if (o instanceof Integer i) return i.longValue();
        if (o instanceof String s) return Long.parseLong(s);
        if (o instanceof byte[] b) return Long.parseLong(new String(b));
        throw new IllegalArgumentException("Unexpected type: " + o.getClass());
    }
}
