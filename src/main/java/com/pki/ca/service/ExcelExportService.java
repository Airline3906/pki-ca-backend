package com.pki.ca.service;

import com.pki.ca.common.BusinessException;
import com.pki.ca.entity.AuditLog;
import com.pki.ca.entity.Certificate;
import com.pki.ca.entity.College;
import com.pki.ca.entity.Student;
import com.pki.ca.repository.AuditLogRepository;
import com.pki.ca.repository.CertificateRepository;
import com.pki.ca.repository.CollegeRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.*;

@Service
public class ExcelExportService {
    private final StudentService studentService;
    private final CollegeRepository collegeRepository;
    private final CertificateRepository certificateRepository;
    private final AuditLogRepository auditLogRepository;
    private final CertificateService certificateService;

    public ExcelExportService(StudentService studentService, CollegeRepository collegeRepository,
                              CertificateRepository certificateRepository, AuditLogRepository auditLogRepository,
                              CertificateService certificateService) {
        this.studentService = studentService;
        this.collegeRepository = collegeRepository;
        this.certificateRepository = certificateRepository;
        this.auditLogRepository = auditLogRepository;
        this.certificateService = certificateService;
    }

    public byte[] exportStudents(Long collegeId, String keyword) {
        List<Student> list = studentService.list(collegeId, keyword);
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("学生名单");
            String[] headers = {"学号", "姓名", "性别", "专业", "学制", "入学年份", "毕业年份", "所属高校", "高校代码", "证照状态"};
            writeHeader(sheet, headers);
            int r = 1;
            for (Student s : list) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(nz(s.getStudentNo()));
                row.createCell(1).setCellValue(nz(s.getName()));
                row.createCell(2).setCellValue(nz(s.getGender()));
                row.createCell(3).setCellValue(nz(s.getMajor()));
                row.createCell(4).setCellValue(nz(s.getDuration()));
                row.createCell(5).setCellValue(nz(s.getEnrollYear()));
                row.createCell(6).setCellValue(nz(s.getGraduateYear()));
                row.createCell(7).setCellValue(nz(s.getCollegeName()));
                College c = s.getCollegeId() == null ? null : collegeRepository.findById(s.getCollegeId()).orElse(null);
                row.createCell(8).setCellValue(c == null ? "" : nz(c.getCode()));
                row.createCell(9).setCellValue(nz(s.getCertStatus()));
            }
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("导出学生失败: " + e.getMessage());
        }
    }

    public byte[] studentImportTemplate() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("学生导入模板");
            String[] headers = {"学号", "姓名", "性别", "专业", "学制", "入学年份", "毕业年份", "所属高校", "高校代码"};
            writeHeader(sheet, headers);
            Row demo = sheet.createRow(1);
            demo.createCell(0).setCellValue("20229999");
            demo.createCell(1).setCellValue("示例学生");
            demo.createCell(2).setCellValue("男");
            demo.createCell(3).setCellValue("计算机科学与技术");
            demo.createCell(4).setCellValue("4年");
            demo.createCell(5).setCellValue("2022");
            demo.createCell(6).setCellValue("2026");
            demo.createCell(7).setCellValue("江西财经大学");
            demo.createCell(8).setCellValue("JXUFE");
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("生成模板失败: " + e.getMessage());
        }
    }

    public Map<String, Object> importStudents(MultipartFile file, Long defaultCollegeId) {
        if (file == null || file.isEmpty()) throw new BusinessException("请上传 Excel 文件");
        int success = 0;
        int fail = 0;
        List<String> errors = new ArrayList<>();
        try (InputStream in = file.getInputStream(); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isEmptyRow(row)) continue;
                try {
                    String studentNo = cell(row, 0);
                    String name = cell(row, 1);
                    if (studentNo.isBlank() || name.isBlank()) {
                        throw new BusinessException("学号/姓名不能为空");
                    }
                    Long collegeId = resolveCollegeId(cell(row, 7), cell(row, 8), defaultCollegeId);
                    Student student = studentService.list(null, studentNo).stream()
                            .filter(s -> studentNo.equals(s.getStudentNo()))
                            .findFirst()
                            .orElse(new Student());
                    student.setCollegeId(collegeId);
                    student.setStudentNo(studentNo.trim());
                    student.setName(name.trim());
                    student.setGender(defaultIfBlank(cell(row, 2), "男"));
                    student.setMajor(cell(row, 3));
                    student.setDuration(defaultIfBlank(cell(row, 4), "4年"));
                    student.setEnrollYear(cell(row, 5));
                    student.setGraduateYear(cell(row, 6));
                    if (student.getCertStatus() == null || student.getCertStatus().isBlank()) {
                        student.setCertStatus("未生成");
                    }
                    studentService.save(student);
                    success++;
                } catch (Exception e) {
                    fail++;
                    errors.add("第" + (i + 1) + "行: " + e.getMessage());
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("解析 Excel 失败: " + e.getMessage());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", success);
        result.put("failCount", fail);
        result.put("errors", errors.size() > 20 ? errors.subList(0, 20) : errors);
        return result;
    }

    public byte[] exportCertificates() {
        List<Certificate> list = certificateRepository.findAll();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("证照清单");
            String[] headers = {"学号", "姓名", "高校", "证照类型", "状态", "签发时间", "到期时间",
                    "吊销原因", "吊销人", "吊销时间", "验证令牌", "短链码", "签名算法"};
            writeHeader(sheet, headers);
            int r = 1;
            for (Certificate c : list) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(nz(c.getStudentNo()));
                row.createCell(1).setCellValue(nz(c.getName()));
                row.createCell(2).setCellValue(nz(c.getCollegeName()));
                row.createCell(3).setCellValue(nz(c.getType()));
                row.createCell(4).setCellValue(certificateService.effectiveStatus(c));
                row.createCell(5).setCellValue(c.getIssueTime() == null ? "" : c.getIssueTime().toString());
                row.createCell(6).setCellValue(c.getExpireTime() == null ? "" : c.getExpireTime().toString());
                row.createCell(7).setCellValue(nz(c.getRevokeReason()));
                row.createCell(8).setCellValue(nz(c.getRevokedBy()));
                row.createCell(9).setCellValue(c.getRevokedAt() == null ? "" : c.getRevokedAt().toString());
                row.createCell(10).setCellValue(nz(c.getVerifyToken()));
                row.createCell(11).setCellValue(nz(c.getShortCode()));
                row.createCell(12).setCellValue(nz(c.getSignAlgorithm()));
            }
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("导出证照清单失败: " + e.getMessage());
        }
    }

    public byte[] exportAuditLogs() {
        List<AuditLog> list = auditLogRepository.findTop500ByOrderByTimeDesc();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("审计报表");
            String[] headers = {"时间", "操作人", "操作内容", "结果"};
            writeHeader(sheet, headers);
            int r = 1;
            for (AuditLog log : list) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(log.getTime() == null ? "" : log.getTime().toString());
                row.createCell(1).setCellValue(nz(log.getOperator()));
                row.createCell(2).setCellValue(nz(log.getAction()));
                row.createCell(3).setCellValue(nz(log.getResult()));
            }
            autosize(sheet, headers.length);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("导出审计报表失败: " + e.getMessage());
        }
    }

    private Long resolveCollegeId(String collegeName, String collegeCode, Long defaultCollegeId) {
        if (collegeCode != null && !collegeCode.isBlank()) {
            return collegeRepository.findByCode(collegeCode.trim())
                    .map(College::getId)
                    .orElseThrow(() -> new BusinessException("高校代码不存在: " + collegeCode));
        }
        if (collegeName != null && !collegeName.isBlank()) {
            return collegeRepository.findByName(collegeName.trim())
                    .map(College::getId)
                    .orElseThrow(() -> new BusinessException("高校名称不存在: " + collegeName));
        }
        if (defaultCollegeId != null) return defaultCollegeId;
        throw new BusinessException("未指定所属高校");
    }

    private static void writeHeader(Sheet sheet, String[] headers) {
        Row header = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            header.createCell(i).setCellValue(headers[i]);
        }
    }

    private static void autosize(Sheet sheet, int cols) {
        for (int i = 0; i < cols; i++) sheet.autoSizeColumn(i);
    }

    private static boolean isEmptyRow(Row row) {
        for (int i = 0; i < 9; i++) {
            if (!cell(row, i).isBlank()) return false;
        }
        return true;
    }

    private static String cell(Row row, int idx) {
        Cell c = row.getCell(idx);
        if (c == null) return "";
        return switch (c.getCellType()) {
            case STRING -> c.getStringCellValue().trim();
            case NUMERIC -> {
                double n = c.getNumericCellValue();
                if (Math.floor(n) == n) yield String.valueOf((long) n);
                yield String.valueOf(n);
            }
            case BOOLEAN -> String.valueOf(c.getBooleanCellValue());
            case FORMULA -> c.getCellFormula();
            default -> "";
        };
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String defaultIfBlank(String s, String def) {
        return s == null || s.isBlank() ? def : s;
    }
}
