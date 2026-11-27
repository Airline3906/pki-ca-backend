package com.pki.ca.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "system_settings")
public class SystemSettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 64)
    private String caName = "高校电子证照CA";

    @Column(length = 128)
    private String orgName = "示例大学";

    private Integer defaultValidityYears = 10;

    @Column(length = 32)
    private String signAlgorithm = "SM3WITHSM2";

    @Column(length = 16)
    private String storageType = "oss";

    @Column(length = 512)
    private String verifyBaseUrl;

    @Column(length = 256)
    private String pdfTemplatePath = "templates/graduation.pdf";

    private Boolean enableAuditLog = true;
    private Integer maxUploadSizeMb = 5;

    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCaName() {
        return caName;
    }

    public void setCaName(String caName) {
        this.caName = caName;
    }

    public String getOrgName() {
        return orgName;
    }

    public void setOrgName(String orgName) {
        this.orgName = orgName;
    }

    public Integer getDefaultValidityYears() {
        return defaultValidityYears;
    }

    public void setDefaultValidityYears(Integer defaultValidityYears) {
        this.defaultValidityYears = defaultValidityYears;
    }

    public String getSignAlgorithm() {
        return signAlgorithm;
    }

    public void setSignAlgorithm(String signAlgorithm) {
        this.signAlgorithm = signAlgorithm;
    }

    public String getStorageType() {
        return storageType;
    }

    public void setStorageType(String storageType) {
        this.storageType = storageType;
    }

    public String getVerifyBaseUrl() {
        return verifyBaseUrl;
    }

    public void setVerifyBaseUrl(String verifyBaseUrl) {
        this.verifyBaseUrl = verifyBaseUrl;
    }

    public String getPdfTemplatePath() {
        return pdfTemplatePath;
    }

    public void setPdfTemplatePath(String pdfTemplatePath) {
        this.pdfTemplatePath = pdfTemplatePath;
    }

    public Boolean getEnableAuditLog() {
        return enableAuditLog;
    }

    public void setEnableAuditLog(Boolean enableAuditLog) {
        this.enableAuditLog = enableAuditLog;
    }

    public Integer getMaxUploadSizeMb() {
        return maxUploadSizeMb;
    }

    public void setMaxUploadSizeMb(Integer maxUploadSizeMb) {
        this.maxUploadSizeMb = maxUploadSizeMb;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @PrePersist
    @PreUpdate
    public void touch() {
        updatedAt = LocalDateTime.now();
    }
}
