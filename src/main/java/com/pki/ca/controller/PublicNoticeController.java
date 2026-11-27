package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.CertificateService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicNoticeController {
    private final CertificateService certificateService;

    public PublicNoticeController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping("/notices")
    public ApiResponse<Map<String, Object>> notices() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("revoked", certificateService.publicRevokedList());
        data.put("renewed", certificateService.publicRenewedList());
        return ApiResponse.ok(data);
    }

    @GetMapping("/notices/revoked")
    public ApiResponse<List<Map<String, Object>>> revoked() {
        return ApiResponse.ok(certificateService.publicRevokedList());
    }

    @GetMapping("/notices/renewed")
    public ApiResponse<List<Map<String, Object>>> renewed() {
        return ApiResponse.ok(certificateService.publicRenewedList());
    }
}
