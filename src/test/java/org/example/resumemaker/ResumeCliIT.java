package org.example.resumemaker;

import org.apache.pdfbox.Loader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.jar.JarFile;

import static org.assertj.core.api.Assertions.assertThat;

class ResumeCliIT {
    private static final String YAML = """
            date: "2026-01-01"
            profile:
              name: "PrivateExample"
              birthDate: "1990-01-01"
              address: {}
              contact: {}
            """;

    @TempDir Path directory;

    private String run(int expectedExit, String... args) throws Exception {
        var command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-jar", System.getProperty("resume.jar")));
        command.addAll(List.of(args));
        Path log = directory.resolve("console.log");
        Process process = new ProcessBuilder(command).directory(directory.toFile())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertThat(process.waitFor(45, TimeUnit.SECONDS)).isTrue();
            String console = Files.readString(log);
            assertThat(console).doesNotContain("PrivateExample", "private-photo.png", "private-input.yaml");
            assertThat(process.exitValue()).as(console).isEqualTo(expectedExit);
            return console;
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }

    @Test
    void packagesProjectLicenseAndThirdPartyNotices() throws IOException {
        try (var jar = new JarFile(System.getProperty("resume.jar"))) {
            for (String file : List.of("LICENSE", "THIRD_PARTY_NOTICES.md", "licenses/NotoSerifJP-OFL.txt",
                    "licenses/Apache-2.0.txt", "licenses/Maven-Wrapper-NOTICE.txt", "licenses/EPL-2.0.txt")) {
                assertThat(jar.getJarEntry("META-INF/" + file)).as(file).isNotNull();
            }
        }
    }

    @Test
    void missingArgumentsFailWithUsage() throws Exception {
        assertThat(run(1)).contains("ERROR:", "Usage:");
    }

    @Test
    void missingInputFailsWithoutCreatingOutput() throws Exception {
        assertThat(run(1, "--input=private-input.yaml", "--output=out.pdf")).contains("ERROR:", "YAML");
        assertThat(directory.resolve("out.pdf")).doesNotExist();
    }

    @Test
    void invalidYamlPreservesExistingOutput() throws Exception {
        Files.writeString(directory.resolve("input.yaml"), "profile: [PrivateExample");
        Path output = Files.writeString(directory.resolve("out.pdf"), "original");
        assertThat(run(1, "--input=input.yaml", "--output=out.pdf")).contains("ERROR:", "YAML");
        assertThat(Files.readString(output)).isEqualTo("original");
    }

    @Test
    void missingRequiredFieldFailsWithoutCreatingOutput() throws Exception {
        Files.writeString(directory.resolve("input.yaml"), YAML.replace("  contact: {}", ""));
        assertThat(run(1, "--input=input.yaml", "--output=out.pdf")).contains("profile.contact");
        assertThat(directory.resolve("out.pdf")).doesNotExist();
    }

    @Test
    void outputCannotReplaceYaml() throws Exception {
        Path input = Files.writeString(directory.resolve("private-input.yaml"), YAML);
        assertThat(run(1, "--input=private-input.yaml", "--output=./private-input.yaml"))
                .contains("Output must differ");
        assertThat(Files.readString(input)).isEqualTo(YAML);
    }

    @Test
    void outputCannotReplaceSourcePhoto() throws Exception {
        Path photo = directory.resolve("private-photo.png");
        ImageIO.write(new BufferedImage(3, 4, BufferedImage.TYPE_INT_RGB), "png", photo.toFile());
        byte[] original = Files.readAllBytes(photo);
        Files.writeString(directory.resolve("input.yaml"), YAML + "  photoPath: private-photo.png\n");
        assertThat(run(1, "--input=input.yaml", "--output=private-photo.png")).contains("Output must differ");
        assertThat(Files.readAllBytes(photo)).isEqualTo(original);
    }

    @Test
    void missingPhotoWarnsAndReplacesExistingOutput() throws Exception {
        Files.writeString(directory.resolve("input.yaml"), YAML + "  photoPath: private-photo.png\n");
        Path output = Files.writeString(directory.resolve("out.pdf"), "original");
        assertThat(run(0, "--input=input.yaml", "--output=out.pdf")).contains("WARN", "Photo file not found");
        assertPdf(output);
    }

    @Test
    void omittedPhotoDoesNotWarn() throws Exception {
        Files.writeString(directory.resolve("input.yaml"), YAML);
        assertThat(run(0, "--input=input.yaml", "--output=nested/out.pdf")).doesNotContain("Photo file not found");
        assertPdf(directory.resolve("nested/out.pdf"));
    }

    @Test
    void tableOverflowWarnsAndStillProducesPdf() throws Exception {
        String yaml = YAML + "histories:\n" + "  - {type: work, content: PrivateExample}\n".repeat(21)
                + "licenses:\n" + "  - {content: PrivateExample}\n".repeat(8);
        Files.writeString(directory.resolve("input.yaml"), yaml);
        assertThat(run(0, "--input=input.yaml", "--output=out.pdf"))
                .contains("WARN", "History exceeded the 22-row limit. 1 row was omitted.",
                        "Licenses exceeded the 6-row limit. 2 rows were omitted.");
        assertPdf(directory.resolve("out.pdf"));
    }

    private void assertPdf(Path output) throws IOException {
        try (var document = Loader.loadPDF(output.toFile())) {
            assertThat(document.getNumberOfPages()).isOne();
            var info = document.getDocumentInformation();
            assertThat(info.getCreator()).isEqualTo("Resume Maker");
            assertThat(info.getSubject()).contains("Ministry of Health, Labour and Welfare",
                            "PDL 1.0", "https://www.mhlw.go.jp/content/11600000/06.pdf")
                    .doesNotContain("PrivateExample");
        }
    }
}
