package com.aiask.aiaskservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class QuotaService {

    private final StringRedisTemplate redis;
    private final DefaultRedisScript<Long> decrScript;

    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("yyyyMMdd");

    public Map<String, Object> query(String uid) {
        String dKey = dailyKey(uid);
        String bKey = balanceKey(uid);

        long daily   = 0;
        long balance = 0;
        try {
            String d = redis.opsForValue().get(dKey);
            String b = redis.opsForValue().get(bKey);
            if (d != null) daily   = Long.parseLong(d);
            if (b != null) balance = Long.parseLong(b);
        } catch (NumberFormatException e) {
            // ignore 或者打日志
        }

        return Map.of(
                "uid", uid,
                "daily", daily,
                "balance", balance
        );
    }
    private String dailyKey(String uid) {
        return "quota:user:" + uid + ":" + LocalDate.now().format(DF);
    }
    private String balanceKey(String uid) {
        return "quota:user:" + uid + ":balance";
    }

    /** 尝试扣当日额度（默认 need=1） */
    public boolean tryConsumeDaily(String uid, long need) {
        String key = dailyKey(uid);
        Long r = redis.execute(decrScript, Collections.singletonList(key), String.valueOf(need));
        // 给日额度 key 一个合理 TTL（48h），避免冷启动永远不过期
//        redis.expire(key, 48, TimeUnit.HOURS);
        redis.boundValueOps(key).expire(48, TimeUnit.HOURS);
        return r != null && r >= 0;
    }

    /** 尝试扣余额额度（默认 need=1） */
    public boolean tryConsumeBalance(String uid, long need) {
        String key = balanceKey(uid);
        Long r = redis.execute(decrScript, Collections.singletonList(key), String.valueOf(need));
        return r != null && r >= 0;
    }

    public void refundDaily(String uid, long n) {
        String key = "quota:user:" + uid + ":" + LocalDate.now().format(DF);
        redis.opsForValue().increment(key, n);
    }

    public void refundBalance(String uid, long n) {
        String key = "quota:user:" + uid + ":balance";
        redis.opsForValue().increment(key, n);
    }

    /** 余额充值（正数累加） */
    public long rechargeBalance(String uid, long amount) {
        return redis.opsForValue().increment(balanceKey(uid), amount);
    }
}
