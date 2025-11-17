package com.aiask.aiaskservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "提交任务请求体")
public class TaskSubmitReq {
    @Schema(description = "处理路由/模型标识", example = "mock")
    private String model;

    @NotBlank
    @Schema(description = "任务负载（例如问题文本）", example = "什么是函数式编程？")
    private String payload;
}
