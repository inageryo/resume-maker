package org.example.resumemaker.service;

import lombok.extern.slf4j.Slf4j;
import org.example.resumemaker.pdf.PdfTextRenderer;
import org.example.resumemaker.pdf.PdfTextRenderer.Alignment;
import static org.example.resumemaker.pdf.ResumeTemplateLayout.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.example.resumemaker.model.ResumeData;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class ResumePdfService {
    private static final String TEMPLATE_PDF_PATH = "templates/R3_pdf_rirekisyo.pdf";
    private static final String FONT_PATH = "fonts/NotoSerifJP-Regular.ttf";

    public void generate(Path inputPath, Path outputPath) throws IOException {
        if (!Files.isRegularFile(inputPath) || !Files.isReadable(inputPath)) {
            throw new ResumeInputException("Input YAML must be an existing, readable file.");
        }
        YAMLMapper yamlMapper = YAMLMapper.builder().build();
        ResumeData resume = yamlMapper.readValue(inputPath, ResumeData.class);

        if (resume == null || resume.date() == null || resume.profile() == null
                || resume.profile().birthDate() == null || resume.profile().address() == null
                || resume.profile().contact() == null) {
            throw new ResumeInputException("Required YAML fields: date, profile, profile.birthDate, "
                    + "profile.address, profile.contact.");
        }

        Path output = outputPath.toAbsolutePath();
        rejectCollision(inputPath, output);
        String photo = resume.profile().photoPath();
        if (photo != null && !photo.isBlank()) {
            rejectCollision(Path.of(photo), output);
        }

        byte[] templateBytes = new ClassPathResource(TEMPLATE_PDF_PATH).getInputStream().readAllBytes();

        try (PDDocument doc = Loader.loadPDF(templateBytes);
             InputStream fontStream = new ClassPathResource(FONT_PATH).getInputStream()) {

            // Keep attribution with the filled form without changing the printed layout.
            var info = doc.getDocumentInformation();
            info.setCreator("Resume Maker");
            info.setSubject("Resume Maker filled the MHLW sample résumé form with user-provided data. "
                    + "Source: Aomori Labour Bureau, "
                    + "https://jsite.mhlw.go.jp/aomori-roudoukyoku/news_topics/topics/_00051.html "
                    + "(PDL 1.0, https://www.digital.go.jp/resources/open_data/public_data_license_v1.0)");

            PDFont font = PDType0Font.load(doc, fontStream);
            PDPage page = doc.getPage(0);

            try (PDPageContentStream cs = new PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                float height = page.getCropBox().getHeight();
                var renderer = new PdfTextRenderer(cs, font, height, Boolean.getBoolean("resume.debug"));
                drawHeaderAndProfile(renderer, resume);
                drawPhoto(doc, cs, photo, height);
                drawTables(renderer, resume);
                renderer.paragraph("Motivation", MOTIVATION, resume.motivation(), 15, false);
                String requests = resume.requests();
                renderer.paragraph("Personal requests", REQUESTS, requests == null || requests.isBlank()
                        ? "貴社規定に従います。" : requests, REQUESTS.height() / 4, false);
            }
            savePdf(doc, output);
        }
    }

    private void rejectCollision(Path source, Path output) throws IOException {
        if (source.toAbsolutePath().normalize().equals(output.normalize())
                || (Files.exists(source) && Files.exists(output) && Files.isSameFile(source, output))) {
            throw new ResumeInputException("Output must differ from the input YAML and source photo.");
        }
    }

    private void savePdf(PDDocument doc, Path output) throws IOException {
        if (Files.isSymbolicLink(output) || (Files.exists(output) && !Files.isRegularFile(output))) {
            throw new ResumeInputException("Output must be a regular file, not a directory or symbolic link.");
        }
        Path directory = output.getParent();
        Files.createDirectories(directory);
        // Write beside the destination so a failed render cannot truncate an existing file.
        Path temp = Files.createTempFile(directory, ".resume-", ".tmp");
        try {
            try (var stream = Files.newOutputStream(temp)) {
                doc.save(stream);
            }
            Files.move(temp, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private void drawHeaderAndProfile(PdfTextRenderer r, ResumeData resume) throws IOException {
        var date = resume.date();
        r.number(YEAR, date.getYear());
        r.number(MONTH, date.getMonthValue());
        r.number(DAY, date.getDayOfMonth());

        var profile = resume.profile();
        r.cell(KANA, profile.kana(), 8, Alignment.LEFT);
        r.cell(NAME, profile.name(), 15, Alignment.LEFT);
        var birth = profile.birthDate();
        r.number(BIRTH_YEAR, birth.getYear());
        r.number(BIRTH_MONTH, birth.getMonthValue());
        r.number(BIRTH_DAY, birth.getDayOfMonth());
        r.number(AGE, resume.calculateAge());
        r.cell(GENDER, profile.gender(), 9.5f, Alignment.CENTER);

        var address = profile.address();
        r.cell(ADDRESS_KANA, address.kana(), 7.5f, Alignment.LEFT);
        r.draw(address.postalCode(), 9, 134, 256.13f);
        r.paragraph("Current address", ADDRESS, address.prefectureAndCity(), 15, true);
        var contact = profile.contact();
        r.cell(PHONE, contact.phone(), 9.5f, Alignment.LEFT);
        if (contact.email() != null && !contact.email().isBlank()) {
            r.cell(EMAIL, "e-mail: " + contact.email().strip(), 9.5f, Alignment.LEFT);
        }
    }

    private void drawPhoto(PDDocument doc, PDPageContentStream cs, String photoPath, float height) throws IOException {
        if (photoPath == null || photoPath.isBlank()) {
            return;
        }
        Path path = Path.of(photoPath);
        if (Files.notExists(path)) {
            log.warn("Photo file not found. Generating the PDF without a photo.");
            return;
        }
        PDImageXObject image = PDImageXObject.createFromFileByContent(path.toFile(), doc);
        // Fill the frame without distorting the portrait.
        float scale = Math.max(PHOTO.width() / image.getWidth(), PHOTO.height() / image.getHeight());
        float w = image.getWidth() * scale;
        float h = image.getHeight() * scale;
        cs.saveGraphicsState();
        cs.addRect(PHOTO.left(), height - PHOTO.bottom(), PHOTO.width(), PHOTO.height());
        cs.clip();
        cs.drawImage(image, PHOTO.centerX() - w / 2, height - PHOTO.centerY() - h / 2, w, h);
        cs.restoreGraphicsState();
    }

    private void drawTables(PdfTextRenderer r, ResumeData resume) throws IOException {
        List<HistoryRow> lines = buildHistoryLines(resume.histories());
        int historyLimit = LEFT.size() + RIGHT.size();
        warnIfTruncated("History", lines.size(), historyLimit);
        for (int i = 0; i < Math.min(lines.size(), historyLimit); i++) {
            Row row = i < LEFT.size() ? LEFT.get(i) : RIGHT.get(i - LEFT.size());
            HistoryRow line = lines.get(i);
            Alignment alignment = line.center() ? Alignment.CENTER
                    : "以上".equals(line.content()) ? Alignment.RIGHT : Alignment.LEFT;
            drawRow(r, row, line.year(), line.month(), line.content(), alignment);
        }
        if (resume.licenses() == null) return;
        warnIfTruncated("Licenses", resume.licenses().size(), LICENSES.size());
        for (int i = 0; i < Math.min(LICENSES.size(), resume.licenses().size()); i++) {
            var item = resume.licenses().get(i);
            drawRow(r, LICENSES.get(i), item.year(), item.month(),
                    item.content(), Alignment.LEFT);
        }
    }

    private void warnIfTruncated(String table, int count, int limit) {
        int omitted = count - limit;
        if (omitted > 0) {
            log.warn("{} exceeded the {}-row limit. {} {} omitted.", table, limit, omitted,
                    omitted == 1 ? "row was" : "rows were");
        }
    }

    private void drawRow(PdfTextRenderer r, Row row, Integer year, Integer month,
                         String content, Alignment alignment) throws IOException {
        r.cell(row.year(), Objects.toString(year, ""), 9.5f, Alignment.CENTER);
        r.cell(row.month(), Objects.toString(month, ""), 9.5f, Alignment.CENTER);
        r.cell(row.content(), content, 9.5f, alignment);
    }

    private record HistoryRow(Integer year, Integer month, String content, boolean center) {
    }

    private List<HistoryRow> buildHistoryLines(List<ResumeData.HistoryItem> items) {
        List<HistoryRow> lines = new ArrayList<>();
        if (items == null || items.isEmpty()) return lines;

        List<ResumeData.HistoryItem> edus = items.stream().filter(i -> "education".equals(i.type())).toList();
        List<ResumeData.HistoryItem> works = items.stream().filter(i -> "work".equals(i.type())).toList();

        if (!edus.isEmpty()) {
            lines.add(new HistoryRow(null, null, "学歴", true));
            for (var e : edus) {
                lines.add(new HistoryRow(e.year(), e.month(), e.content(), false));
            }
        }
        if (!works.isEmpty()) {
            lines.add(new HistoryRow(null, null, "職歴", true));
            for (var w : works) {
                lines.add(new HistoryRow(w.year(), w.month(), w.content(), false));
            }
        }
        lines.add(new HistoryRow(null, null, "以上", false));
        return lines;
    }
}
