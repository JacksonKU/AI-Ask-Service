package com.aiask.aiaskservice.repository;

import com.aiask.aiaskservice.entity.QuestionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import jakarta.transaction.Transactional;

public interface QuestionRecordRepository extends JpaRepository<QuestionRecord, Long> {
    Page<QuestionRecord> findByUsername(String username, Pageable pageable);

    @Transactional
    int deleteByUsername(String username);
}

