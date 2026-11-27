package com.pki.ca.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.pki.ca.entity.SealPosition;
import com.pki.ca.entity.Student;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class PdfCertificateService {

    /**
     * @param templatePdfBytes 证照类型 PDF 模板；为空则使用内置空白版式
     */
    public byte[] generate(Student student, String certType, SealPosition position,
                           byte[] schoolSealBytes, byte[] principalSealBytes,
                           String verifyUrl, boolean useSchoolSeal, boolean usePrincipalSeal, boolean useQrCode,
                           byte[] templatePdfBytes) {
        return generate(student, certType, position, schoolSealBytes, principalSealBytes,
                verifyUrl, useSchoolSeal, usePrincipalSeal, useQrCode, templatePdfBytes, null);
    }

    public byte[] generate(Student student, String certType, SealPosition position,
                           byte[] schoolSealBytes, byte[] principalSealBytes,
                           String verifyUrl, boolean useSchoolSeal, boolean usePrincipalSeal, boolean useQrCode,
                           byte[] templatePdfBytes, String issueTimeText) {
        try (PDDocument document = openOrCreate(templatePdfBytes)) {
            PDPage page = document.getNumberOfPages() > 0
                    ? document.getPage(0)
                    : createBlankPage(document);
            boolean usedTemplate = templatePdfBytes != null && templatePdfBytes.length > 0;

            if (!usedTemplate) {
                PDFont font = loadFont(document);
                try (PDPageContentStream cs = new PDPageContentStream(document, page)) {
                    drawText(cs, font, 24, certType, 200, 780);
                    drawText(cs, font, 12, "高校电子证照管理系统", 200, 750);
                    float y = 700;
                    for (String line : buildLines(student, certType, issueTimeText)) {
                        drawText(cs, font, 14, line, 100, y);
                        y -= 32;
                    }
                    drawText(cs, font, 12, "签发单位：" + safe(student.getCollegeName()), 100, 220);
                    drawText(cs, font, 12, "本证照经国密 SM2 数字签名，扫码可核验真伪", 100, 190);
                }
            }

            try (PDPageContentStream cs = new PDPageContentStream(document, page,
                    PDPageContentStream.AppendMode.APPEND, true, true)) {
                if (useSchoolSeal && schoolSealBytes != null) {
                    drawImage(document, cs, schoolSealBytes, page,
                            position.getSchoolX(), position.getSchoolY(),
                            position.getSchoolWidth(), position.getSchoolHeight());
                }
                if (usePrincipalSeal && principalSealBytes != null) {
                    drawImage(document, cs, principalSealBytes, page,
                            position.getPrincipalX(), position.getPrincipalY(),
                            position.getPrincipalWidth(), position.getPrincipalHeight());
                }
                if (useQrCode) {
                    byte[] qr = generateQr(verifyUrl, 200, 200);
                    drawImage(document, cs, qr, page,
                            position.getQrcodeX(), position.getQrcodeY(),
                            position.getQrcodeWidth(), position.getQrcodeHeight());
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("PDF 生成失败: " + e.getMessage(), e);
        }
    }

    private PDDocument openOrCreate(byte[] templatePdfBytes) throws Exception {
        if (templatePdfBytes != null && templatePdfBytes.length > 0) {
            return Loader.loadPDF(templatePdfBytes);
        }
        return new PDDocument();
    }

    private PDPage createBlankPage(PDDocument document) {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        return page;
    }

    private List<String> buildLines(Student student, String certType, String issueTimeText) {
        List<String> lines = new ArrayList<>();
        lines.add("学校：" + safe(student.getCollegeName()));
        lines.add("姓名：" + safe(student.getName()));
        lines.add("学号：" + safe(student.getStudentNo()));
        lines.add("专业：" + safe(student.getMajor()));
        lines.add("学制：" + safe(student.getDuration()));
        lines.add("入学年份：" + safe(student.getEnrollYear()));
        lines.add("毕业年份：" + safe(student.getGraduateYear()));
        if (issueTimeText != null && !issueTimeText.isBlank()) {
            lines.add("签发时间戳：" + issueTimeText);
        }
        switch (certType == null ? "" : certType) {
            case "学位证", "学士学位证明" -> lines.add("证明事项：准予授予相应学位");
            case "电子成绩单" -> lines.add("证明事项：成绩单信息真实有效");
            case "结业证" -> lines.add("证明事项：完成培养计划准予结业");
            case "在读证明" -> lines.add("证明事项：该生目前在本校就读");
            case "荣誉证书" -> lines.add("证明事项：表现优异，特发此证");
            default -> lines.add("证明事项：准予毕业");
        }
        return lines;
    }

    private PDFont loadFont(PDDocument document) {
        List<String> candidates = List.of(
                "C:/Windows/Fonts/simsun.ttc",
                "C:/Windows/Fonts/msyh.ttc",
                "C:/Windows/Fonts/simhei.ttf"
        );
        for (String path : candidates) {
            try {
                Path fontPath = Path.of(path);
                if (Files.exists(fontPath)) {
                    return PDType0Font.load(document, Files.newInputStream(fontPath));
                }
            } catch (Exception ignored) {}
        }
        return new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    private void drawText(PDPageContentStream cs, PDFont font, float size, String text, float x, float y) throws Exception {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
    }

    private void drawImage(PDDocument doc, PDPageContentStream cs, byte[] imageBytes, PDPage page,
                           int x, int y, int width, int height) throws Exception {
        try {
            PDImageXObject image = PDImageXObject.createFromByteArray(doc, imageBytes, "img");
            float pageHeight = page.getMediaBox().getHeight();
            cs.drawImage(image, x, pageHeight - y - height, width, height);
        } catch (Exception e) {
            // 跳过不支持的图片格式
        }
    }

    public byte[] generateQr(String content, int width, int height) throws Exception {
        BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, width, height);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matrix, "PNG", out);
        return out.toByteArray();
    }
}
