package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.service.CertTypeService;
import com.pki.ca.service.CertificateApplicationService;
import com.pki.ca.service.StudentAuthService;
import com.pki.ca.service.StudentNotificationService;
import com.pki.ca.service.StudentPortalService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/student")
public class StudentPortalController {
    private final StudentAuthService studentAuthService;
    private final StudentPortalService studentPortalService;
    private final CertificateApplicationService applicationService;
    private final CertTypeService certTypeService;
    private final StudentNotificationService notificationService;

    public StudentPortalController(StudentAuthService studentAuthService,
                                   StudentPortalService studentPortalService,
                                   CertificateApplicationService applicationService,
                                   CertTypeService certTypeService,
                                   StudentNotificationService notificationService) {
        this.studentAuthService = studentAuthService;
        this.studentPortalService = studentPortalService;
        this.applicationService = applicationService;
        this.certTypeService = certTypeService;
        this.notificationService = notificationService;
    }

    @PostMapping("/auth/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(studentAuthService.login(body.get("studentNo"), body.get("password")));
    }

    @PostMapping("/auth/register")
    public ApiResponse<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(studentAuthService.register(body));
    }

    @GetMapping("/auth/colleges")
    public ApiResponse<List<Map<String, Object>>> colleges() {
        return ApiResponse.ok(studentAuthService.listCollegesForRegister());
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return ApiResponse.ok(studentPortalService.profile(auth));
    }

    @PutMapping("/me/password")
    public ApiResponse<Map<String, Object>> changePassword(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                                                           @RequestBody Map<String, String> body) {
        return ApiResponse.ok(studentPortalService.changePassword(
                auth, body.get("oldPassword"), body.get("newPassword")));
    }

    @GetMapping("/certificates")
    public ApiResponse<List<Map<String, Object>>> certificates(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return ApiResponse.ok(studentPortalService.myCertificates(auth));
    }

    @GetMapping("/certificates/{id}")
    public ApiResponse<Map<String, Object>> certificateDetail(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                                                              @PathVariable Long id) {
        return ApiResponse.ok(studentPortalService.certificateDetail(auth, id));
    }

    @GetMapping("/certificates/{id}/download")
    public ResponseEntity<byte[]> download(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                                           @PathVariable Long id) {
        byte[] pdf = studentPortalService.downloadMyCertificate(auth, id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=certificate.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/certificates/{id}/qrcode")
    public ResponseEntity<byte[]> qrcode(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                                         @PathVariable Long id) throws Exception {
        byte[] qr = studentPortalService.qrcodeMyCertificate(auth, id);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(qr);
    }

    @GetMapping("/cert-types")
    public ApiResponse<List<String>> certTypes() {
        return ApiResponse.ok(certTypeService.list());
    }

    @GetMapping("/applications")
    public ApiResponse<List<Map<String, Object>>> myApplications(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return ApiResponse.ok(applicationService.myApplications(auth));
    }

    @PostMapping("/applications")
    public ApiResponse<Map<String, Object>> submitApplication(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                                                              @RequestBody Map<String, String> body) {
        return ApiResponse.ok(applicationService.submit(auth,
                body.get("certType"), body.get("reason")));
    }

    @PostMapping("/applications/renew")
    public ApiResponse<Map<String, Object>> renewApplication(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                                                             @RequestBody Map<String, Object> body) {
        Long certId = Long.valueOf(String.valueOf(body.get("certificateId")));
        String reason = body.get("reason") == null ? null : String.valueOf(body.get("reason"));
        return ApiResponse.ok(applicationService.submitRenew(auth, certId, reason));
    }

    @GetMapping("/reminders")
    public ApiResponse<List<Map<String, Object>>> reminders(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        return ApiResponse.ok(studentPortalService.expiryReminders(auth));
    }

    @GetMapping("/certificates/{id}/share")
    public ApiResponse<Map<String, Object>> share(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                                                  @PathVariable Long id) {
        return ApiResponse.ok(studentPortalService.shareInfo(auth, id));
    }

    @GetMapping("/notifications")
    public ApiResponse<List<Map<String, Object>>> notifications(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        Long studentId = studentAuthService.requireStudent(auth).getId();
        return ApiResponse.ok(notificationService.list(studentId));
    }

    @GetMapping("/notifications/unread-count")
    public ApiResponse<Map<String, Object>> unreadCount(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        Long studentId = studentAuthService.requireStudent(auth).getId();
        return ApiResponse.ok(Map.of("count", notificationService.unreadCount(studentId)));
    }

    @PutMapping("/notifications/{id}/read")
    public ApiResponse<Void> markRead(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth,
                                      @PathVariable Long id) {
        Long studentId = studentAuthService.requireStudent(auth).getId();
        notificationService.markRead(studentId, id);
        return ApiResponse.ok(null);
    }

    @PutMapping("/notifications/read-all")
    public ApiResponse<Void> markAllRead(@RequestHeader(HttpHeaders.AUTHORIZATION) String auth) {
        Long studentId = studentAuthService.requireStudent(auth).getId();
        notificationService.markAllRead(studentId);
        return ApiResponse.ok(null);
    }
}
