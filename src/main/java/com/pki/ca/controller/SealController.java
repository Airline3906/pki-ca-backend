package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.entity.Seal;
import com.pki.ca.service.SealService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/seals")
public class SealController {
    private final SealService sealService;

    public SealController(SealService sealService) {
        this.sealService = sealService;
    }

    @GetMapping
    public ApiResponse<List<Seal>> list() {
        return ApiResponse.ok(sealService.list());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Seal> create(@RequestParam Long collegeId,
                                    @RequestParam String type,
                                    @RequestParam String name,
                                    @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(sealService.create(collegeId, type, name, file));
    }

    @PutMapping("/{id}")
    public ApiResponse<Seal> update(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(sealService.update(id, body.get("name"), body.get("status")));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<Seal> status(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(sealService.update(id, null, body.get("status")));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        sealService.delete(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable Long id) {
        byte[] bytes = sealService.imageBytes(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.IMAGE_PNG_VALUE)
                .body(bytes);
    }
}
