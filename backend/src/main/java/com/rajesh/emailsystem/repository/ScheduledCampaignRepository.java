package com.rajesh.emailsystem.repository;

import com.rajesh.emailsystem.model.ScheduleStatus;
import com.rajesh.emailsystem.model.ScheduledCampaign;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ScheduledCampaignRepository extends JpaRepository<ScheduledCampaign, Long> {

    List<ScheduledCampaign> findByUserIdOrderByIdDesc(Long userId);

    Optional<ScheduledCampaign> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = "user")
    List<ScheduledCampaign> findByEnabledTrueAndNextRunAtLessThanEqual(Instant now);

    List<ScheduledCampaign> findByStatus(ScheduleStatus status);

    void deleteByUserId(Long userId);
}
