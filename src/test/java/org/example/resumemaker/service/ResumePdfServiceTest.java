package org.example.resumemaker.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.core.exc.JacksonIOException;

import java.io.IOException;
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
            assertThat(text).contains("テスト 太郎");
            assertThat(text).contains("満 31 歳");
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
    void generate_exceedMaxRows_truncatesOverflowingRowsSilently(@TempDir Path tempDir) throws Exception {
        // Arrange: 22 lines total (exceeds the 21-row capacity by 1 line)
        Path inputYaml = new ClassPathResource(FIXTURE_DIR + "exceed-max-rows.yaml").getFile().toPath();
        Path outputPdf = tempDir.resolve("out/exceed-max-rows.pdf");

        // Act
        resumePdfService.generate(inputYaml, outputPdf);

        // Assert: Verify 21st line renders, the 22nd line ("以上") is truncated, and the page count stays 1
        try (PDDocument doc = Loader.loadPDF(outputPdf.toFile())) {
            assertThat(doc.getNumberOfPages()).isEqualTo(1);

            String text = extractNormalizedText(doc);
            assertThat(text).contains("第9社 入社");
            assertThat(text).doesNotContain("以上");
        }
    }

    @Test
    void generate_whenInputFileDoesNotExist_throwsException(@TempDir Path tempDir) {
        Path nonExistent = tempDir.resolve("missing.yaml");
        Path outputPdf = tempDir.resolve("out.pdf");

        // Jackson 3 wraps file I/O failures into unchecked JacksonIOException
        assertThatThrownBy(() -> resumePdfService.generate(nonExistent, outputPdf))
                .isInstanceOf(JacksonIOException.class);
    }

    // Extract and normalize text from the generated PDF for reliable assertions
    private String extractNormalizedText(PDDocument doc) throws IOException {
        String rawText = new PDFTextStripper().getText(doc);
        return Normalizer.normalize(rawText, Normalizer.Form.NFKC);
    }

}
