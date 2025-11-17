package com.aiask.aiaskservice.service;

import lombok.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.Serializable;

@Service
@RequiredArgsConstructor
public class EnqueueService {

    private final RabbitTemplate rabbit;
    @Value("${app.mq.exchange}") String ex;
    @Value("${app.mq.routing-key}") String rk;

    public void sendAsk(AskMsg msg) {
        rabbit.convertAndSend(ex, rk, msg);
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AskMsg implements Serializable {
        private String rid;     // 结果ID
        private String uid;     // 用户
        private String model;   // 路由/模型（先默认 mock）
        private String payload; // 任务负载（如问题文本）
        private long ts;        // 提交时间戳
    }
}
