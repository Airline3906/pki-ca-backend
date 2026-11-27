package com.pki.ca.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "seal_position", uniqueConstraints = @UniqueConstraint(columnNames = "certType"))
public class SealPosition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String certType;

    private Integer schoolX = 380;
    private Integer schoolY = 480;
    private Integer schoolWidth = 120;
    private Integer schoolHeight = 120;

    private Integer principalX = 520;
    private Integer principalY = 480;
    private Integer principalWidth = 100;
    private Integer principalHeight = 100;

    private Integer qrcodeX = 620;
    private Integer qrcodeY = 720;
    private Integer qrcodeWidth = 90;
    private Integer qrcodeHeight = 90;

    /** 该证照类型的 PDF 模板存储 key，可空 */
    @Column(length = 512)
    private String pdfTemplateKey;

    private LocalDateTime updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCertType() {
        return certType;
    }

    public void setCertType(String certType) {
        this.certType = certType;
    }

    public Integer getSchoolX() {
        return schoolX;
    }

    public void setSchoolX(Integer schoolX) {
        this.schoolX = schoolX;
    }

    public Integer getSchoolY() {
        return schoolY;
    }

    public void setSchoolY(Integer schoolY) {
        this.schoolY = schoolY;
    }

    public Integer getSchoolWidth() {
        return schoolWidth;
    }

    public void setSchoolWidth(Integer schoolWidth) {
        this.schoolWidth = schoolWidth;
    }

    public Integer getSchoolHeight() {
        return schoolHeight;
    }

    public void setSchoolHeight(Integer schoolHeight) {
        this.schoolHeight = schoolHeight;
    }

    public Integer getPrincipalX() {
        return principalX;
    }

    public void setPrincipalX(Integer principalX) {
        this.principalX = principalX;
    }

    public Integer getPrincipalY() {
        return principalY;
    }

    public void setPrincipalY(Integer principalY) {
        this.principalY = principalY;
    }

    public Integer getPrincipalWidth() {
        return principalWidth;
    }

    public void setPrincipalWidth(Integer principalWidth) {
        this.principalWidth = principalWidth;
    }

    public Integer getPrincipalHeight() {
        return principalHeight;
    }

    public void setPrincipalHeight(Integer principalHeight) {
        this.principalHeight = principalHeight;
    }

    public Integer getQrcodeX() {
        return qrcodeX;
    }

    public void setQrcodeX(Integer qrcodeX) {
        this.qrcodeX = qrcodeX;
    }

    public Integer getQrcodeY() {
        return qrcodeY;
    }

    public void setQrcodeY(Integer qrcodeY) {
        this.qrcodeY = qrcodeY;
    }

    public Integer getQrcodeWidth() {
        return qrcodeWidth;
    }

    public void setQrcodeWidth(Integer qrcodeWidth) {
        this.qrcodeWidth = qrcodeWidth;
    }

    public Integer getQrcodeHeight() {
        return qrcodeHeight;
    }

    public void setQrcodeHeight(Integer qrcodeHeight) {
        this.qrcodeHeight = qrcodeHeight;
    }

    public String getPdfTemplateKey() {
        return pdfTemplateKey;
    }

    public void setPdfTemplateKey(String pdfTemplateKey) {
        this.pdfTemplateKey = pdfTemplateKey;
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
