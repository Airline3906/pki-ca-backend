package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.config.AppProperties;
import com.pki.ca.config.OssProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class StorageService {
    private final AppProperties appProperties;
    private final OssProperties ossProperties;
    private final OssService ossService;
    private final Path localRoot;

    public StorageService(AppProperties appProperties, OssProperties ossProperties, OssService ossService) {
        this.appProperties = appProperties;
        this.ossProperties = ossProperties;
        this.ossService = ossService;
        this.localRoot = Paths.get(appProperties.getLocalStorageDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(localRoot);
        } catch (IOException e) {
            throw new BusinessException("创建本地存储目录失败");
        }
    }

    public boolean useOss() {
        return "oss".equalsIgnoreCase(appProperties.getStorageType())
                && ossProperties.getAccessKeyId() != null
                && !ossProperties.getAccessKeyId().isBlank()
                && ossProperties.getAccessKeySecret() != null
                && !ossProperties.getAccessKeySecret().isBlank();
    }

    public String upload(String prefix, MultipartFile file) {
        if (useOss()) {
            try {
                return ossService.upload(prefix, file);
            } catch (Exception e) {
                return uploadLocal(prefix, file.getOriginalFilename(), readBytes(file));
            }
        }
        return uploadLocal(prefix, file.getOriginalFilename(), readBytes(file));
    }

    public String upload(String prefix, String filename, byte[] bytes, String contentType) {
        if (useOss()) {
            try {
                return ossService.upload(prefix, filename, bytes, contentType);
            } catch (Exception e) {
                return uploadLocal(prefix, filename, bytes);
            }
        }
        return uploadLocal(prefix, filename, bytes);
    }

    public byte[] download(String key) {
        Path local = localRoot.resolve(key).normalize();
        if (local.startsWith(localRoot) && Files.exists(local)) {
            return downloadLocal(key);
        }
        if (useOss()) {
            try {
                return ossService.download(key);
            } catch (Exception e) {
                throw e instanceof BusinessException be ? be : new BusinessException("文件下载失败: " + e.getMessage());
            }
        }
        return downloadLocal(key);
    }

    public void delete(String key) {
        deleteLocal(key);
        if (useOss()) {
            try {
                ossService.delete(key);
            } catch (Exception ignored) {}
        }
    }

    public String publicUrl(String key) {
        if (key == null || key.isBlank()) return null;
        Path local = localRoot.resolve(key).normalize();
        if (local.startsWith(localRoot) && Files.exists(local)) {
            return "http://localhost:8080/uploads/" + key.replace("\\", "/");
        }
        if (useOss()) return ossService.publicUrl(key);
        return "http://localhost:8080/uploads/" + key.replace("\\", "/");
    }

    private String uploadLocal(String prefix, String originalFilename, byte[] bytes) {
        String ext = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            ext = originalFilename.substring(originalFilename.lastIndexOf('.'));
        }
        String key = prefix + UUID.randomUUID() + ext;
        Path target = localRoot.resolve(key).normalize();
        if (!target.startsWith(localRoot)) throw new BusinessException("非法路径");
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, bytes);
            return key.replace("\\", "/");
        } catch (IOException e) {
            throw new BusinessException("本地文件保存失败: " + e.getMessage());
        }
    }

    private byte[] downloadLocal(String key) {
        Path target = localRoot.resolve(key).normalize();
        if (!target.startsWith(localRoot) || !Files.exists(target)) {
            throw new BusinessException("文件不存在");
        }
        try {
            return Files.readAllBytes(target);
        } catch (IOException e) {
            throw new BusinessException("本地文件读取失败: " + e.getMessage());
        }
    }

    private void deleteLocal(String key) {
        Path target = localRoot.resolve(key).normalize();
        if (target.startsWith(localRoot)) {
            try {
                Files.deleteIfExists(target);
            } catch (IOException ignored) {}
        }
    }

    private byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("读取上传文件失败");
        }
    }
}
