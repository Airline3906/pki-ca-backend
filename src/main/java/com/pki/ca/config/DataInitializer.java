package com.pki.ca.config;

import com.pki.ca.common.CertTypes;
import com.pki.ca.entity.*;
import com.pki.ca.repository.*;
import com.pki.ca.service.StorageService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {
    private final AdminUserRepository adminUserRepository;
    private final CollegeRepository collegeRepository;
    private final StudentRepository studentRepository;
    private final SealRepository sealRepository;
    private final SealPositionRepository sealPositionRepository;
    private final SystemSettingsRepository systemSettingsRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final StorageService storageService;
    private final OssProperties ossProperties;

    public DataInitializer(AdminUserRepository adminUserRepository, CollegeRepository collegeRepository,
                           StudentRepository studentRepository, SealRepository sealRepository,
                           SealPositionRepository sealPositionRepository,
                           SystemSettingsRepository systemSettingsRepository,
                           AuditLogRepository auditLogRepository, PasswordEncoder passwordEncoder,
                           AppProperties appProperties, StorageService storageService, OssProperties ossProperties) {
        this.adminUserRepository = adminUserRepository;
        this.collegeRepository = collegeRepository;
        this.studentRepository = studentRepository;
        this.sealRepository = sealRepository;
        this.sealPositionRepository = sealPositionRepository;
        this.systemSettingsRepository = systemSettingsRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
        this.storageService = storageService;
        this.ossProperties = ossProperties;
    }

    @Override
    public void run(String... args) {
        ensureAdmin();
        ensureSettings();
        ensureSealPositions();

        College jxufe = ensureCollege("江西财经大学", "JXUFE",
                "江西省南昌市昌北经济技术开发区", "教务处", "0791-83816000");
        College pku = ensureCollege("北京大学", "PKU",
                "北京市海淀区颐和园路5号", "教务部", "010-62751201");
        College thu = ensureCollege("清华大学", "THU",
                "北京市海淀区清华园1号", "注册中心", "010-62782051");

        migrateLegacyStudents(jxufe);

        ensureDemoStudents(jxufe,
                new String[]{"20220001", "张三", "男", "计算机科学与技术", "2022", "2026"},
                new String[]{"20220002", "李四", "女", "软件工程", "2022", "2026"},
                new String[]{"20220101", "王芳", "女", "会计学", "2022", "2026"},
                new String[]{"20220102", "陈明", "男", "金融学", "2022", "2026"},
                new String[]{"20210101", "赵丽", "女", "国际经济与贸易", "2021", "2025"},
                new String[]{"20210102", "刘强", "男", "电子商务", "2021", "2025"}
        );
        ensureDemoStudents(pku,
                new String[]{"100001", "周杰", "男", "信息科学技术", "2021", "2025"},
                new String[]{"100002", "林雪", "女", "经济学", "2022", "2026"}
        );
        ensureDemoStudents(thu,
                new String[]{"200001", "韩梅", "女", "电子工程", "2021", "2025"},
                new String[]{"200002", "孙浩", "男", "计算机科学与技术", "2022", "2026"}
        );

        ensureSeal(jxufe, "school", "江西财经大学公章", "assets/seals/jxufe-school-seal.png");
        ensureSeal(jxufe, "principal", "校长签名", "assets/seals/principal-sign-1.png");
        ensureSeal(pku, "school", "北京大学公章", "assets/seals/pku-seal.png");
        ensureSeal(pku, "principal", "校长签名", "assets/seals/principal-sign-2.png");
        ensureSeal(thu, "school", "清华大学公章", "assets/seals/tsinghua-seal.png");
        ensureSeal(thu, "principal", "校长签名", "assets/seals/principal-sign-3.png");

        if (auditLogRepository.count() == 0) {
            AuditLog log = new AuditLog();
            log.setOperator("admin");
            log.setAction("系统初始化");
            log.setResult("成功");
            auditLogRepository.save(log);
        }
        resetBrokenPasswords();
    }

    private void ensureAdmin() {
        ensureAdminUser("admin", "admin123", "系统管理员", "SUPER_ADMIN");
        ensureAdminUser("staff", "123456", "业务管理员", "OPERATOR");

        // 兼容旧职务：合并为业务管理员，并清理多余演示账号
        adminUserRepository.findAll().forEach(admin -> {
            boolean changed = false;
            String role = admin.getRole();
            if (role == null || role.isBlank()
                    || Set.of("STUDENT_ADMIN", "SEAL_ADMIN", "ISSUER", "AUDITOR", "STAFF").contains(role)) {
                admin.setRole("admin".equals(admin.getUsername()) ? "SUPER_ADMIN" : "OPERATOR");
                changed = true;
            }
            if (admin.getEnabled() == null) {
                admin.setEnabled(true);
                changed = true;
            }
            if ("admin".equals(admin.getUsername())) {
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setDisplayName("系统管理员");
                admin.setRole("SUPER_ADMIN");
                admin.setEnabled(true);
                changed = true;
            }
            if ("staff".equals(admin.getUsername())) {
                admin.setPassword(passwordEncoder.encode("123456"));
                admin.setDisplayName("业务管理员");
                admin.setRole("OPERATOR");
                admin.setEnabled(true);
                changed = true;
            }
            if (changed) {
                adminUserRepository.save(admin);
            }
        });

        // 删除旧演示账号（职务已合并）
        for (String old : List.of("xueji", "yinzhang", "qianfa", "shenji")) {
            adminUserRepository.findByUsername(old).ifPresent(adminUserRepository::delete);
        }
    }

    private void ensureAdminUser(String username, String password, String displayName, String role) {
        adminUserRepository.findByUsername(username).ifPresentOrElse(admin -> {
            admin.setPassword(passwordEncoder.encode(password));
            admin.setDisplayName(displayName);
            admin.setRole(role);
            admin.setEnabled(true);
            adminUserRepository.save(admin);
        }, () -> {
            AdminUser admin = new AdminUser();
            admin.setUsername(username);
            admin.setPassword(passwordEncoder.encode(password));
            admin.setDisplayName(displayName);
            admin.setRole(role);
            admin.setEnabled(true);
            adminUserRepository.save(admin);
        });
    }

    private void ensureSettings() {
        if (systemSettingsRepository.count() == 0) {
            SystemSettings settings = new SystemSettings();
            settings.setVerifyBaseUrl(appProperties.getVerifyBaseUrl());
            settings.setStorageType("local");
            systemSettingsRepository.save(settings);
        } else {
            systemSettingsRepository.findAll().forEach(s -> {
                if (appProperties.getVerifyBaseUrl() != null) {
                    s.setVerifyBaseUrl(appProperties.getVerifyBaseUrl());
                    systemSettingsRepository.save(s);
                }
            });
        }
    }

    private void ensureSealPositions() {
        for (String type : CertTypes.ALL) {
            sealPositionRepository.findByCertType(type).orElseGet(() -> {
                SealPosition p = new SealPosition();
                p.setCertType(type);
                return sealPositionRepository.save(p);
            });
        }
    }

    private College ensureCollege(String name, String code, String address, String contact, String phone) {
        College college = collegeRepository.findByCode(code).orElseGet(College::new);
        college.setName(name);
        college.setCode(code);
        college.setAddress(address);
        college.setContact(contact);
        college.setPhone(phone);
        college.setHasSchoolSeal(true);
        college.setHasPrincipalSeal(true);
        return collegeRepository.save(college);
    }

    private void migrateLegacyStudents(College jxufe) {
        studentRepository.findAll().forEach(s -> {
            if (s.getCollegeName() == null || "示例大学".equals(s.getCollegeName()) || s.getCollegeId() == null) {
                s.setCollegeId(jxufe.getId());
                s.setCollegeName(jxufe.getName());
                studentRepository.save(s);
            }
        });
    }

    private void ensureDemoStudents(College college, String[]... rows) {
        for (String[] row : rows) {
            createStudentIfAbsent(college, row[0], row[1], row[2], row[3], row[4], row[5]);
        }
    }

    private void createStudentIfAbsent(College college, String studentNo, String name, String gender,
                                       String major, String enrollYear, String graduateYear) {
        Student s = studentRepository.findByStudentNo(studentNo).orElseGet(Student::new);
        boolean isNew = s.getId() == null;
        s.setCollegeId(college.getId());
        s.setCollegeName(college.getName());
        s.setStudentNo(studentNo);
        s.setName(name);
        s.setGender(gender);
        s.setMajor(major);
        s.setDuration("4年");
        s.setEnrollYear(enrollYear);
        s.setGraduateYear(graduateYear);
        if (isNew || s.getPassword() == null || s.getPassword().isBlank()) {
            s.setPassword(passwordEncoder.encode("123456"));
            s.setCertStatus("未生成");
        }
        studentRepository.save(s);
    }

    private void ensureSeal(College college, String type, String name, String relativePath) {
        if (sealRepository.findFirstByCollegeIdAndTypeAndStatus(college.getId(), type, "enabled").isPresent()) {
            return;
        }
        Path file = Path.of(relativePath).toAbsolutePath().normalize();
        if (!Files.exists(file)) {
            file = Path.of("ca-backend", relativePath).toAbsolutePath().normalize();
        }
        if (!Files.exists(file)) {
            return;
        }
        try {
            byte[] bytes = Files.readAllBytes(file);
            String filename = file.getFileName().toString();
            String contentType = filename.endsWith(".webp") ? "image/webp" : "image/png";
            String key = storageService.upload(
                    ossProperties.getSealPrefix() + college.getId() + "/",
                    filename,
                    bytes,
                    contentType);
            Seal seal = new Seal();
            seal.setCollegeId(college.getId());
            seal.setCollegeName(college.getName());
            seal.setType(type);
            seal.setTypeLabel("school".equals(type) ? "学校公章" : "校长签名");
            seal.setName(name);
            seal.setImageName(filename);
            seal.setOssKey(key);
            seal.setImageUrl(storageService.publicUrl(key));
            seal.setStatus("enabled");
            seal.setUploadTime(LocalDateTime.now());
            sealRepository.save(seal);
            if ("school".equals(type)) college.setHasSchoolSeal(true);
            if ("principal".equals(type)) college.setHasPrincipalSeal(true);
            collegeRepository.save(college);
        } catch (Exception ignored) {
            // 印章文件缺失时跳过，不影响启动
        }
    }

    private void resetBrokenPasswords() {
        studentRepository.findAll().forEach(s -> {
            if (s.getPassword() == null || s.getPassword().isBlank() || !s.getPassword().startsWith("$2a$")) {
                s.setPassword(passwordEncoder.encode("123456"));
                studentRepository.save(s);
            }
        });
    }
}
