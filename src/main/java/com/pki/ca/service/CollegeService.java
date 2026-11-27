package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.entity.College;
import com.pki.ca.repository.CollegeRepository;
import com.pki.ca.repository.StudentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CollegeService {
    private final CollegeRepository collegeRepository;
    private final StudentRepository studentRepository;
    private final AuditLogService auditLogService;

    public CollegeService(CollegeRepository collegeRepository, StudentRepository studentRepository,
                          AuditLogService auditLogService) {
        this.collegeRepository = collegeRepository;
        this.studentRepository = studentRepository;
        this.auditLogService = auditLogService;
    }

    public List<College> list() {
        return collegeRepository.findAll();
    }

    public College get(Long id) {
        return collegeRepository.findById(id).orElseThrow(() -> new BusinessException("高校不存在"));
    }

    public College save(College college) {
        College saved = collegeRepository.save(college);
        auditLogService.log("保存高校信息: " + saved.getName(), "成功");
        return saved;
    }

    public void delete(Long id) {
        if (studentRepository.findByCollegeId(id).size() > 0) {
            throw new BusinessException("该高校下仍有学生，无法删除");
        }
        collegeRepository.deleteById(id);
        auditLogService.log("删除高校 ID=" + id, "成功");
    }
}
