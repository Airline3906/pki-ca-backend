package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.SealPositionService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/seal-positions")
public class SealPositionController {
    private final SealPositionService sealPositionService;

    public SealPositionController(SealPositionService sealPositionService) {
        this.sealPositionService = sealPositionService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> all() {
        return ApiResponse.ok(sealPositionService.all());
    }

    @GetMapping("/{certType}")
    public ApiResponse<Map<String, Object>> get(@PathVariable String certType) {
        return ApiResponse.ok(sealPositionService.get(certType));
    }

    @PutMapping("/{certType}")
    public ApiResponse<Map<String, Object>> save(@PathVariable String certType,
                                                 @RequestBody Map<String, Map<String, Integer>> body) {
        return ApiResponse.ok(sealPositionService.save(certType, body));
    }

    @PostMapping("/{certType}/reset")
    public ApiResponse<Map<String, Object>> reset(@PathVariable String certType) {
        return ApiResponse.ok(sealPositionService.reset(certType));
    }

    @PostMapping(value = "/{certType}/template", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Map<String, Object>> uploadTemplate(@PathVariable String certType,
                                                           @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(sealPositionService.uploadTemplate(certType, file));
    }

    @GetMapping("/{certType}/template")
    public ResponseEntity<byte[]> downloadTemplate(@PathVariable String certType) {
        byte[] pdf = sealPositionService.templateBytes(certType);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=template.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/{certType}/template/preview-image")
    public ResponseEntity<byte[]> templatePreview(@PathVariable String certType) {
        byte[] png = sealPositionService.templatePreviewImage(certType);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(png);
    }

    @DeleteMapping("/{certType}/template")
    public ApiResponse<Map<String, Object>> deleteTemplate(@PathVariable String certType) {
        return ApiResponse.ok(sealPositionService.deleteTemplate(certType));
    }
}
