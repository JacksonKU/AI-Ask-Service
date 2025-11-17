//// 用来存放数据传输对象（DTO, Data Transfer Object）
//// 我们就会在 UserDTO 中定义我们传输用的字段，
//// 比如 username, email 等，让前端和后端交互更清晰、也更安全。
//package com.aiask.aiaskservice.dto;
//import io.swagger.v3.oas.annotations.media.Schema;
//
//public class UserDTO {
//
//    @Schema(description = "用户登录/注册请求参数")
//    private String username;
//    @Schema(description = "密码", example = "123456")
//    private String password;
//
//    // 生成 getter 和 setter 方法
//    public String getUsername() {
//        return username;
//    }
//
//    public void setUsername(String username) {
//        this.username = username;
//    }
//
//    public String getPassword() {
//        return password;
//    }
//
//    public void setPassword(String password) {
//        this.password = password;
//    }
//}

package com.aiask.aiaskservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "用户登录/注册请求参数")
public class UserDTO {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 32, message = "用户名长度需在 {min}-{max} 之间")
    @Schema(description = "用户名", example = "jackson")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需在 {min}-{max} 之间")
    @Schema(description = "密码", example = "123456")
    private String password;
}
