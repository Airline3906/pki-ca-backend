package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.config.OssProperties;
import com.pki.ca.entity.College;
import com.pki.ca.entity.Seal;
import com.pki.ca.repository.CollegeRepository;
import com.pki.ca.repository.SealRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class SealService {
    private final SealRepository sealRepository;
    private final CollegeRepository collegeRepository;
    private final StorageService storageService;
    private final OssProperties ossProperties;
    private final AuditLogService auditLogService;

    private static final Map<String, String> TYPE_LABEL = Map.of(
            "school", "学校公章",
            "principal", "校长签名");

    public SealService(SealRepository sealRepository, CollegeRepository collegeRepository,
                       StorageService storageService, OssProperties ossProperties, AuditLogService auditLogService) {
        this.sealRepository = sealRepository;
        this.collegeRepository = collegeRepository;
        this.storageService = storageService;
        this.ossProperties = ossProperties;
        this.auditLogService = auditLogService;
    }

    public List<Seal> list() {
        return sealRepository.findAll();
    }

    public Seal get(Long id) {
        return sealRepository.findById(id).orElseThrow(() -> new BusinessException("印章不存在"));
    }

    public Seal create(Long collegeId, String type, String name, MultipartFile file) {
        College college = collegeRepository.findById(collegeId)
                .orElseThrow(() -> new BusinessException("高校不存在"));
        String key = storageService.upload(ossProperties.getSealPrefix() + collegeId + "/", file);
        Seal seal = new Seal();
        seal.setCollegeId(collegeId);
        seal.setCollegeName(college.getName());
        seal.setType(type);
        seal.setTypeLabel(TYPE_LABEL.getOrDefault(type, type));
        seal.setName(name);
        seal.setImageName(file.getOriginalFilename());
        seal.setOssKey(key);
        seal.setImageUrl(storageService.publicUrl(key));
        seal.setStatus("enabled");
        seal.setUploadTime(LocalDateTime.now());
        Seal saved = sealRepository.save(seal);
        updateCollegeSealFlag(college, type, true);
        auditLogService.log("上传印章: " + name, "成功");
        return saved;
    }

    public Seal update(Long id, String name, String status) {
        Seal seal = get(id);
        if (name != null && !name.isBlank()) seal.setName(name);
        if (status != null) seal.setStatus(status);
        return sealRepository.save(seal);
    }

    public void delete(Long id) {
        Seal seal = get(id);
        storageService.delete(seal.getOssKey());
        sealRepository.delete(seal);
        College college = collegeRepository.findById(seal.getCollegeId()).orElse(null);
        if (college != null) {
            boolean stillHas = sealRepository.findFirstByCollegeIdAndTypeAndStatus(
                    seal.getCollegeId(), seal.getType(), "enabled").isPresent();
            if (!stillHas) updateCollegeSealFlag(college, seal.getType(), false);
        }
        auditLogService.log("删除印章: " + seal.getName(), "成功");
    }

    public byte[] imageBytes(Long id) {
        Seal seal = get(id);
        return storageService.download(seal.getOssKey());
    }

    private void updateCollegeSealFlag(College college, String type, boolean has) {
        if ("school".equals(type)) college.setHasSchoolSeal(has);
        if ("principal".equals(type)) college.setHasPrincipalSeal(has);
        collegeRepository.save(college);
    }
}
