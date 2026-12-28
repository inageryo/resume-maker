package org.example.resumemaker.pdf;

import java.util.List;
import java.util.stream.IntStream;

public final class ResumeTemplateLayout {
    private ResumeTemplateLayout() {}

    public static final PdfRect PHOTO = new PdfRect(439.04f, 78.62f, 524.60f, 188.36f);
    public static final PdfRect KANA = new PdfRect(132, 110.67f, 389, 126.32f);
    public static final PdfRect NAME = new PdfRect(132, 126.32f, 389, 203.66f);
    public static final PdfRect GENDER = new PdfRect(395, 213, 555, 229.46f);
    public static final PdfRect ADDRESS_KANA = new PdfRect(132, 229.46f, 450, 245.5f);
    public static final PdfRect ADDRESS = new PdfRect(76, 258, 449, 293.81f);
    public static final PdfRect PHONE = new PdfRect(462, 245, 550, 270);
    public static final PdfRect EMAIL = new PdfRect(76, 322, 449, 358.13f);
    public static final PdfRect MOTIVATION = new PdfRect(657, 495, 1129, 635);
    public static final PdfRect REQUESTS = new PdfRect(657, 673.66f, 1129, 776.86f);

    // Baselines and gaps between the preprinted date labels.
    public record Field(float left, float right, float baseline) {}
    // Extend the open year field to give four digits the same padding as a two-digit month.
    public static final Field YEAR = new Field(289.33f, 321.29f, 98.3f);
    public static final Field MONTH = new Field(332.33f, 353.69f, 98.3f);
    public static final Field DAY = new Field(364.73f, 386.10f, 98.3f);
    public static final Field BIRTH_YEAR = new Field(139, 171.9f, 220.1f);
    public static final Field BIRTH_MONTH = new Field(183, 216, 220.1f);
    public static final Field BIRTH_DAY = new Field(227, 260.2f, 220.1f);
    public static final Field AGE = new Field(326.4f, 348.5f, 220.1f);

    public record Row(PdfRect year, PdfRect month, PdfRect content) {}

    // Center lines of the rules in mhlw-resume-a3.pdf, excluding headers.
    public static final List<Row> LEFT = rows(67.46f, 122.72f, 148.94f, 555.43f,
            390.53f, 416.21f, 441.91f, 467.59f, 493.39f, 519.19f, 544.87f, 570.55f,
            596.35f, 622.18f, 647.86f, 673.66f, 699.46f, 725.26f, 751.06f, 776.86f);
    public static final List<Row> RIGHT = rows(649.27f, 704.53f, 730.75f, 1137.24f,
            100.46f, 126.26f, 152.06f, 177.86f, 203.66f, 229.46f, 255.29f, 280.97f);
    public static final List<Row> LICENSES = rows(649.27f, 704.53f, 730.75f, 1137.24f,
            302.57f, 328.25f, 354.05f, 379.73f, 405.41f, 431.09f, 456.79f);

    private static List<Row> rows(float left, float month, float content, float right, float... borders) {
        return IntStream.range(0, borders.length - 1).mapToObj(i -> new Row(
                new PdfRect(left, borders[i], month, borders[i+1]),
                new PdfRect(month, borders[i], content, borders[i+1]),
                new PdfRect(content + 7, borders[i], right - 7, borders[i+1]))).toList();
    }
}
