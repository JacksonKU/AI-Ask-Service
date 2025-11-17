package com.aiask.aiaskservice.service;

import com.aiask.aiaskservice.repository.QuestionRecordRepository;
import com.aiask.aiaskservice.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class AdminService {

    private final QuestionRecordRepository questionRecordRepository;
    private final UserRepository userRepository;

    public AdminService(QuestionRecordRepository questionRecordRepository, UserRepository userRepository) {
        this.questionRecordRepository = questionRecordRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Map<String, Object> clearRecords(String username) {
        if (username != null && !username.isEmpty()) {
            int deleted = questionRecordRepository.deleteByUsername(username);
            return Map.of("deleted", deleted, "user", username);
        } else {
            long total = questionRecordRepository.count();
            questionRecordRepository.deleteAll();
            return Map.of("deleted", total, "user", "ALL");
        }
    }

    public Map<String, Object> getAllUsers() {
        return Map.of("users", userRepository.findAll());
    }
}
