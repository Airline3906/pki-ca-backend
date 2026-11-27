package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.config.OssProperties;
import com.pki.ca.entity.College;
import com.pki.ca.entity.Student;
import com.pki.ca.repository.CollegeRepository;
import com.pki.ca.repository.StudentRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class StudentService {
    private final StudentRepository studentRepository;
    private final CollegeRepository collegeRepository;
    private final StorageService storageService;
    private final OssProperties ossProperties;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    public StudentService(StudentRepository studentRepository, CollegeRepository collegeRepository,
                          StorageService storageService, OssProperties ossProperties, AuditLogService auditLogService,
                          PasswordEncoder passwordEncoder) {
        this.studentRepository = studentRepository;
        this.collegeRepository = collegeRepository;
        this.storageService = storageService;
        this.ossProperties = ossProperties;
        this.auditLogService = auditLogService;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Student> list(Long collegeId, String keyword) {
        return studentRepository.search(collegeId, keyword == null ? "" : keyword.trim());
    }

    public Student get(Long id) {
        return studentRepository.findById(id).orElseThrow(() -> new BusinessException("学生不存在"));
    }

    public Student save(Student student) {
        College college = collegeRepository.findById(student.getCollegeId())
                .orElseThrow(() -> new BusinessException("高校不存在"));
        student.setCollegeName(college.getName());
        if (student.getId() == null) {
            if (student.getPassword() == null || student.getPassword().isBlank()) {
                student.setPassword(passwordEncoder.encode("123456"));
            } else if (!student.getPassword().startsWith("$2a$")) {
                student.setPassword(passwordEncoder.encode(student.getPassword()));
            }
        } else {
            Student existing = studentRepository.findById(student.getId())
                    .orElseThrow(() -> new BusinessException("学生不存在"));
            if (student.getPassword() == null || student.getPassword().isBlank()) {
                student.setPassword(existing.getPassword());
            } else if (!student.getPassword().startsWith("$2a$")) {
                student.setPassword(passwordEncoder.encode(student.getPassword()));
            }
        }
        Student saved = studentRepository.save(student);
        auditLogService.log("保存学生信息: " + saved.getName(), "成功");
        return saved;
    }

    public void delete(Long id) {
        studentRepository.deleteById(id);
        auditLogService.log("删除学生 ID=" + id, "成功");
    }

    public String uploadPhoto(Long id, MultipartFile file) {
        Student student = get(id);
        String key = storageService.upload(ossProperties.getStudentPhotoPrefix() + id + "/", file);
        student.setPhotoUrl(storageService.publicUrl(key));
        studentRepository.save(student);
        return student.getPhotoUrl();
    }
}
