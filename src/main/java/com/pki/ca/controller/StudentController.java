package com.pki.ca.controller;

import com.pki.ca.common.ApiResponse;
import com.pki.ca.entity.Student;
import com.pki.ca.service.StudentService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {
    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping
    public ApiResponse<List<Student>> list(@RequestParam(required = false) Long collegeId,
                                          @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(studentService.list(collegeId, keyword));
    }

    @GetMapping("/{id}")
    public ApiResponse<Student> get(@PathVariable Long id) {
        return ApiResponse.ok(studentService.get(id));
    }

    @PostMapping
    public ApiResponse<Student> create(@RequestBody Student student) {
        student.setId(null);
        return ApiResponse.ok(studentService.save(student));
    }

    @PutMapping("/{id}")
    public ApiResponse<Student> update(@PathVariable Long id, @RequestBody Student student) {
        student.setId(id);
        return ApiResponse.ok(studentService.save(student));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/photo")
    public ApiResponse<Map<String, String>> uploadPhoto(@PathVariable Long id,
                                                          @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(Map.of("photoUrl", studentService.uploadPhoto(id, file)));
    }
}
