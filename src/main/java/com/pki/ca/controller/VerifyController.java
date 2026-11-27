package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.CertificateService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/verify")
public class VerifyController {
    private final CertificateService certificateService;

    public VerifyController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> verify(@RequestParam String token,
                                                   @RequestParam(required = false) String sig) {
        return ApiResponse.ok(certificateService.verify(token, sig));
    }

    /** 短链解析：返回 token + sig，前端跳转完整验真页 */
    @GetMapping("/short/{code}")
    public ApiResponse<Map<String, Object>> resolveShort(@PathVariable String code) {
        return ApiResponse.ok(certificateService.resolveShortLink(code));
    }

    /**
     * 上传 PDF 验真（演示逻辑）：
     * 与系统已签发证照 PDF 内容一致（哈希相同）→ 真；否则 → 假。
     */
    @PostMapping(value = "/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> verifyPdf(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(certificateService.verifyPdfExistence(file));
    }
}
