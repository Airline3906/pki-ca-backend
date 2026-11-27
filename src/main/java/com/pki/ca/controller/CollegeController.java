package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.entity.College;
import com.pki.ca.service.CollegeService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/colleges")
public class CollegeController {
    private final CollegeService collegeService;

    public CollegeController(CollegeService collegeService) {
        this.collegeService = collegeService;
    }

    @GetMapping
    public ApiResponse<List<College>> list() {
        return ApiResponse.ok(collegeService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<College> get(@PathVariable Long id) {
        return ApiResponse.ok(collegeService.get(id));
    }

    @PostMapping
    public ApiResponse<College> create(@RequestBody College college) {
        college.setId(null);
        return ApiResponse.ok(collegeService.save(college));
    }

    @PutMapping("/{id}")
    public ApiResponse<College> update(@PathVariable Long id, @RequestBody College college) {
        college.setId(id);
        return ApiResponse.ok(collegeService.save(college));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        collegeService.delete(id);
        return ApiResponse.ok(null);
    }
}
