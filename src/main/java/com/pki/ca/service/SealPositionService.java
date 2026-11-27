package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.config.OssProperties;
import com.pki.ca.entity.SealPosition;
import com.pki.ca.repository.SealPositionRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class SealPositionService {
    private final SealPositionRepository sealPositionRepository;
    private final AuditLogService auditLogService;
    private final StorageService storageService;
    private final OssProperties ossProperties;

    public SealPositionService(SealPositionRepository sealPositionRepository, AuditLogService auditLogService,
                               StorageService storageService, OssProperties ossProperties) {
        this.sealPositionRepository = sealPositionRepository;
        this.auditLogService = auditLogService;
        this.storageService = storageService;
        this.ossProperties = ossProperties;
    }

    public Map<String, Object> all() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (SealPosition p : sealPositionRepository.findAll()) {
            result.put(p.getCertType(), toDto(p));
        }
        return result;
    }

    public Map<String, Object> get(String certType) {
        SealPosition p = sealPositionRepository.findByCertType(certType)
                .orElseGet(() -> createDefault(certType));
        return toDto(p);
    }

    public Map<String, Object> save(String certType, Map<String, Map<String, Integer>> body) {
        SealPosition p = sealPositionRepository.findByCertType(certType)
                .orElseGet(() -> createDefault(certType));
        apply(p, body);
        sealPositionRepository.save(p);
        auditLogService.log("保存签章位置: " + certType, "成功");
        return toDto(p);
    }

    public Map<String, Object> reset(String certType) {
        SealPosition p = sealPositionRepository.findByCertType(certType).orElseGet(() -> {
            SealPosition np = new SealPosition();
            np.setCertType(certType);
            return np;
        });
        resetDefaults(p);
        sealPositionRepository.save(p);
        return toDto(p);
    }

    public SealPosition entity(String certType) {
        return sealPositionRepository.findByCertType(certType)
                .orElseGet(() -> createDefault(certType));
    }

    public Map<String, Object> uploadTemplate(String certType, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择 PDF 模板文件");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String contentType = file.getContentType() == null ? "" : file.getContentType();
        if (!name.endsWith(".pdf") && !contentType.contains("pdf")) {
            throw new BusinessException("仅支持 PDF 格式模板");
        }
        SealPosition p = entity(certType);
        try {
            byte[] bytes = file.getBytes();
            // 校验可被 PDFBox 打开
            try (PDDocument ignored = Loader.loadPDF(bytes)) {
                // ok
            }
            if (p.getPdfTemplateKey() != null && !p.getPdfTemplateKey().isBlank()) {
                try {
                    storageService.delete(p.getPdfTemplateKey());
                } catch (Exception ignored) {
                }
            }
            String safeType = certType.replaceAll("[\\\\/:*?\"<>|]", "_");
            String key = storageService.upload(
                    ossProperties.getTemplatePrefix(),
                    safeType + ".pdf",
                    bytes,
                    "application/pdf");
            p.setPdfTemplateKey(key);
            sealPositionRepository.save(p);
            auditLogService.log("上传证照模板: " + certType, "成功");
            return toDto(p);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("模板上传失败: " + e.getMessage());
        }
    }

    public byte[] templateBytes(String certType) {
        SealPosition p = entity(certType);
        if (p.getPdfTemplateKey() == null || p.getPdfTemplateKey().isBlank()) {
            throw new BusinessException("该证照类型尚未上传 PDF 模板");
        }
        return storageService.download(p.getPdfTemplateKey());
    }

    public byte[] templatePreviewImage(String certType) {
        byte[] pdf = templateBytes(certType);
        try (PDDocument document = Loader.loadPDF(pdf)) {
            PDFRenderer renderer = new PDFRenderer(document);
            BufferedImage image = renderer.renderImageWithDPI(0, 72);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("模板预览失败: " + e.getMessage());
        }
    }

    public Map<String, Object> deleteTemplate(String certType) {
        SealPosition p = entity(certType);
        if (p.getPdfTemplateKey() != null && !p.getPdfTemplateKey().isBlank()) {
            try {
                storageService.delete(p.getPdfTemplateKey());
            } catch (Exception ignored) {
            }
            p.setPdfTemplateKey(null);
            sealPositionRepository.save(p);
            auditLogService.log("删除证照模板: " + certType, "成功");
        }
        return toDto(p);
    }

    public boolean hasTemplate(String certType) {
        return sealPositionRepository.findByCertType(certType)
                .map(p -> p.getPdfTemplateKey() != null && !p.getPdfTemplateKey().isBlank())
                .orElse(false);
    }

    private SealPosition createDefault(String certType) {
        SealPosition p = new SealPosition();
        p.setCertType(certType);
        return sealPositionRepository.save(p);
    }

    private void resetDefaults(SealPosition p) {
        p.setSchoolX(350); p.setSchoolY(480); p.setSchoolWidth(120); p.setSchoolHeight(120);
        p.setPrincipalX(420); p.setPrincipalY(500); p.setPrincipalWidth(120); p.setPrincipalHeight(60);
        p.setQrcodeX(450); p.setQrcodeY(720); p.setQrcodeWidth(90); p.setQrcodeHeight(90);
    }

    private void apply(SealPosition p, Map<String, Map<String, Integer>> body) {
        applyOne(body.get("school"), (x, y, w, h) -> {
            p.setSchoolX(x); p.setSchoolY(y); p.setSchoolWidth(w); p.setSchoolHeight(h);
        });
        applyOne(body.get("principal"), (x, y, w, h) -> {
            p.setPrincipalX(x); p.setPrincipalY(y); p.setPrincipalWidth(w); p.setPrincipalHeight(h);
        });
        applyOne(body.get("qrcode"), (x, y, w, h) -> {
            p.setQrcodeX(x); p.setQrcodeY(y); p.setQrcodeWidth(w); p.setQrcodeHeight(h);
        });
    }

    private void applyOne(Map<String, Integer> m, QuadConsumer c) {
        if (m == null) return;
        c.accept(m.getOrDefault("x", 0), m.getOrDefault("y", 0),
                m.getOrDefault("width", 100), m.getOrDefault("height", 100));
    }

    private Map<String, Object> toDto(SealPosition p) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("school", Map.of("x", p.getSchoolX(), "y", p.getSchoolY(),
                "width", p.getSchoolWidth(), "height", p.getSchoolHeight()));
        map.put("principal", Map.of("x", p.getPrincipalX(), "y", p.getPrincipalY(),
                "width", p.getPrincipalWidth(), "height", p.getPrincipalHeight()));
        map.put("qrcode", Map.of("x", p.getQrcodeX(), "y", p.getQrcodeY(),
                "width", p.getQrcodeWidth(), "height", p.getQrcodeHeight()));
        map.put("hasTemplate", p.getPdfTemplateKey() != null && !p.getPdfTemplateKey().isBlank());
        map.put("pdfTemplateKey", p.getPdfTemplateKey());
        return map;
    }

    @FunctionalInterface
    private interface QuadConsumer {
        void accept(int x, int y, int w, int h);
    }
}
