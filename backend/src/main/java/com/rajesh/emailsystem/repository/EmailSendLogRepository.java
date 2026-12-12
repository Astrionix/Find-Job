package com.rajesh.emailsystem.repository;

import com.rajesh.emailsystem.model.EmailSendLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailSendLogRepository extends JpaRepository<EmailSendLog, Long> {

    List<EmailSendLog> findTop500ByUserIdOrderBySentAtDesc(Long userId);

    List<EmailSendLog> findByUserIsNull();

    long countByUserId(Long userId);

    void deleteByUserId(Long userId);
}
