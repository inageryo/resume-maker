package org.example.resumemaker.pdf;

// Template coordinates in points from the top left.
public record PdfRect(float left, float top, float right, float bottom) {
    public float width() { return right - left; }
    public float height() { return bottom - top; }
    public float centerX() { return (left + right) / 2; }
    public float centerY() { return (top + bottom) / 2; }
}
