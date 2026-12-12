package com.rajesh.emailsystem.repository;

import com.rajesh.emailsystem.model.EmailTemplateConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmailTemplateConfigRepository extends JpaRepository<EmailTemplateConfig, Long> {

    Optional<EmailTemplateConfig> findByUserId(Long userId);

    List<EmailTemplateConfig> findByUserIsNull();

    void deleteByUserId(Long userId);
}
