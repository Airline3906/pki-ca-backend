package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.CertificateApplicationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    private final CertificateApplicationService applicationService;

    public ApplicationController(CertificateApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(required = false) String status) {
        return ApiResponse.ok(applicationService.adminList(status));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        return ApiResponse.ok(applicationService.stats());
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<Map<String, Object>> approve(@PathVariable Long id,
                                                    @RequestBody(required = false) Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        Map<String, Object> options = body == null ? Map.of()
                : (Map<String, Object>) body.getOrDefault("options", body);
        return ApiResponse.ok(applicationService.approve(id, options));
    }

    @PostMapping("/{id}/reject")
    public ApiResponse<Map<String, Object>> reject(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(applicationService.reject(id, body == null ? null : body.get("reason")));
    }
}
