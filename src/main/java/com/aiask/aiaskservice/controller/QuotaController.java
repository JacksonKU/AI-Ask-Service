package com.aiask.aiaskservice.controller;

import com.aiask.aiaskservice.service.QuotaService;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/quota")
@RequiredArgsConstructor
public class QuotaController {

    private final RedissonClient redisson;
    private final org.springframework.data.redis.core.StringRedisTemplate redis;
    private final QuotaService quotaService;

    public record RechargeReq(String uid, long amount, String rechargeId) {}

    /** POST /api/quota/recharge  —— RLock + 幂等键 */
    @PostMapping("/recharge")
    public Map<String,Object> recharge(@RequestBody RechargeReq r) throws InterruptedException {
        String lockKey = "lock:quota:" + r.uid();
        RLock lock = redisson.getLock(lockKey);

        if (!lock.tryLock(3, 10, TimeUnit.SECONDS)) {
            return Map.of("code", 423, "msg", "busy");
        }
        try {
            String idemKey = "recharge:id:" + r.rechargeId();
            Boolean ok = redis.opsForValue().setIfAbsent(idemKey, "1", Duration.ofHours(24));
            if (Boolean.FALSE.equals(ok)) {
                return Map.of("code", 409, "msg", "duplicate");
            }

            long cur = quotaService.rechargeBalance(r.uid(), r.amount());
            return Map.of("code", 0, "msg", "ok", "balance", cur);
        } finally {
            lock.unlock();
        }
    }

    @GetMapping("/me")
    public Map<String,Object> me(java.security.Principal principal) {
        String uid = principal.getName();
        // 你需要在 QuotaService 里实现 query 方法，返回 daily/balance 等
        return quotaService.query(uid);
    }
}
