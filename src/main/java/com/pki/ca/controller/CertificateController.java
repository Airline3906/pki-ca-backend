package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.CertificateService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/certificates")
public class CertificateController {
    private final CertificateService certificateService;

    public CertificateController(CertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(certificateService.listDtos());
    }

    @PostMapping("/generate")
    public ApiResponse<Map<String, Object>> generate(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(certificateService.generate(parseGenerate(body)));
    }

    @PostMapping("/batch-generate")
    public ApiResponse<Map<String, Object>> batchGenerate(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        Map<String, Object> options = (Map<String, Object>) body.getOrDefault("options", Map.of());
        Object typeVal = body.get("certType");
        if (typeVal == null) typeVal = body.get("type");
        List<Long> studentIds = new ArrayList<>();
        Object rawIds = body.get("studentIds");
        if (rawIds instanceof List<?> list) {
            for (Object o : list) {
                studentIds.add(Long.valueOf(String.valueOf(o)));
            }
        }
        Integer validityDays = null;
        Object vd = body.get("validityDays");
        if (vd == null) vd = options.get("validityDays");
        if (vd != null && !String.valueOf(vd).isBlank()) {
            validityDays = Integer.parseInt(String.valueOf(vd));
        }
        return ApiResponse.ok(certificateService.batchGenerate(
                studentIds,
                String.valueOf(typeVal),
                Boolean.parseBoolean(String.valueOf(options.getOrDefault("useSchoolSeal", true))),
                Boolean.parseBoolean(String.valueOf(options.getOrDefault("usePrincipalSeal", true))),
                Boolean.parseBoolean(String.valueOf(options.getOrDefault("useQrCode", true))),
                validityDays
        ));
    }

    @PostMapping("/{id}/revoke")
    public ApiResponse<Map<String, Object>> revoke(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(certificateService.revoke(id, body == null ? null : body.get("reason")));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        byte[] pdf = certificateService.downloadPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=certificate.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/{id}/preview-image")
    public ResponseEntity<byte[]> previewImage(@PathVariable Long id) {
        byte[] png = certificateService.renderPagePreview(id);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    @GetMapping("/by-type/{type}")
    public ApiResponse<List<Map<String, Object>>> byType(@PathVariable String type) {
        return ApiResponse.ok(certificateService.listByType(type));
    }

    @GetMapping("/{id}/qrcode")
    public ResponseEntity<byte[]> qrcode(@PathVariable Long id) throws Exception {
        byte[] qr = certificateService.previewQr(id);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(qr);
    }

    private CertificateService.GenerateRequest parseGenerate(Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        Map<String, Object> options = (Map<String, Object>) body.getOrDefault("options", Map.of());
        Object typeVal = body.get("certType");
        if (typeVal == null) typeVal = body.get("type");
        Integer validityDays = null;
        Object vd = body.get("validityDays");
        if (vd == null) vd = options.get("validityDays");
        if (vd != null && !String.valueOf(vd).isBlank() && !"null".equals(String.valueOf(vd))) {
            validityDays = Integer.parseInt(String.valueOf(vd));
        }
        return new CertificateService.GenerateRequest(
                Long.valueOf(String.valueOf(body.get("studentId"))),
                String.valueOf(typeVal),
                Boolean.parseBoolean(String.valueOf(options.getOrDefault("useSchoolSeal", true))),
                Boolean.parseBoolean(String.valueOf(options.getOrDefault("usePrincipalSeal", true))),
                Boolean.parseBoolean(String.valueOf(options.getOrDefault("useQrCode", true))),
                validityDays
        );
    }
}
