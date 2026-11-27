package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.ExcelExportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ExportController {
    private final ExcelExportService excelExportService;

    public ExportController(ExcelExportService excelExportService) {
        this.excelExportService = excelExportService;
    }

    @GetMapping("/students/export")
    public ResponseEntity<byte[]> exportStudents(@RequestParam(required = false) Long collegeId,
                                                 @RequestParam(required = false) String keyword) {
        return xlsx(excelExportService.exportStudents(collegeId, keyword), "学生名单.xlsx");
    }

    @GetMapping("/students/import-template")
    public ResponseEntity<byte[]> importTemplate() {
        return xlsx(excelExportService.studentImportTemplate(), "学生导入模板.xlsx");
    }

    @PostMapping("/students/import")
    public ApiResponse<Map<String, Object>> importStudents(@RequestParam("file") MultipartFile file,
                                                           @RequestParam(required = false) Long collegeId) {
        return ApiResponse.ok(excelExportService.importStudents(file, collegeId));
    }

    @GetMapping("/certificates/export")
    public ResponseEntity<byte[]> exportCertificates() {
        return xlsx(excelExportService.exportCertificates(), "证照清单.xlsx");
    }

    @GetMapping("/audit-logs/export")
    public ResponseEntity<byte[]> exportAuditLogs() {
        return xlsx(excelExportService.exportAuditLogs(), "审计报表.xlsx");
    }

    private ResponseEntity<byte[]> xlsx(byte[] bytes, String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }
}
