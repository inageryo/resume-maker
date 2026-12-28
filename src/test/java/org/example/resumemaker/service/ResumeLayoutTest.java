package org.example.resumemaker.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.PDFTextStripperByArea;
import org.apache.pdfbox.text.TextPosition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ResumeLayoutTest {
    @TempDir Path temp;

    private static final String PROFILE = """
            date: "2026-12-13"
            profile:
              name: 山田太郎
              kana: やまだたろう
              birthDate: "1995-05-15"
              gender: 男
              photoPath: null
              address:
                postalCode: "113-0033"
                prefectureAndCity: 東京都
                kana: とうきょうと
              contact:
                phone: "090-1234-5678"
                email: test@example.com
            """;

    private PDDocument generate(String yaml) throws IOException {
        Path input = Files.writeString(temp.resolve("input.yaml"), yaml);
        Path output = temp.resolve("output.pdf");
        new ResumePdfService().generate(input, output);
        return Loader.loadPDF(output.toFile());
    }

    private String text(String yaml) throws IOException {
        try (var doc = generate(yaml)) {
            assertThat(doc.getNumberOfPages()).isOne();
            return new PDFTextStripper().getText(doc);
        }
    }

    private String tables(int works, int licenses) {
        var yaml = new StringBuilder("""
                histories:
                  - {type: education, year: 2000, month: 3, content: 卒業}
                """);
        for (int i = 1; i <= works; i++) {
            yaml.append("  - {type: work, year: 2020, month: 10, content: 職場%d社}\n".formatted(i));
        }
        yaml.append("licenses:\n");
        for (int i = 1; i <= licenses; i++) {
            yaml.append("  - {year: 2021, month: 12, content: 資格%d号}\n".formatted(i));
        }
        return yaml.toString();
    }

    @Test
    void omittedDatesLeaveCellsBlankAndPreserveFollowingRows() throws IOException {
        String yaml = PROFILE + """
                histories:
                  - {type: education, content: 研究内容}
                  - {type: work, year: 2020, month: 4, content: 入社}
                  - {type: work, content: 開発担当}
                licenses:
                  - {year: null, month: null, content: 合格見込み}
                  - {year: 2025, month: 3, content: 資格取得}
                """;
        try (var doc = generate(yaml)) {
            assertRow(doc, 68, 417, "研究内容");
            assertRow(doc, 68, 468, "2020 4 入社");
            assertRow(doc, 68, 494, "開発担当");
            assertRow(doc, 650, 303, "合格見込み");
            assertRow(doc, 650, 329, "2025 3 資格取得");
        }
    }

    @Test
    void rendersOnlyTheSuppliedDateComponent() throws IOException {
        String yaml = PROFILE + """
                histories:
                  - {type: work, year: 2024, content: 入社}
                licenses:
                  - {month: 5, content: 受験予定}
                """;
        try (var doc = generate(yaml)) {
            assertRow(doc, 68, 417, "2024 入社");
            assertRow(doc, 650, 303, "5 受験予定");
        }
    }

    private void assertRow(PDDocument doc, int x, int y, String expected) throws IOException {
        var stripper = new PDFTextStripperByArea();
        stripper.addRegion("row", new Rectangle(x, y, 486, 24));
        stripper.extractRegions(doc.getPage(0));
        assertThat(stripper.getTextForRegion("row")).isEqualToNormalizingWhitespace(expected);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void fullTablesDoNotWarn(CapturedOutput output) throws IOException {
        assertThat(text(PROFILE + tables(18, 6))).contains("職場18社", "以上", "資格6号");
        assertThat(output.getAll()).doesNotContain("History exceeded", "Licenses exceeded");
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void warnsWhenOnlyTheClosingMarkerIsOmitted(CapturedOutput output) throws IOException {
        assertThat(text(PROFILE + tables(19, 6))).contains("職場19社", "資格6号").doesNotContain("以上");
        assertThat(output.getAll()).containsOnlyOnce("History exceeded the 22-row limit. 1 row was omitted.")
                .doesNotContain("Licenses exceeded", "職場");
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void warnsOnlyForOverflowingLicenses(CapturedOutput output) throws IOException {
        assertThat(text(PROFILE + tables(18, 7))).contains("以上", "資格6号").doesNotContain("資格7号");
        assertThat(output.getAll()).containsOnlyOnce("Licenses exceeded the 6-row limit. 1 row was omitted.")
                .doesNotContain("History exceeded", "資格7号");
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void countsOmittedRowsIndependentlyWithoutLoggingContents(CapturedOutput output) throws IOException {
        assertThat(text(PROFILE + tables(20, 9)))
                .contains("職場19社", "資格6号")
                .doesNotContain("職場20社", "以上", "資格7号", "資格8号", "資格9号");
        assertThat(output.getAll()).containsOnlyOnce("History exceeded the 22-row limit. 2 rows were omitted.")
                .containsOnlyOnce("Licenses exceeded the 6-row limit. 3 rows were omitted.")
                .doesNotContain("職場", "資格", "山田太郎", "test@example.com");
    }

    @Test
    void movesEnglishWordsToTheNextLineInAllParagraphFields() throws IOException {
        String prefix = "あ".repeat(47);
        String address = "都".repeat(37);
        String yaml = PROFILE.replace("東京都", address + "Ochanomizu")
                + "motivation: " + prefix + "Kubernetesを利用\n"
                + "requests: " + prefix + "Remote勤務\n";
        try (var doc = generate(yaml)) {
            var positions = new Positions();
            positions.getText(doc);
            assertThat(positions.lineAt(271.83)).isEqualTo(address);
            assertThat(positions.lineAt(286.83)).isEqualTo("Ochanomizu");
            assertThat(positions.lineAt(505.92)).isEqualTo(prefix);
            assertThat(positions.lineAt(520.92)).isEqualTo("Kubernetesを利用");
            assertThat(positions.lineAt(689.98)).isEqualTo(prefix);
            assertThat(positions.lineAt(715.78)).isEqualTo("Remote勤務");
        }
    }

    @Test
    void respectsExplicitLinesAndKeepsPunctuationOffTheNextLine() throws IOException {
        String prefix = "あ".repeat(48);
        String yaml = PROFILE + "motivation: |-\n  Spring Boot\n\n  " + prefix + "す。次\n";
        try (var doc = generate(yaml)) {
            var positions = new Positions();
            positions.getText(doc);
            assertThat(positions.lineAt(505.92)).isEqualTo("Spring Boot");
            assertThat(positions.lineAt(520.92)).isEmpty();
            assertThat(positions.lineAt(535.92)).isEqualTo(prefix);
            assertThat(positions.lineAt(550.92)).isEqualTo("す。次");
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void splitsOversizedWordsWithoutDroppingCharactersOrWarningAtExactCapacity(CapturedOutput output)
            throws IOException {
        String word = "W".repeat(65);
        try (var doc = generate(PROFILE + "requests: |-\n  " + word + "\n  A\n  B\n")) {
            var positions = new Positions();
            positions.getText(doc);
            assertThat(positions.lineAt(689.98)).isNotEmpty();
            assertThat(positions.lineAt(715.78)).isNotEmpty();
            assertThat(positions.lineAt(689.98) + positions.lineAt(715.78)).isEqualTo(word);
            assertThat(positions.lineAt(767.38)).isEqualTo("B");
            assertThat(output.getAll()).doesNotContain("Remaining text was omitted.");
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void truncatesWrappedAndExplicitLinesAtBoxBoundaries(CapturedOutput output) throws IOException {
        String yaml = PROFILE.replace("東京都", "\"住所一\\n住所二\\n住所三\"");
        // 49 full-width characters fit per 472 pt line at 9.5 pt.
        yaml += "motivation: " + "あ".repeat(49 * 8) + "最終行" + "い".repeat(46) + "超過分\n";
        yaml += "requests: \"希望一\\n希望二\\n希望三\\n希望四\\n希望五\"\n";
        assertThat(text(yaml)).contains("住所一", "住所二", "最終行", "希望四")
                .doesNotContain("住所三", "超過分", "希望五");
        assertThat(output.getAll())
                .contains("Current address exceeded the 2-line limit.",
                        "Motivation exceeded the 9-line limit.",
                        "Personal requests exceeded the 4-line limit.")
                .doesNotContain("住所三", "超過分", "希望五");
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"\"", "\"   \""})
    void optionalTextMayBeMissingOrBlank(String value) throws IOException {
        String yaml = PROFILE.replace("gender: 男", "gender: " + value)
                .replace("photoPath: null", "photoPath: " + value)
                .replace("test@example.com", value)
                + "motivation: " + value + "\nrequests: " + value + "\nhistories: null\nlicenses: null\n";
        assertThat(text(yaml)).contains("貴社規定に従います。", "山田太郎")
                .doesNotContain("e-mail:", "null", "以上", "男");
    }

    @ParameterizedTest
    @CsvSource({"240,120", "120,240"})
    void photoFillsFrameAndPreservesCenteredSquare(int width, int height) throws IOException {
        var source = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = source.createGraphics();
        g.setColor(Color.RED);
        g.fillRect(0, 0, width, height);
        g.setColor(Color.BLUE);
        g.fillRect(width / 2 - 20, height / 2 - 20, 40, 40);
        g.dispose();
        Path photo = temp.resolve("photo.png");
        ImageIO.write(source, "png", photo.toFile());
        try (var doc = generate(PROFILE.replace("photoPath: null", "photoPath: '" + photo + "'"))) {
            var page = new PDFRenderer(doc).renderImage(0, 2);
            var frame = new Rectangle(-1, -1);
            var square = new Rectangle(-1, -1);
            for (int y = 0; y < page.getHeight(); y++) {
                for (int x = 0; x < page.getWidth(); x++) {
                    int rgb = page.getRGB(x, y);
                    if (rgb == Color.RED.getRGB()) frame.add(x, y);
                    if (rgb == Color.BLUE.getRGB()) square.add(x, y);
                }
            }
            assertThat(frame.getMinX() / 2).isCloseTo(439.04, within(1.0));
            assertThat(frame.getMaxX() / 2).isCloseTo(524.60, within(1.0));
            assertThat(frame.getMinY() / 2).isCloseTo(78.62, within(1.0));
            assertThat(frame.getMaxY() / 2).isCloseTo(188.36, within(1.0));
            assertThat(square.width).isPositive().isCloseTo(square.height, within(2));
            assertThat(square.getCenterX()).isCloseTo(frame.getCenterX(), within(2.0));
            assertThat(square.getCenterY()).isCloseTo(frame.getCenterY(), within(2.0));
        }
    }

    @Test
    void positionsAllFieldsAgainstMeasuredTemplateCoordinates() throws IOException {
        String yaml = PROFILE + tables(18, 6) + "motivation: |\n" + "  志望動機\n".repeat(9)
                + "requests: |\n" + "  希望事項\n".repeat(4);
        try (var doc = generate(yaml)) {
            var positions = new Positions();
            positions.getText(doc);
            positions.center("2026", 305.31, 98.3);
            positions.center("12", 343.01, 98.3);
            positions.center("13", 375.42, 98.3);
            positions.left("やまだたろう", 132, 121.38);
            positions.left("山田太郎", 132, 170.39);
            positions.center("1995", 155.45, 220.1);
            positions.center("5", 199.5, 220.1);
            positions.center("15", 243.6, 220.1);
            positions.center("31", 337.45, 220.1);
            positions.center("男", 475, 224.65);
            positions.left("とうきょうと", 132, 240.18);
            positions.left("113-0033", 134, 256.13);
            positions.left("東京都", 76, 279.33);
            positions.left("090-1234-5678", 462, 260.92);
            positions.left("e-mail: test@example.com", 76, 343.49);

            // Expected baselines in points from the top, independent of the production layout.
            double[] history = {406.79, 432.48, 458.17, 483.91, 509.71, 535.45, 561.13,
                    586.87, 612.69, 638.44, 664.18, 689.98, 715.78, 741.58, 767.38,
                    116.78, 142.58, 168.38, 194.18, 219.98, 245.80, 271.55};
            positions.center("学歴", 352.19, history[0]);
            positions.leftRow("2000", "3", "卒業", history[1]);
            positions.center("職歴", 352.19, history[2]);
            for (int i = 3; i < 21; i++) {
                String job = "職場" + (i - 2) + "社";
                if (i < 15) positions.leftRow("2020", "10", job, history[i]);
                else positions.rightRow("2020", "10", job, history[i]);
            }
            positions.check("以上", 1130.24, history[21], 1);
            double[] licenses = {318.83, 344.57, 370.31, 395.99, 421.67, 447.36};
            for (int i = 0; i < licenses.length; i++) {
                positions.rightRow("2021", "12", "資格" + (i + 1) + "号", licenses[i]);
            }
            for (int i = 0; i < 9; i++) positions.left("志望動機", 657, 505.92 + i * 15);
            for (int i = 0; i < 4; i++) positions.left("希望事項", 657, 689.98 + i * 25.8);
            assertThat(positions.cursor).isEqualTo(positions.characters.size());
        }
    }

    private static class Positions extends PDFTextStripper {
        private final List<TextPosition> characters = new ArrayList<>();
        private int cursor;

        @Override
        protected void processTextPosition(TextPosition position) {
            if (position.getFont().getName().contains("NotoSerif")) characters.add(position);
        }

        String lineAt(double baseline) {
            var line = new StringBuilder();
            for (var glyph : characters) {
                if (Math.abs(glyph.getYDirAdj() - baseline) < 0.1) line.append(glyph.getUnicode());
            }
            return line.toString();
        }

        void leftRow(String year, String month, String content, double y) {
            center(year, 95.09, y);
            center(month, 135.83, y);
            left(content, 155.94, y);
        }

        void rightRow(String year, String month, String content, double y) {
            center(year, 676.90, y);
            center(month, 717.64, y);
            left(content, 737.75, y);
        }

        void center(String text, double x, double y) { check(text, x, y, 0.5); }
        void left(String text, double x, double y) { check(text, x, y, 0); }

        void check(String text, double x, double y, double anchor) {
            var first = characters.get(cursor);
            for (int cp : text.codePoints().toArray()) {
                var glyph = characters.get(cursor++);
                assertThat(glyph.getUnicode()).as(text).isEqualTo(Character.toString(cp));
                assertThat((double) glyph.getYDirAdj()).as("%s baseline", text).isCloseTo(y, within(0.1));
            }
            var last = characters.get(cursor - 1);
            double left = first.getXDirAdj();
            double right = last.getXDirAdj() + last.getWidthDirAdj();
            assertThat(left + anchor * (right - left)).as("%s x", text).isCloseTo(x, within(0.1));
        }
    }
}
