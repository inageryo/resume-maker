package org.example.resumemaker.pdf;

import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDFont;

import java.io.IOException;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public record PdfTextRenderer(PDPageContentStream stream, PDFont font, float pageHeight, boolean debug) {
    public enum Alignment { LEFT, CENTER, RIGHT }

    public void number(ResumeTemplateLayout.Field field, int value) throws IOException {
        String text = Integer.toString(value);
        draw(text, 9.5f, (field.left() + field.right() - width(text, 9.5f)) / 2, field.baseline());
    }

    public void cell(PdfRect box, String text, float size, Alignment alignment) throws IOException {
        if (text == null || text.isBlank()) return;
        float width = width(text, size);
        if (width > box.width()) {
            size *= box.width() / width;
            width = box.width();
        }
        float x = switch (alignment) {
            case LEFT -> box.left();
            case CENTER -> box.centerX() - width / 2;
            case RIGHT -> box.right() - width;
        };
        if (debug) {
            stream.saveGraphicsState();
            stream.setLineWidth(0.3f);
            stream.setStrokingColor(java.awt.Color.RED);
            stream.addRect(box.left(), pageHeight - box.bottom(), box.width(), box.height());
            stream.stroke();
            stream.setStrokingColor(java.awt.Color.BLUE);
            stream.moveTo(box.centerX(), pageHeight - box.top());
            stream.lineTo(box.centerX(), pageHeight - box.bottom());
            stream.stroke();
            stream.restoreGraphicsState();
        }
        // Noto Serif JP digits and Japanese glyphs have an optical center about 0.36 em above the baseline.
        draw(text, size, x, box.centerY() + size * 0.36f);
    }

    public void paragraph(String field, PdfRect box, String text, float pitch, boolean verticallyCentered)
            throws IOException {
        if (text == null || text.isBlank()) return;
        List<String> lines = new ArrayList<>();
        int capacity = (int) ((box.height() + 0.01f) / pitch);
        BreakIterator breaks = BreakIterator.getLineInstance(Locale.JAPANESE);
        paragraphs:
        for (String paragraph : text.split("\\R")) {
            breaks.setText(paragraph);
            int start = 0;
            do {
                if (lines.size() == capacity) {
                    log.warn("{} exceeded the {}-line limit. Remaining text was omitted.", field, capacity);
                    break paragraphs;
                }
                int end = lineEnd(paragraph, start, box.width(), breaks);
                lines.add(paragraph.substring(start, end).stripTrailing());
                start = end;
                while (start < paragraph.length() && paragraph.charAt(start) == ' ') start++;
            } while (start < paragraph.length());
        }
        float top = box.top() + (verticallyCentered ? (box.height() - lines.size() * pitch) / 2 : 0);
        for (String line : lines) {
            cell(new PdfRect(box.left(), top, box.right(), top + pitch), line, 9.5f, Alignment.LEFT);
            top += pitch;
        }
    }

    private int lineEnd(String text, int start, float maxWidth, BreakIterator breaks) throws IOException {
        float used = 0;
        int end = start;
        while (end < text.length()) {
            int cp = text.codePointAt(end);
            used += width(Character.toString(cp), 9.5f);
            if (used > maxWidth) {
                if (cp == ' ') return end;
                int boundary = breaks.preceding(end + 1);
                if (boundary > start) return boundary;
                // Only split a word if it cannot fit on an empty line.
                return end > start ? end : start + Character.charCount(cp);
            }
            end += Character.charCount(cp);
        }
        return end;
    }

    private float width(String text, float size) throws IOException {
        return font.getStringWidth(text) * size / 1000;
    }

    public void draw(String text, float size, float x, float baseline) throws IOException {
        if (text == null || text.isBlank()) return;
        float y = pageHeight - baseline;
        if (debug) {
            stream.saveGraphicsState();
            stream.setStrokingColor(java.awt.Color.GREEN);
            stream.setLineWidth(0.3f);
            stream.moveTo(x, y);
            stream.lineTo(x + width(text, size), y);
            stream.stroke();
            stream.restoreGraphicsState();
        }
        stream.beginText();
        stream.setFont(font, size);
        stream.newLineAtOffset(x, y);
        stream.showText(text);
        stream.endText();
    }
}
