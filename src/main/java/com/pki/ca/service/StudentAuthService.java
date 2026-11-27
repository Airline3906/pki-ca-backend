package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.entity.College;
import com.pki.ca.entity.Student;
import com.pki.ca.repository.CollegeRepository;
import com.pki.ca.repository.StudentRepository;
import com.pki.ca.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentAuthService {
    private final StudentRepository studentRepository;
    private final CollegeRepository collegeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public StudentAuthService(StudentRepository studentRepository, CollegeRepository collegeRepository,
                              PasswordEncoder passwordEncoder, JwtTokenProvider jwtTokenProvider) {
        this.studentRepository = studentRepository;
        this.collegeRepository = collegeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public Map<String, Object> login(String studentNo, String password) {
        if (studentNo == null || studentNo.isBlank() || password == null || password.isBlank()) {
            throw new BusinessException("请输入学号和密码");
        }
        Student student = studentRepository.findByStudentNo(studentNo.trim())
                .orElseThrow(() -> new BusinessException("学号或密码错误"));
        if (student.getPassword() == null || !passwordEncoder.matches(password, student.getPassword())) {
            throw new BusinessException("学号或密码错误");
        }
        return buildLoginResult(student);
    }

    public Map<String, Object> register(Map<String, String> body) {
        String studentNo = trim(body.get("studentNo"));
        String name = trim(body.get("name"));
        String password = body.get("password") == null ? "" : body.get("password");
        String gender = trim(body.get("gender"));
        String major = trim(body.get("major"));
        String enrollYear = trim(body.get("enrollYear"));
        String collegeIdStr = trim(body.get("collegeId"));

        if (studentNo.isEmpty() || name.isEmpty() || password.isEmpty()) {
            throw new BusinessException("学号、姓名、密码不能为空");
        }
        if (password.length() < 6) {
            throw new BusinessException("密码至少 6 位");
        }
        if (studentRepository.existsByStudentNo(studentNo)) {
            throw new BusinessException("该学号已注册");
        }

        College college;
        if (!collegeIdStr.isEmpty()) {
            college = collegeRepository.findById(Long.parseLong(collegeIdStr))
                    .orElseThrow(() -> new BusinessException("学校不存在"));
        } else {
            college = collegeRepository.findAll().stream().findFirst()
                    .orElseThrow(() -> new BusinessException("系统暂无学校，请联系管理员"));
        }

        Student student = new Student();
        student.setStudentNo(studentNo);
        student.setName(name);
        student.setPassword(passwordEncoder.encode(password));
        student.setGender(gender.isEmpty() ? "男" : gender);
        student.setMajor(major.isEmpty() ? "未填写" : major);
        student.setDuration("4年");
        student.setEnrollYear(enrollYear.isEmpty() ? "2022" : enrollYear);
        student.setGraduateYear(String.valueOf(Integer.parseInt(student.getEnrollYear()) + 4));
        student.setCollegeId(college.getId());
        student.setCollegeName(college.getName());
        student.setCertStatus("未生成");
        studentRepository.save(student);
        return buildLoginResult(student);
    }

    public List<Map<String, Object>> listCollegesForRegister() {
        return collegeRepository.findAll().stream().map(c -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getId());
            m.put("name", c.getName());
            m.put("code", c.getCode());
            return m;
        }).toList();
    }

    private Map<String, Object> buildLoginResult(Student student) {
        String token = jwtTokenProvider.createToken(student.getId(), student.getStudentNo(), "STUDENT");
        Map<String, Object> user = new HashMap<>();
        user.put("id", student.getId());
        user.put("studentNo", student.getStudentNo());
        user.put("name", student.getName());
        user.put("collegeName", student.getCollegeName());
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("expiresIn", 86400);
        result.put("user", user);
        return result;
    }

    private static String trim(String v) {
        return v == null ? "" : v.trim();
    }

    public Student requireStudent(String authHeader) {
        Long id = extractStudentId(authHeader);
        return studentRepository.findById(id)
                .orElseThrow(() -> new BusinessException("学生不存在"));
    }

    public Long extractStudentId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BusinessException("未登录");
        }
        String token = authHeader.substring(7);
        if (!jwtTokenProvider.validate(token)) {
            throw new BusinessException("登录已过期");
        }
        String role = jwtTokenProvider.getRole(token);
        if (!"STUDENT".equals(role)) {
            throw new BusinessException("无权限访问");
        }
        return jwtTokenProvider.getUserId(token);
    }
}
