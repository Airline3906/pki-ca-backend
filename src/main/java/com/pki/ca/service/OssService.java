package com.pki.ca.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.ObjectMetadata;
import com.pki.ca.common.BusinessException;
import com.pki.ca.config.OssProperties;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.UUID;

@Service
public class OssService {
    private final OssProperties ossProperties;
    private OSS ossClient;

    public OssService(OssProperties ossProperties) {
        this.ossProperties = ossProperties;
    }

    @PostConstruct
    public void init() {
        String ak = ossProperties.getAccessKeyId();
        String sk = ossProperties.getAccessKeySecret();
        if (ak != null && !ak.isBlank() && sk != null && !sk.isBlank()) {
            ossClient = new OSSClientBuilder().build(
                    ossProperties.getEndpoint(), ak, sk);
        }
    }

    @PreDestroy
    public void destroy() {
        if (ossClient != null) ossClient.shutdown();
    }

    public String upload(String prefix, String originalFilename, byte[] bytes, String contentType) {
        ensureClient();
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf('.'));
        }
        String key = prefix + UUID.randomUUID() + ext;
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentLength(bytes.length);
        if (contentType != null) meta.setContentType(contentType);
        ossClient.putObject(ossProperties.getBucket(), key, new ByteArrayInputStream(bytes), meta);
        return key;
    }

    public String upload(String prefix, MultipartFile file) {
        try {
            String contentType = file.getContentType();
            return upload(prefix, file.getOriginalFilename(), file.getBytes(), contentType);
        } catch (Exception e) {
            throw new BusinessException("OSS 上传失败: " + e.getMessage());
        }
    }

    public byte[] download(String key) {
        ensureClient();
        try (InputStream in = ossClient.getObject(ossProperties.getBucket(), key).getObjectContent()) {
            return in.readAllBytes();
        } catch (Exception e) {
            throw new BusinessException("OSS 下载失败: " + e.getMessage());
        }
    }

    public void delete(String key) {
        if (key != null && !key.isBlank() && ossClient != null) {
            ossClient.deleteObject(ossProperties.getBucket(), key);
        }
    }

    public String publicUrl(String key) {
        if (key == null || key.isBlank()) return null;
        String domain = ossProperties.getPublicDomain();
        if (domain.endsWith("/")) domain = domain.substring(0, domain.length() - 1);
        return domain + "/" + key;
    }

    private void ensureClient() {
        if (ossClient == null) throw new BusinessException("OSS 未配置");
    }
}
