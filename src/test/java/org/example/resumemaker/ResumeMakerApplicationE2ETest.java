package org.example.resumemaker;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.ClassPathResource;

import java.nio.file.Path;
import java.text.Normalizer;

import static org.assertj.core.api.Assertions.assertThat;

public class ResumeMakerApplicationE2ETest {
    @Test
    void main_withValidCliArguments_generatesResumePdfEndToEnd(@TempDir Path tempDir) throws Exception {
        // Arrange: Prepare real YAML input and temporary output path
        Path inputYaml = new ClassPathResource("fixtures/ResumeMakerApplicationE2ETest/standard.yaml").getFile().toPath();
        Path outputPdf = tempDir.resolve("e2e-out/resume.pdf");

        String[] cliArgs = {
                "--input=" + inputYaml.toAbsolutePath(),
                "--output=" + outputPdf.toAbsolutePath()
        };

        // Act: Boot the actual Spring Boot application with CLI arguments (no mocks)
        try (ConfigurableApplicationContext context = SpringApplication.run(ResumeMakerApplication.class, cliArgs)) {
            assertThat(context.isActive()).isTrue();
        }

        // Assert: Verify the physical PDF file was generated and contains expected text
        assertThat(outputPdf).exists();
        try (PDDocument doc = Loader.loadPDF(outputPdf.toFile())) {
            assertThat(doc.getNumberOfPages()).isEqualTo(1);

            String normalizedText = Normalizer.normalize(
                    new PDFTextStripper().getText(doc),
                    Normalizer.Form.NFKC
            );
            assertThat(normalizedText).contains("履 歴 書", "テスト 太郎", "株式会社テスト 入社", "以上");
        }
    }
}
