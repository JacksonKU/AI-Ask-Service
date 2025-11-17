package com.aiask.aiaskservice.controller;

import com.aiask.aiaskservice.dto.TaskSubmitReq;
import com.aiask.aiaskservice.service.EnqueueService;
import com.aiask.aiaskservice.service.QuotaService;
import com.aiask.aiaskservice.util.HashUtil;
import com.aiask.aiaskservice.util.ratelimit.RateLimit;
import com.aiask.aiaskservice.util.ratelimit.RateLimits;
import com.aiask.aiaskservice.util.ratelimit.Scope;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/task")
@Tag(name = "配额网关-任务接口")
public class TaskController {

    @Resource private QuotaService quota;
    @Resource private EnqueueService enqueue;
    @Resource private StringRedisTemplate redis;

    @Value("${app.result.ttl-hours}") long resultTtlHours;
    @Value("${app.dedup.ttl-hours}") long dedupTtlHours;

    /** 提交任务：限流(注解) → 去重 → 扣配额 → 写PENDING → 入队 → 返回rid */
    @PreAuthorize("hasAuthority('ROLE_USER')")
    @RateLimits({
            @RateLimit(name="task-per-minute", limit=60, windowSeconds=60, scope= Scope.USER), //60
            @RateLimit(name="task-per-day",    limit=200, windowSeconds=86400, scope= Scope.USER) //200
    })
    @PostMapping("/submit")
    public Map<String,Object> submit(@RequestBody @Valid TaskSubmitReq req, Principal principal){

        String uid   = principal.getName();
        String model = (req.getModel()==null || req.getModel().isBlank()) ? "mock" : req.getModel();
        String hash  = HashUtil.sha256(req.getPayload());

        log.info("==> submit called, uid={}, model={}, payloadHash={}", uid, model, hash);

        // 1) 去重
        String dedupKey = "task:dedup:" + uid + ":" + model + ":" + hash;
        String oldRid = redis.opsForValue().get(dedupKey);
        if (oldRid != null) {
            // 这里不能调 fetchResult，直接返回 rid 即可
            return Map.of(
                    "code", 0,
                    "rid", oldRid,
                    "status", "PENDING"
            );
        }

        // 2) 扣配额
        boolean usedDaily = false, usedBalance = false;
        if (quota.tryConsumeDaily(uid, 1)) {
            usedDaily = true;
        } else if (quota.tryConsumeBalance(uid, 1)) {
            usedBalance = true;
        } else {
            return Map.of("code",402,"msg","quota exceeded, please recharge");
        }

        // 3) 写PENDING并设置TTL
        String rid = UUID.randomUUID().toString();
        String resKey = "task:res:" + rid;
        long now = System.currentTimeMillis();
        redis.opsForHash().put(resKey, "status", "PENDING");
        redis.opsForHash().put(resKey, "ts", String.valueOf(now));
//        redis.expire(resKey, resultTtlHours, TimeUnit.HOURS);
        redis.boundHashOps(resKey).expire(resultTtlHours, TimeUnit.HOURS);

        // 4) 去重键记录 rid
        redis.opsForValue().set(dedupKey, rid, dedupTtlHours, TimeUnit.HOURS);

        try {
            enqueue.sendAsk(new EnqueueService.AskMsg(rid, uid, model, req.getPayload(), now));
            return Map.of("code",0,"rid",rid,"status","PENDING","ts", String.valueOf(now));
        } catch (Exception e) {
            if (usedDaily)   quota.refundDaily(uid, 1);
            if (usedBalance) quota.refundBalance(uid, 1);
            redis.opsForHash().put(resKey, "status", "FAILED");
            redis.opsForHash().put(resKey, "error", "enqueue failed: " + e.getMessage());
//            redis.expire(resKey, 10, TimeUnit.MINUTES);
            redis.boundHashOps(resKey).expire(10, TimeUnit.MINUTES);
            redis.delete(dedupKey);
            return Map.of("code",500,"msg","enqueue failed");
        }
    }

    /** 查询结果：从 Redis 读取 task:res:{rid} */
    @PreAuthorize("hasAuthority('ROLE_USER')")
    @GetMapping("/result")
    public Map<String,Object> result(@RequestParam String rid){
        return fetchResult(rid);
    }

    private Map<String,Object> fetchResult(String rid){
        Map<Object,Object> m = redis.opsForHash().entries("task:res:"+rid);
        if (m==null || m.isEmpty()) return Map.of("code",404,"msg","not found");
        Map<String,Object> r = new HashMap<>();
        m.forEach((k,v)-> r.put(String.valueOf(k), v));
        r.putIfAbsent("code",0);
        r.put("rid",rid);
        return r;
    }
}
