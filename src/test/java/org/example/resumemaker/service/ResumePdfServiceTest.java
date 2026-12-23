package org.example.resumemaker.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ResumePdfServiceTest {

    private static final String FIXTURE_DIR = "fixtures/ResumePdfServiceTest/";

    @Autowired
    private ResumePdfService resumePdfService;

    @Test
    void generate_standardYaml_createsSinglePagePdfWithExpectedContent(@TempDir Path tempDir) throws Exception {
        // Arrange
        Path inputYaml = new ClassPathResource(FIXTURE_DIR + "standard.yaml").getFile().toPath();
        Path outputPdf = tempDir.resolve("out/resume.pdf");

        // Act
        resumePdfService.generate(inputYaml, outputPdf);

        // Assert
        assertThat(outputPdf).exists();
        try (PDDocument doc = Loader.loadPDF(outputPdf.toFile())) {
            // Verify the output fits on a single A3 landscape page
            assertThat(doc.getNumberOfPages()).isEqualTo(1);

            String text = extractNormalizedText(doc);
            assertThat(text).contains("テスト 太郎", "e-mail: taro@example.com");
            assertThat(region(doc, 327, 204, 21, 25)).isEqualTo("31");
            assertThat(region(doc, 68, 322, 386, 35)).isEqualTo("e-mail: taro@example.com");
            assertThat(region(doc, 456, 244, 99, 49)).isEqualTo("090-1234-5678");
            assertThat(region(doc, 650, 674, 486, 25)).isEqualTo("貴社規定に従います。");
            assertThat(text).contains("学歴", "職歴", "以上");
            assertThat(text).contains("株式会社テスト 入社");
            assertThat(text).contains("応用情報技術者試験 合格");
            assertThat(text).contains("バックエンド基盤の改善に携わりたく志望しました。");
            // Verify the default fallback text when the requests field is empty
            assertThat(text).contains("貴社規定に従います。");
        }
    }

    @Test
    void generate_manyHistories_overflowsToRightColumnWithoutAddingPages(@TempDir Path tempDir) throws Exception {
        // Arrange: Load fixture exceeding the 15-row capacity of the left history table
        Path inputYaml = new ClassPathResource(FIXTURE_DIR + "overflow-right.yaml").getFile().toPath();
        Path outputPdf = tempDir.resolve("out/long.pdf");

        // Act
        resumePdfService.generate(inputYaml, outputPdf);

        // Assert: Verify overflow rows render on the right column without spilling onto a second page
        try (PDDocument doc = Loader.loadPDF(outputPdf.toFile())) {
            assertThat(doc.getNumberOfPages()).isEqualTo(1);

            String text = extractNormalizedText(doc);
            assertThat(text).contains("第8社 入社");
            assertThat(text).contains("以上");
        }
    }

    @Test
    void generate_fullHistory_placesClosingTextInLastRow(@TempDir Path tempDir) throws Exception {
        // Arrange: 15 left rows and 7 right rows
        Path inputYaml = new ClassPathResource(FIXTURE_DIR + "exceed-max-rows.yaml").getFile().toPath();
        Path outputPdf = tempDir.resolve("out/exceed-max-rows.pdf");

        // Act
        resumePdfService.generate(inputYaml, outputPdf);

        // Assert: Verify both final rows render, and the page count stays 1
        try (PDDocument doc = Loader.loadPDF(outputPdf.toFile())) {
            assertThat(doc.getNumberOfPages()).isEqualTo(1);

            String text = extractNormalizedText(doc);
            assertThat(region(doc, 68, 276, 386, 17)).endsWith("号室");
            assertThat(region(doc, 68, 322, 386, 35))
                    .isEqualTo("e-mail: long.address.for.testing.the.contact.field@example.department.example.com");
            assertThat(region(doc, 650, 752, 486, 24)).isEqualTo("第四希望");
            assertThat(region(doc, 731, 230, 405, 25)).isEqualTo("第9社 退職");
            assertThat(region(doc, 731, 256, 405, 24)).isEqualTo("以上");
            assertThat(region(doc, 731, 432, 405, 24)).isEqualTo("資格6");
            assertThat(text).contains("以上");
        }
    }

    @Test
    void generate_whenInputFileDoesNotExist_throwsException(@TempDir Path tempDir) {
        Path nonExistent = tempDir.resolve("missing.yaml");
        Path outputPdf = tempDir.resolve("out.pdf");

        assertThatThrownBy(() -> resumePdfService.generate(nonExistent, outputPdf))
                .isInstanceOf(ResumeInputException.class)
                .hasMessageContaining("existing, readable file");
    }

    @Test
    void rejectsHardLinkToInputAndSymbolicLinkToPhoto(@TempDir Path temp) throws IOException {
        Path input = temp.resolve("input.yaml");
        Path photo = Files.writeString(temp.resolve("source.png"), "protected");
        String yaml = Files.readString(new ClassPathResource(FIXTURE_DIR + "standard.yaml").getFile().toPath())
                .replace("photoPath: \"\"", "photoPath: '" + photo + "'");
        Files.writeString(input, yaml);
        Path alias = Files.createLink(temp.resolve("alias.pdf"), input);
        Path photoLink = Files.createSymbolicLink(temp.resolve("photo.pdf"), photo);

        for (Path output : java.util.List.of(alias, photoLink)) {
            assertThatThrownBy(() -> resumePdfService.generate(input, output))
                    .isInstanceOf(ResumeInputException.class).hasMessageContaining("Output must differ");
        }
        assertThat(Files.readString(input)).isEqualTo(yaml);
        assertThat(Files.readString(photo)).isEqualTo("protected");
    }

    private String region(PDDocument doc, int x, int y, int width, int height) throws IOException {
        var stripper = new PDFTextStripperByArea();
        stripper.addRegion("cell", new Rectangle2D.Float(x, y, width, height));
        stripper.extractRegions(doc.getPage(0));
        return stripper.getTextForRegion("cell").strip();
    }

    // Extract and normalize text from the generated PDF for reliable assertions
    private String extractNormalizedText(PDDocument doc) throws IOException {
        String rawText = new PDFTextStripper().getText(doc);
        return Normalizer.normalize(rawText, Normalizer.Form.NFKC);
    }

}
