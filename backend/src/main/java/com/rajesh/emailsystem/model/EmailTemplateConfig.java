package com.rajesh.emailsystem.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

@Entity
@Table(name = "email_template_config")
public class EmailTemplateConfig {

    @Id
    private Long id = 1L;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @NotBlank
    @Column(nullable = false, length = 300)
    private String subjectTemplate;

    @NotBlank
    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String bodyTemplate;

    @Column(nullable = false, length = 120)
    private String targetRole = "Java Developer";

    @Column(nullable = false, length = 60)
    private String yearsExperience = "4 years";

    @Column(nullable = false, length = 150)
    private String senderName = "Rajesh Kumar Chaudhari";

    @Column(length = 50)
    private String senderPhone = "+91-8503042474";

    @Column(length = 200)
    private String senderEmail = "rajeshkumar76249@gmail.com";

    private boolean attachResume = true;

    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    public void onSave() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AppUser getUser() {
        return user;
    }

    public void setUser(AppUser user) {
        this.user = user;
    }

    public String getSubjectTemplate() {
        return subjectTemplate;
    }

    public void setSubjectTemplate(String subjectTemplate) {
        this.subjectTemplate = subjectTemplate;
    }

    public String getBodyTemplate() {
        return bodyTemplate;
    }

    public void setBodyTemplate(String bodyTemplate) {
        this.bodyTemplate = bodyTemplate;
    }

    public String getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(String targetRole) {
        this.targetRole = targetRole;
    }

    public String getYearsExperience() {
        return yearsExperience;
    }

    public void setYearsExperience(String yearsExperience) {
        this.yearsExperience = yearsExperience;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderPhone() {
        return senderPhone;
    }

    public void setSenderPhone(String senderPhone) {
        this.senderPhone = senderPhone;
    }

    public String getSenderEmail() {
        return senderEmail;
    }

    public void setSenderEmail(String senderEmail) {
        this.senderEmail = senderEmail;
    }

    public boolean isAttachResume() {
        return attachResume;
    }

    public void setAttachResume(boolean attachResume) {
        this.attachResume = attachResume;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
