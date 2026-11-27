package com.pki.ca.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "certificate")
public class Certificate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long studentId;
    private Long collegeId;

    @Column(length = 32)
    private String studentNo;

    @Column(length = 64)
    private String name;

    @Column(length = 128)
    private String collegeName;

    @Column(length = 32)
    private String type;

    @Column(length = 32)
    private String status = "已签章";

    @Column(nullable = false, unique = true, length = 64)
    private String verifyToken;

    /** 短链码，用于移动端扫码，缩短二维码内容 */
    @Column(unique = true, length = 16)
    private String shortCode;

    /** 签发时间戳证明：对 token|issueTime|pdfSig 的 SM2 签名 */
    @Column(columnDefinition = "TEXT")
    private String timestampProof;

    @Column(length = 512)
    private String pdfUrl;

    @Column(length = 512)
    private String ossKey;

    @Column(columnDefinition = "TEXT")
    private String sm2Signature;

    @Column(length = 32)
    private String signAlgorithm = "SM3WITHSM2";

    private LocalDateTime issueTime;
    private LocalDateTime expireTime;

    @Column(length = 500)
    private String revokeReason;

    @Column(length = 64)
    private String revokedBy;

    private LocalDateTime revokedAt;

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

    public Long getCollegeId() {
        return collegeId;
    }

    public void setCollegeId(Long collegeId) {
        this.collegeId = collegeId;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCollegeName() {
        return collegeName;
    }

    public void setCollegeName(String collegeName) {
        this.collegeName = collegeName;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getVerifyToken() {
        return verifyToken;
    }

    public void setVerifyToken(String verifyToken) {
        this.verifyToken = verifyToken;
    }

    public String getShortCode() {
        return shortCode;
    }

    public void setShortCode(String shortCode) {
        this.shortCode = shortCode;
    }

    public String getTimestampProof() {
        return timestampProof;
    }

    public void setTimestampProof(String timestampProof) {
        this.timestampProof = timestampProof;
    }

    public String getPdfUrl() {
        return pdfUrl;
    }

    public void setPdfUrl(String pdfUrl) {
        this.pdfUrl = pdfUrl;
    }

    public String getOssKey() {
        return ossKey;
    }

    public void setOssKey(String ossKey) {
        this.ossKey = ossKey;
    }

    public String getSm2Signature() {
        return sm2Signature;
    }

    public void setSm2Signature(String sm2Signature) {
        this.sm2Signature = sm2Signature;
    }

    public String getSignAlgorithm() {
        return signAlgorithm;
    }

    public void setSignAlgorithm(String signAlgorithm) {
        this.signAlgorithm = signAlgorithm;
    }

    public LocalDateTime getIssueTime() {
        return issueTime;
    }

    public void setIssueTime(LocalDateTime issueTime) {
        this.issueTime = issueTime;
    }

    public LocalDateTime getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(LocalDateTime expireTime) {
        this.expireTime = expireTime;
    }

    public String getRevokeReason() {
        return revokeReason;
    }

    public void setRevokeReason(String revokeReason) {
        this.revokeReason = revokeReason;
    }

    public String getRevokedBy() {
        return revokedBy;
    }

    public void setRevokedBy(String revokedBy) {
        this.revokedBy = revokedBy;
    }

    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(LocalDateTime revokedAt) {
        this.revokedAt = revokedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        if (issueTime == null) issueTime = createdAt;
    }
}
