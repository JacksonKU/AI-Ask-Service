// src/main/java/com/aiask/aiaskservice/service/PerfLLMService.java
package com.aiask.aiaskservice.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Profile("perf")
public class PerfLLMService extends LLMService {

    // 父类有构造器，这里给个空实现即可（不调用父逻辑）
    public PerfLLMService() { super(null, null, null); }

    @Override
    public Map<String, Object> answer(String username, String question) {
        // 如要模拟轻微业务开销，可放开 3~5ms 的 sleep
        // try { Thread.sleep(3); } catch (InterruptedException ignored) {}
        return Map.of("answer", "stubbed answer", "cached", false);
    }
}
