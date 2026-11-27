package com.pki.ca.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "student_notification")
public class StudentNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long studentId;

    /** APPROVED / REJECTED / EXPIRY */
    @Column(length = 32)
    private String type;

    @Column(length = 128)
    private String title;

    @Column(length = 500)
    private String content;

    private Long relatedApplicationId;
    private Long relatedCertificateId;

    private boolean readFlag = false;

    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getRelatedApplicationId() {
        return relatedApplicationId;
    }

    public void setRelatedApplicationId(Long relatedApplicationId) {
        this.relatedApplicationId = relatedApplicationId;
    }

    public Long getRelatedCertificateId() {
        return relatedCertificateId;
    }

    public void setRelatedCertificateId(Long relatedCertificateId) {
        this.relatedCertificateId = relatedCertificateId;
    }

    public boolean isReadFlag() {
        return readFlag;
    }

    public void setReadFlag(boolean readFlag) {
        this.readFlag = readFlag;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
