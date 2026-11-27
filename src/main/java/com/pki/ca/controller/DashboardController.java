package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.CertTypeService;
import com.pki.ca.service.DashboardService;
import com.pki.ca.service.SettingsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DashboardController {
    private final DashboardService dashboardService;
    private final SettingsService settingsService;
    private final CertTypeService certTypeService;

    public DashboardController(DashboardService dashboardService, SettingsService settingsService,
                               CertTypeService certTypeService) {
        this.dashboardService = dashboardService;
        this.settingsService = settingsService;
        this.certTypeService = certTypeService;
    }

    @GetMapping("/dashboard/stats")
    public ApiResponse<Map<String, Object>> stats() {
        return ApiResponse.ok(dashboardService.stats());
    }

    @GetMapping("/audit-logs")
    public ApiResponse<List<?>> logs() {
        return ApiResponse.ok(dashboardService.logs());
    }

    @GetMapping("/settings")
    public ApiResponse<Map<String, Object>> settings() {
        return ApiResponse.ok(settingsService.get());
    }

    @PutMapping("/settings")
    public ApiResponse<Map<String, Object>> saveSettings(@RequestBody Map<String, Object> body) {
        return ApiResponse.ok(settingsService.save(body));
    }

    @GetMapping("/settings/cert-types")
    public ApiResponse<List<String>> certTypes() {
        return ApiResponse.ok(certTypeService.list());
    }

    @GetMapping("/settings/cert-types/detail")
    public ApiResponse<List<Map<String, Object>>> certTypesDetail() {
        return ApiResponse.ok(certTypeService.listWithStats());
    }

    @PostMapping("/settings/cert-types")
    public ApiResponse<List<String>> addCertType(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(certTypeService.add(body.get("name")));
    }

    @DeleteMapping("/settings/cert-types/{name}")
    public ApiResponse<List<String>> removeCertType(@PathVariable String name) {
        return ApiResponse.ok(certTypeService.remove(name));
    }
}
