package com.pki.ca.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "aliyun.oss")
public class OssProperties {
    private String endpoint;
    private String bucket;
    private String publicDomain;
    private String accessKeyId;
    private String accessKeySecret;
    private String sealPrefix = "seals/";
    private String certificatePrefix = "certificates/";
    private String studentPhotoPrefix = "students/";
    private String templatePrefix = "templates/";

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String getPublicDomain() {
        return publicDomain;
    }

    public void setPublicDomain(String publicDomain) {
        this.publicDomain = publicDomain;
    }

    public String getAccessKeyId() {
        return accessKeyId;
    }

    public void setAccessKeyId(String accessKeyId) {
        this.accessKeyId = accessKeyId;
    }

    public String getAccessKeySecret() {
        return accessKeySecret;
    }

    public void setAccessKeySecret(String accessKeySecret) {
        this.accessKeySecret = accessKeySecret;
    }

    public String getSealPrefix() {
        return sealPrefix;
    }

    public void setSealPrefix(String sealPrefix) {
        this.sealPrefix = sealPrefix;
    }

    public String getCertificatePrefix() {
        return certificatePrefix;
    }

    public void setCertificatePrefix(String certificatePrefix) {
        this.certificatePrefix = certificatePrefix;
    }

    public String getStudentPhotoPrefix() {
        return studentPhotoPrefix;
    }

    public void setStudentPhotoPrefix(String studentPhotoPrefix) {
        this.studentPhotoPrefix = studentPhotoPrefix;
    }

    public String getTemplatePrefix() {
        return templatePrefix;
    }

    public void setTemplatePrefix(String templatePrefix) {
        this.templatePrefix = templatePrefix;
    }
}
