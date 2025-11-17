package com.aiask.aiaskservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Component
@RequiredArgsConstructor
public class TaskConsumer {

    private final StringRedisTemplate redis;

    @RabbitListener(queues = "${app.mq.queue}")
    public void onAsk(EnqueueService.AskMsg m) {
        System.out.println("[Consumer] received rid=" + m.getRid());
        String idempKey = "idemp:" + m.getRid();
        Boolean first = redis.opsForValue().setIfAbsent(idempKey, "1", Duration.ofHours(24));
        if (Boolean.FALSE.equals(first)) return;

        String resKey = "task:res:" + m.getRid();
        try {
            // —— 下游模拟耗时 ——
            try {
                Thread.sleep(100 + new Random().nextInt(100));
            } catch (InterruptedException ie) {
                // 线程被中断：标记失败，不要抛出让 MQ 重试
//                Map<String,String> body = new HashMap<>();
//                body.put("status","FAILED");
//                body.put("error","interrupted");
//                body.put("ts", String.valueOf(System.currentTimeMillis()));
//                redis.opsForHash().putAll(resKey, body);
//                Thread.currentThread().interrupt(); // 恢复中断标志
//                return;
                redis.opsForHash().put(resKey, "status", "FAILED");
                redis.opsForHash().put(resKey, "error", "interrupted");
                redis.opsForHash().put(resKey, "ts", String.valueOf(System.currentTimeMillis()));
                Thread.currentThread().interrupt();
                return; // 不抛异常
            }

            // —— 生成 mock 答案并回写 ——
            String ans = "[mock-" + m.getModel() + "] " + m.getPayload();
            Map<String,String> body = new HashMap<>();
            body.put("status","READY");
            body.put("answer", ans);
            body.put("ts", String.valueOf(System.currentTimeMillis()));
            redis.opsForHash().putAll(resKey, body);

        } catch (Exception e) {
            // 其他异常：标记失败，并抛出给 MQ 走重试 / DLQ
            Map<String,String> body = new HashMap<>();
            body.put("status","FAILED");
            body.put("error", e.getMessage());
            body.put("ts", String.valueOf(System.currentTimeMillis()));
            redis.opsForHash().putAll(resKey, body);

        }
    }
}
