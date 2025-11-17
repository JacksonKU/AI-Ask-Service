// src/main/java/com/aiask/aiaskservice/dto/AskRequestDTO.java
package com.aiask.aiaskservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "提问请求体")
public class AskRequestDTO {

    @NotBlank(message = "问题内容不能为空")
    @Size(max = 2000, message = "问题内容不能超过 {max} 个字符")
    @Schema(description = "用户提出的问题", example = "什么是函数式编程？")
    private String question;

}