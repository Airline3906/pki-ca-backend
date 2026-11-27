package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.config.AppProperties;
import com.pki.ca.config.OssProperties;
import com.pki.ca.entity.*;
import com.pki.ca.repository.CertificateRepository;
import com.pki.ca.repository.SealRepository;
import com.pki.ca.repository.StudentRepository;
import com.pki.ca.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class CertificateService {
    public static final int DEFAULT_VALIDITY_DAYS = 365;
    private static final DateTimeFormatter ISSUE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final CertificateRepository certificateRepository;
    private final StudentRepository studentRepository;
    private final SealRepository sealRepository;
    private final SealPositionService sealPositionService;
    private final PdfCertificateService pdfCertificateService;
    private final Sm2SignService sm2SignService;
    private final StorageService storageService;
    private final OssProperties ossProperties;
    private final AppProperties appProperties;
    private final AuditLogService auditLogService;

    public CertificateService(CertificateRepository certificateRepository, StudentRepository studentRepository,
                              SealRepository sealRepository, SealPositionService sealPositionService,
                              PdfCertificateService pdfCertificateService, Sm2SignService sm2SignService,
                              StorageService storageService, OssProperties ossProperties, AppProperties appProperties,
                              AuditLogService auditLogService) {
        this.certificateRepository = certificateRepository;
        this.studentRepository = studentRepository;
        this.sealRepository = sealRepository;
        this.sealPositionService = sealPositionService;
        this.pdfCertificateService = pdfCertificateService;
        this.sm2SignService = sm2SignService;
        this.storageService = storageService;
        this.ossProperties = ossProperties;
        this.appProperties = appProperties;
        this.auditLogService = auditLogService;
    }

    public List<Map<String, Object>> listDtos() {
        return certificateRepository.findAll().stream()
                .sorted(Comparator.comparing(Certificate::getIssueTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toDto)
                .toList();
    }

    public List<Certificate> list() {
        return certificateRepository.findAll();
    }

    public Certificate get(Long id) {
        return certificateRepository.findById(id).orElseThrow(() -> new BusinessException("证照不存在"));
    }

    public static int defaultValidityDays(String certType) {
        if (certType == null) return DEFAULT_VALIDITY_DAYS;
        return switch (certType) {
            case "在读证明" -> 180;
            case "电子成绩单" -> 90;
            default -> DEFAULT_VALIDITY_DAYS;
        };
    }

    public Map<String, Object> generate(GenerateRequest req) {
        Student student = studentRepository.findById(req.studentId())
                .orElseThrow(() -> new BusinessException("学生不存在"));
        SealPosition position = sealPositionService.entity(req.certType());

        byte[] schoolSeal = null;
        byte[] principalSeal = null;
        if (req.useSchoolSeal()) {
            schoolSeal = loadSealImage(student.getCollegeId(), "school");
        }
        if (req.usePrincipalSeal()) {
            principalSeal = loadSealImage(student.getCollegeId(), "principal");
        }

        String verifyToken = UUID.randomUUID().toString().replace("-", "");
        String shortCode = generateUniqueShortCode();
        LocalDateTime now = LocalDateTime.now().withNano(0);
        String issueTimeText = ISSUE_TIME_FMT.format(now);
        String qrContent = buildShortVerifyUrl(shortCode);

        byte[] templateBytes = null;
        if (position.getPdfTemplateKey() != null && !position.getPdfTemplateKey().isBlank()) {
            try {
                templateBytes = storageService.download(position.getPdfTemplateKey());
            } catch (Exception e) {
                throw new BusinessException("读取证照 PDF 模板失败，请重新上传模板: " + e.getMessage());
            }
        }

        byte[] pdfBytes = pdfCertificateService.generate(
                student, req.certType(), position,
                schoolSeal, principalSeal, qrContent,
                req.useSchoolSeal(), req.usePrincipalSeal(), req.useQrCode(),
                templateBytes, issueTimeText);

        String signature = sm2SignService.sign(pdfBytes);
        String timestampProof = sm2SignService.signText(timestampPayload(verifyToken, issueTimeText, signature));
        String ossKey = storageService.upload(
                ossProperties.getCertificatePrefix(),
                student.getStudentNo() + "_" + req.certType() + ".pdf",
                pdfBytes,
                "application/pdf");

        int days = req.validityDays() == null || req.validityDays() <= 0
                ? defaultValidityDays(req.certType())
                : req.validityDays();

        Certificate cert = new Certificate();
        cert.setStudentId(student.getId());
        cert.setCollegeId(student.getCollegeId());
        cert.setStudentNo(student.getStudentNo());
        cert.setName(student.getName());
        cert.setCollegeName(student.getCollegeName());
        cert.setType(req.certType());
        cert.setStatus("已签章");
        cert.setVerifyToken(verifyToken);
        cert.setShortCode(shortCode);
        cert.setTimestampProof(timestampProof);
        cert.setOssKey(ossKey);
        cert.setPdfUrl(storageService.publicUrl(ossKey));
        cert.setSm2Signature(signature);
        cert.setSignAlgorithm("SM3WITHSM2");
        cert.setIssueTime(now);
        cert.setExpireTime(now.plusDays(days));
        Certificate saved = certificateRepository.save(cert);

        student.setCertStatus("已签发");
        studentRepository.save(student);
        auditLogService.log("生成证照: " + student.getName() + " " + req.certType(), "成功");

        return toDto(saved);
    }

    @Transactional
    public Map<String, Object> batchGenerate(List<Long> studentIds, String certType, boolean useSchoolSeal,
                                             boolean usePrincipalSeal, boolean useQrCode, Integer validityDays) {
        if (studentIds == null || studentIds.isEmpty()) {
            throw new BusinessException("请选择至少一名学生");
        }
        if (certType == null || certType.isBlank()) {
            throw new BusinessException("请选择证照类型");
        }
        List<Map<String, Object>> success = new ArrayList<>();
        List<Map<String, Object>> failed = new ArrayList<>();
        for (Long studentId : studentIds) {
            try {
                Map<String, Object> dto = generate(new GenerateRequest(
                        studentId, certType, useSchoolSeal, usePrincipalSeal, useQrCode, validityDays));
                success.add(dto);
            } catch (Exception e) {
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("studentId", studentId);
                err.put("message", e.getMessage());
                failed.add(err);
            }
        }
        auditLogService.log("批量签发 " + certType + " 成功" + success.size() + "条/失败" + failed.size() + "条", "成功");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", success.size());
        result.put("failCount", failed.size());
        result.put("success", success);
        result.put("failed", failed);
        return result;
    }

    @Transactional
    public Map<String, Object> revoke(Long id, String reason) {
        Certificate cert = get(id);
        String effective = effectiveStatus(cert);
        if ("已吊销".equals(cert.getStatus())) {
            throw new BusinessException("该证照已吊销");
        }
        if ("已续签".equals(cert.getStatus())) {
            throw new BusinessException("已续签证照无需吊销");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("请填写吊销原因");
        }
        cert.setStatus("已吊销");
        cert.setRevokeReason(reason.trim());
        cert.setRevokedBy(SecurityUtils.currentUsername());
        cert.setRevokedAt(LocalDateTime.now());
        certificateRepository.save(cert);
        auditLogService.log("吊销证照: " + cert.getName() + " " + cert.getType() + "（原状态:" + effective + "）", "成功");
        return toDto(cert);
    }

    @Transactional
    public void markRenewed(Long oldCertId) {
        if (oldCertId == null) return;
        certificateRepository.findById(oldCertId).ifPresent(old -> {
            if (!"已吊销".equals(old.getStatus())) {
                old.setStatus("已续签");
                certificateRepository.save(old);
            }
        });
    }

    public byte[] downloadPdf(Long id) {
        Certificate cert = get(id);
        return storageService.download(cert.getOssKey());
    }

    public byte[] previewQr(Long id) throws Exception {
        Certificate cert = get(id);
        String content = cert.getShortCode() != null && !cert.getShortCode().isBlank()
                ? buildShortVerifyUrl(cert.getShortCode())
                : buildVerifyUrl(cert.getVerifyToken());
        return pdfCertificateService.generateQr(content, 200, 200);
    }

    public static String qrPayload(String token) {
        return "PKI-CA-QR|" + token;
    }

    public static String timestampPayload(String token, String issueTime, String pdfSignature) {
        return "TS|" + token + "|" + issueTime + "|" + pdfSignature;
    }

    public String signQrToken(String token) {
        return sm2SignService.signText(qrPayload(token));
    }

    public String buildVerifyUrl(String token) {
        String sig = signQrToken(token);
        return appProperties.getVerifyBaseUrl()
                + "?token=" + token
                + "&sig=" + sig;
    }

    /** 短链：{前端域名}/v/{shortCode} ，手机可扫公网域名访问 */
    public String buildShortVerifyUrl(String shortCode) {
        String base = appProperties.getVerifyBaseUrl();
        if (base == null || base.isBlank()) {
            base = "http://127.0.0.1:5174/verify";
        }
        String root = base.replaceAll("/verify/?$", "");
        return root + "/v/" + shortCode;
    }

    public String generateUniqueShortCode() {
        for (int i = 0; i < 8; i++) {
            String code = Long.toString(Math.abs(UUID.randomUUID().getMostSignificantBits()), 36)
                    .substring(0, 8);
            if (certificateRepository.findByShortCode(code).isEmpty()) {
                return code;
            }
        }
        return UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    public Certificate resolveByShortCode(String shortCode) {
        return certificateRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new BusinessException("短链无效或证照不存在"));
    }

    public boolean verifyQrSignature(String token, String sig) {
        if (token == null || token.isBlank() || sig == null || sig.isBlank()) {
            return false;
        }
        return sm2SignService.verifyText(qrPayload(token.trim()), sig.trim());
    }

    public byte[] renderPagePreview(Long id) {
        Certificate cert = get(id);
        byte[] pdf = storageService.download(cert.getOssKey());
        try (org.apache.pdfbox.pdmodel.PDDocument document = org.apache.pdfbox.Loader.loadPDF(pdf)) {
            org.apache.pdfbox.rendering.PDFRenderer renderer = new org.apache.pdfbox.rendering.PDFRenderer(document);
            java.awt.image.BufferedImage image = renderer.renderImageWithDPI(0, 72);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(image, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("PDF 预览图生成失败: " + e.getMessage());
        }
    }

    public List<Map<String, Object>> listByType(String type) {
        return certificateRepository.findByTypeOrderByIssueTimeDesc(type).stream().map(this::toDto).toList();
    }

    public String effectiveStatus(Certificate cert) {
        if (cert == null) return "未知";
        String status = cert.getStatus() == null ? "已签章" : cert.getStatus();
        if ("已吊销".equals(status) || "已续签".equals(status)) {
            return status;
        }
        if (cert.getExpireTime() != null && cert.getExpireTime().isBefore(LocalDateTime.now())) {
            return "已过期";
        }
        return status;
    }

    public boolean canRenew(Certificate cert) {
        if (cert == null) return false;
        String eff = effectiveStatus(cert);
        return "已签章".equals(eff) || "已过期".equals(eff);
    }

    public Map<String, Object> verify(String token, String sig) {
        Map<String, Object> data = new LinkedHashMap<>();
        if (token == null || token.isBlank()) {
            data.put("valid", false);
            data.put("token", "");
            data.put("message", "未提供验证令牌");
            data.put("qrSignatureValid", false);
            data.put("qrSignatureMessage", "未提供令牌");
            data.put("registryValid", false);
            data.put("documentSignatureValid", false);
            data.put("lifecycleValid", false);
            return data;
        }

        String trimmedToken = token.trim();
        boolean qrSignatureValid = verifyQrSignature(trimmedToken, sig);
        String qrSignatureMessage;
        if (sig == null || sig.isBlank()) {
            qrSignatureMessage = "二维码未携带系统签名（可能为旧版或伪造链接）";
        } else if (qrSignatureValid) {
            qrSignatureMessage = "二维码 SM2 签名通过，确认为本系统签发";
        } else {
            qrSignatureMessage = "二维码 SM2 签名校验失败，无法确认由本系统生成";
        }

        Optional<Certificate> opt = certificateRepository.findByVerifyToken(trimmedToken);
        boolean registryValid = opt.isPresent();
        if (!registryValid) {
            data.put("valid", false);
            data.put("token", trimmedToken);
            data.put("qrSignatureValid", qrSignatureValid);
            data.put("qrSignatureMessage", qrSignatureMessage);
            data.put("registryValid", false);
            data.put("documentSignatureValid", false);
            data.put("lifecycleValid", false);
            data.put("signAlgorithm", "SM3WITHSM2");
            data.put("message", qrSignatureValid
                    ? "二维码签名有效，但系统中未找到对应证照登记"
                    : "证照无效：令牌不存在，且二维码签名未通过");
            return data;
        }

        Certificate cert = opt.get();
        String effective = effectiveStatus(cert);
        boolean lifecycleValid = "已签章".equals(effective);
        String lifecycleMessage = switch (effective) {
            case "已吊销" -> "证照已吊销" + (cert.getRevokeReason() == null ? "" : "：" + cert.getRevokeReason());
            case "已过期" -> "证照已过期，请办理续签";
            case "已续签" -> "该证照已续签作废，请使用新证照验证";
            default -> "证照处于有效期内";
        };

        boolean documentSignatureValid = false;
        String documentSignatureMessage = "未校验 PDF 数字签名";
        try {
            if (cert.getOssKey() != null && !cert.getOssKey().isBlank()
                    && cert.getSm2Signature() != null && !cert.getSm2Signature().isBlank()) {
                byte[] pdf = storageService.download(cert.getOssKey());
                documentSignatureValid = sm2SignService.verify(pdf, cert.getSm2Signature());
                documentSignatureMessage = documentSignatureValid
                        ? "PDF 文档 SM2 签名通过，内容未被篡改"
                        : "PDF 文档 SM2 签名失败，文件可能已被篡改";
            }
        } catch (Exception e) {
            documentSignatureMessage = "PDF 签名文件暂不可用：" + e.getMessage();
        }

        boolean valid = registryValid && qrSignatureValid && lifecycleValid;
        String message;
        if (!qrSignatureValid) {
            message = "登记信息存在，但二维码签名未通过，无法确认二维码真实性";
        } else if (!lifecycleValid) {
            message = "验证未通过：" + lifecycleMessage;
        } else if (documentSignatureValid) {
            message = "验证通过：二维码为本系统签发，证照有效，PDF 签名完整";
        } else {
            message = "基本验证通过：二维码为本系统签发且证照有效（" + documentSignatureMessage + "）";
        }

        data.put("valid", valid);
        data.put("token", trimmedToken);
        data.put("studentName", cert.getName());
        data.put("studentNo", cert.getStudentNo());
        data.put("collegeName", cert.getCollegeName());
        data.put("certType", cert.getType());
        data.put("issueTime", cert.getIssueTime() == null ? null : cert.getIssueTime().toString());
        data.put("expireTime", cert.getExpireTime() == null ? null : cert.getExpireTime().toString());
        data.put("status", effective);
        data.put("revokeReason", cert.getRevokeReason());
        data.put("signAlgorithm", cert.getSignAlgorithm() == null ? "SM3WITHSM2" : cert.getSignAlgorithm());
        data.put("qrSignatureValid", qrSignatureValid);
        data.put("qrSignatureMessage", qrSignatureMessage);
        data.put("registryValid", true);
        data.put("lifecycleValid", lifecycleValid);
        data.put("lifecycleMessage", lifecycleMessage);
        boolean timestampValid = false;
        String timestampMessage = "无签发时间戳证明（可能为旧证照）";
        if (cert.getTimestampProof() != null && !cert.getTimestampProof().isBlank()
                && cert.getIssueTime() != null && cert.getSm2Signature() != null) {
            String pdfSig = cert.getSm2Signature();
            String proof = cert.getTimestampProof();
            LocalDateTime issueAt = cert.getIssueTime().withNano(0);
            // 固定秒级格式；兼容旧版 LocalDateTime.toString() 签名
            timestampValid = sm2SignService.verifyText(
                    timestampPayload(trimmedToken, ISSUE_TIME_FMT.format(issueAt), pdfSig), proof)
                    || sm2SignService.verifyText(
                    timestampPayload(trimmedToken, issueAt.toString(), pdfSig), proof)
                    || sm2SignService.verifyText(
                    timestampPayload(trimmedToken, cert.getIssueTime().toString(), pdfSig), proof);
            timestampMessage = timestampValid
                    ? "签发时间戳证明通过，签发时刻与文档签名绑定未被篡改"
                    : "签发时间戳证明校验失败（旧证可重新签发后恢复）";
        }

        data.put("documentSignatureValid", documentSignatureValid);
        data.put("documentSignatureMessage", documentSignatureMessage);
        data.put("timestampValid", timestampValid);
        data.put("timestampMessage", timestampMessage);
        data.put("timestampProof", cert.getTimestampProof());
        data.put("shortCode", cert.getShortCode());
        data.put("signatureValid", documentSignatureValid);
        data.put("message", message);
        data.put("pdfUrl", cert.getPdfUrl());
        return data;
    }

    /**
     * 演示用 PDF 验真：上传文件与系统中已存证照 PDF 哈希一致则视为“存在/为真”。
     * 不做复杂密码学验签，满足演示“存在即真、不存在即假”。
     */
    public Map<String, Object> verifyPdfExistence(MultipartFile file) {
        Map<String, Object> data = new LinkedHashMap<>();
        if (file == null || file.isEmpty()) {
            data.put("valid", false);
            data.put("exists", false);
            data.put("message", "未上传文件");
            return data;
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".pdf")
                && !"application/pdf".equalsIgnoreCase(file.getContentType())) {
            data.put("valid", false);
            data.put("exists", false);
            data.put("message", "请上传 PDF 文件");
            return data;
        }

        try {
            String uploadHash = sha256Hex(file.getBytes());
            data.put("fileName", filename);
            data.put("fileSize", file.getSize());
            data.put("fileHash", uploadHash);

            List<Certificate> all = certificateRepository.findAll();
            for (Certificate cert : all) {
                if (cert.getOssKey() == null || cert.getOssKey().isBlank()) continue;
                try {
                    byte[] stored = storageService.download(cert.getOssKey());
                    if (uploadHash.equals(sha256Hex(stored))) {
                        data.put("valid", true);
                        data.put("exists", true);
                        data.put("message", "验证成功：系统中存在该 PDF，判定为真");
                        data.put("studentName", cert.getName());
                        data.put("studentNo", cert.getStudentNo());
                        data.put("collegeName", cert.getCollegeName());
                        data.put("certType", cert.getType());
                        data.put("status", effectiveStatus(cert));
                        data.put("issueTime", cert.getIssueTime() == null ? null : cert.getIssueTime().toString());
                        return data;
                    }
                } catch (Exception ignored) {
                    // 单个文件读失败则跳过
                }
            }

            data.put("valid", false);
            data.put("exists", false);
            data.put("message", "验证失败：系统中不存在该 PDF，判定为假");
            return data;
        } catch (Exception e) {
            data.put("valid", false);
            data.put("exists", false);
            data.put("message", "验真失败：" + e.getMessage());
            return data;
        }
    }

    private static String sha256Hex(byte[] bytes) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(bytes);
        StringBuilder sb = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public Map<String, Object> resolveShortLink(String shortCode) {
        Certificate cert = resolveByShortCode(shortCode);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("token", cert.getVerifyToken());
        m.put("sig", signQrToken(cert.getVerifyToken()));
        m.put("verifyUrl", buildVerifyUrl(cert.getVerifyToken()));
        m.put("shortCode", cert.getShortCode());
        m.put("status", effectiveStatus(cert));
        return m;
    }

    public List<Map<String, Object>> publicRevokedList() {
        return certificateRepository.findByStatusOrderByRevokedAtDesc("已吊销").stream()
                .limit(200)
                .map(this::toPublicNotice)
                .toList();
    }

    public List<Map<String, Object>> publicRenewedList() {
        return certificateRepository.findByStatusOrderByIssueTimeDesc("已续签").stream()
                .limit(200)
                .map(this::toPublicNotice)
                .toList();
    }

    private Map<String, Object> toPublicNotice(Certificate cert) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("studentNoMask", maskStudentNo(cert.getStudentNo()));
        m.put("nameMask", maskName(cert.getName()));
        m.put("collegeName", cert.getCollegeName());
        m.put("certType", cert.getType());
        m.put("status", effectiveStatus(cert));
        m.put("issueTime", cert.getIssueTime() == null ? null : cert.getIssueTime().toString());
        m.put("expireTime", cert.getExpireTime() == null ? null : cert.getExpireTime().toString());
        m.put("revokeReason", cert.getRevokeReason());
        m.put("revokedAt", cert.getRevokedAt() == null ? null : cert.getRevokedAt().toString());
        m.put("shortCode", cert.getShortCode());
        return m;
    }

    private static String maskStudentNo(String no) {
        if (no == null || no.length() < 4) return "****";
        return no.substring(0, 2) + "****" + no.substring(no.length() - 2);
    }

    private static String maskName(String name) {
        if (name == null || name.isBlank()) return "*";
        if (name.length() == 1) return "*";
        return name.charAt(0) + "*".repeat(Math.max(1, name.length() - 1));
    }

    public Map<String, Object> verify(String token) {
        return verify(token, null);
    }

    private byte[] loadSealImage(Long collegeId, String type) {
        return sealRepository.findFirstByCollegeIdAndTypeAndStatus(collegeId, type, "enabled")
                .map(s -> storageService.download(s.getOssKey()))
                .orElse(null);
    }

    public Map<String, Object> toDto(Certificate cert) {
        String effective = effectiveStatus(cert);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", cert.getId());
        map.put("studentId", cert.getStudentId());
        map.put("studentNo", cert.getStudentNo());
        map.put("name", cert.getName());
        map.put("collegeName", cert.getCollegeName());
        map.put("type", cert.getType());
        map.put("issueTime", cert.getIssueTime() == null ? null : cert.getIssueTime().toString());
        map.put("expireTime", cert.getExpireTime() == null ? null : cert.getExpireTime().toString());
        map.put("status", effective);
        map.put("rawStatus", cert.getStatus());
        map.put("revokeReason", cert.getRevokeReason());
        map.put("canRenew", canRenew(cert));
        map.put("verifyToken", cert.getVerifyToken());
        map.put("shortCode", cert.getShortCode());
        map.put("shortVerifyUrl", cert.getShortCode() == null ? null : buildShortVerifyUrl(cert.getShortCode()));
        map.put("verifyUrl", buildVerifyUrl(cert.getVerifyToken()));
        map.put("timestampProof", cert.getTimestampProof());
        map.put("pdfUrl", cert.getPdfUrl());
        map.put("previewUrl", "/api/certificates/" + cert.getId() + "/download");
        map.put("qrCodeUrl", "/api/certificates/" + cert.getId() + "/qrcode");
        map.put("revokedAt", cert.getRevokedAt() == null ? null : cert.getRevokedAt().toString());
        map.put("revokedBy", cert.getRevokedBy());
        return map;
    }

    public record GenerateRequest(Long studentId, String certType,
                                  boolean useSchoolSeal, boolean usePrincipalSeal, boolean useQrCode,
                                  Integer validityDays) {
        public GenerateRequest(Long studentId, String certType,
                               boolean useSchoolSeal, boolean usePrincipalSeal, boolean useQrCode) {
            this(studentId, certType, useSchoolSeal, usePrincipalSeal, useQrCode, null);
        }
    }
}
