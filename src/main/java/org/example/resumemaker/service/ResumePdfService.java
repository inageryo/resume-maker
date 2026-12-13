package org.example.resumemaker.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import org.example.resumemaker.model.ResumeData;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ResumePdfService {
    private final SpringTemplateEngine templateEngine;

    public void generate(Path inputPath, Path outputPath) throws IOException {
        // 1. YAML読み込み
        YAMLMapper yamlMapper = YAMLMapper.builder().build();
        ResumeData resume = yamlMapper.readValue(inputPath, ResumeData.class);

        // 2. 学歴・職歴の行整形（「学 歴」「職 歴」「以上」の自動挿入＆固定行数パディング）
        List<ResumePdfService.FormattedRow> leftHistoryRows = formatHistories(resume.histories(), 15);
        List<ResumePdfService.FormattedRow> rightHistoryRows = formatHistoriesOverflow(resume.histories(), 15, 6);
        List<ResumePdfService.FormattedRow> licenseRows = padRows(resume.licenses(), 6);

        // 3. Thymeleaf レンダリング
        Context context = new Context();
        context.setVariable("resume", resume);
        context.setVariable("age", resume.calculateAge());
        context.setVariable("photoDataUri", encodePhotoToBase64(resume.profile().photoPath()));
        context.setVariable("leftHistories", leftHistoryRows);
        context.setVariable("rightHistories", rightHistoryRows);
        context.setVariable("licenses", licenseRows);

        String renderedHtml = templateEngine.process("resume_a3", context);

        // 4. OpenHTMLToPDF で A3横 1枚PDF出力
        if (outputPath.getParent() != null) {
            Files.createDirectories(outputPath.getParent());
        }

        try (OutputStream os = new FileOutputStream(outputPath.toFile())) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();

            // クラスパス内の日本語TTFフォントを登録
            ClassPathResource fontResource = new ClassPathResource("fonts/NotoSerifJP-Regular.ttf");
            builder.useFont(() -> {
                try {
                    return fontResource.getInputStream();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }, "Noto Serif JP");

            builder.withHtmlContent(renderedHtml, new File(".").toURI().toString());
            builder.toStream(os);
            builder.run();
        }

        System.out.println("PDF generated: " + outputPath.toAbsolutePath());
    }


    public record FormattedRow(String year, String month, String content, boolean center) {
    }

    // 学歴・職歴を厚労省様式の慣例通りに整形して全行リスト化
    private List<FormattedRow> buildAllHistoryLines(List<ResumeData.HistoryItem> items) {
        List<FormattedRow> lines = new ArrayList<>();
        if (items == null || items.isEmpty()) return lines;

        List<ResumeData.HistoryItem> edus = items.stream().filter(i -> "education".equals(i.type())).toList();
        List<ResumeData.HistoryItem> works = items.stream().filter(i -> "work".equals(i.type())).toList();

        if (!edus.isEmpty()) {
            lines.add(new FormattedRow("", "", "学歴", true));
            for (var e : edus) {
                lines.add(new FormattedRow(String.valueOf(e.year()), String.valueOf(e.month()), e.content(), false));
            }
        }
        if (!works.isEmpty()) {
            if (!edus.isEmpty()) lines.add(new FormattedRow("", "", "", false)); // 1行空ける
            lines.add(new FormattedRow("", "", "職歴", true));
            for (var w : works) {
                lines.add(new FormattedRow(String.valueOf(w.year()), String.valueOf(w.month()), w.content(), false));
            }
        }
        lines.add(new FormattedRow("", "", "以上", false)); // 右寄せ判定用
        return lines;
    }

    private List<FormattedRow> formatHistories(List<ResumeData.HistoryItem> items, int leftMax) {
        List<FormattedRow> all = buildAllHistoryLines(items);
        List<FormattedRow> result = new ArrayList<>();
        for (int i = 0; i < leftMax; i++) {
            result.add(i < all.size() ? all.get(i) : new FormattedRow("", "", "", false));
        }
        return result;
    }

    private List<FormattedRow> formatHistoriesOverflow(List<ResumeData.HistoryItem> items, int leftMax, int rightMax) {
        List<FormattedRow> all = buildAllHistoryLines(items);
        List<FormattedRow> result = new ArrayList<>();
        for (int i = 0; i < rightMax; i++) {
            int idx = leftMax + i;
            result.add(idx < all.size() ? all.get(idx) : new FormattedRow("", "", "", false));
        }
        return result;
    }

    private List<FormattedRow> padRows(List<ResumeData.LicenseItem> items, int max) {
        List<FormattedRow> result = new ArrayList<>();
        for (int i = 0; i < max; i++) {
            if (items != null && i < items.size()) {
                var item = items.get(i);
                result.add(new FormattedRow(String.valueOf(item.year()), String.valueOf(item.month()), item.content(), false));
            } else {
                result.add(new FormattedRow("", "", "", false));
            }
        }
        return result;
    }

    private String encodePhotoToBase64(String photoPath) {
        if (photoPath == null || photoPath.isBlank()) return null;
        try {
            Path path = Path.of(photoPath);
            if (!Files.exists(path)) return null;
            byte[] bytes = Files.readAllBytes(path);
            String mimeType = Files.probeContentType(path);
            return "data:" + (mimeType != null ? mimeType : "image/jpeg") + ";base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load photo", e);
        }
    }
}
