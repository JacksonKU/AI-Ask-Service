package com.aiask.aiaskservice.service;

import java.util.Map;
import java.util.HashMap;

import org.springframework.security.crypto.password.PasswordEncoder;
import com.aiask.aiaskservice.dto.UserDTO;
import com.aiask.aiaskservice.entity.User;
import com.aiask.aiaskservice.repository.UserRepository;
import com.aiask.aiaskservice.util.JwtUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.aiask.aiaskservice.exception.UsernameAlreadyExistsException;
import org.springframework.security.authentication.BadCredentialsException;



@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
//    private final BCryptPasswordEncoder encoder;

    private final PasswordEncoder encoder;

    public String register(UserDTO dto) {
        if (userRepository.findByUsername(dto.getUsername()).isPresent()) {
            throw new BadCredentialsException("用户名已存在");
        }
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(encoder.encode(dto.getPassword()));
        user.setPreferredModel("openai/gpt-3.5-turbo");
        userRepository.save(user);
        return "注册成功";
    }

//    public String login(UserDTO dto) {
    public Map<String, Object> login(UserDTO dto){
    User user = userRepository.findByUsername(dto.getUsername())
                .orElseThrow(() -> new RuntimeException("用户名或密码错误"));

        if (!encoder.matches(dto.getPassword(), user.getPassword())) {
//            throw new RuntimeException("用户名或密码错误");
            throw new BadCredentialsException("用户名或密码错误");
        }
//        return JwtUtils.generateToken(user.getUsername());
//        登录成功返回信息标准化
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "登录成功");
        response.put("token", JwtUtils.generateToken(user.getUsername()));
        return response;
    }

public String switchModel(String username, String model) {
    User user = userRepository.findByUsername(username)
            .orElseThrow(() -> new RuntimeException("用户不存在"));

    user.setPreferredModel(model);
    userRepository.save(user);
    return "模型已切换为：" + model;
}


}
