package com.rajesh.emailsystem.repository;

import com.rajesh.emailsystem.model.SmtpSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SmtpSettingsRepository extends JpaRepository<SmtpSettings, Long> {

    Optional<SmtpSettings> findByUserId(Long userId);

    List<SmtpSettings> findByUserIsNull();

    void deleteByUserId(Long userId);
}
