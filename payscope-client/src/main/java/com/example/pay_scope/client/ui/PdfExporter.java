package com.example.pay_scope.client.ui;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Экспорт отчёта в PDF. Для кириллицы используется шрифт, установленный в системе (в Windows – Arial). */
public final class PdfExporter {
    private static final String[] FONTS = {
            "C:/Windows/Fonts/arial.ttf", "C:/Windows/Fonts/segoeui.ttf", "C:/Windows/Fonts/calibri.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", "/Library/Fonts/Arial.ttf"};
    private static final float MARGIN = 40f;
    private static final float ROW = 20f;

    private PdfExporter() {}

    /** @param widths относительные ширины столбцов; столбцы, кроме первого, выравниваются вправо. */
    public static void export(File file, String title, String subtitle, List<String> headers,
                              List<List<String>> rows, float[] widths) throws IOException {
        File fontFile = null;
        for (String p : FONTS) {
            File f = new File(p);
            if (f.isFile()) { fontFile = f; break; }
        }
        if (fontFile == null) throw new IOException("Не найден системный шрифт с кириллицей для формирования PDF.");

        try (PDDocument doc = new PDDocument()) {
            PDType0Font font = PDType0Font.load(doc, fontFile);
            PDRectangle size = PDRectangle.A4;
            float usable = size.getWidth() - 2 * MARGIN;
            float sum = 0;
            for (float w : widths) sum += w;
            float[] cw = new float[widths.length];
            for (int i = 0; i < cw.length; i++) cw[i] = usable * widths[i] / sum;

            PDPage page = new PDPage(size);
            doc.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float y = size.getHeight() - MARGIN;

            text(cs, font, 16, MARGIN, y, title);
            y -= 20;
            text(cs, font, 10, MARGIN, y, subtitle);
            y -= 28;
            y = line(cs, font, y, cw, headers, true);

            for (List<String> r : rows) {
                if (y < MARGIN + ROW) {
                    cs.close();
                    page = new PDPage(size);
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    y = size.getHeight() - MARGIN;
                    y = line(cs, font, y, cw, headers, true);
                }
                y = line(cs, font, y, cw, r, false);
            }
            cs.close();
            doc.save(file);
        }
    }

    private static float line(PDPageContentStream cs, PDType0Font font, float y, float[] cw, List<String> cells,
                              boolean header) throws IOException {
        if (header) {
            cs.setNonStrokingColor(0.93f, 0.95f, 0.97f);
            float total = 0;
            for (float w : cw) total += w;
            cs.addRect(MARGIN, y - 6, total, ROW);
            cs.fill();
            cs.setNonStrokingColor(0f, 0f, 0f);
        }
        float x = MARGIN;
        for (int i = 0; i < cw.length; i++) {
            String t = fit(font, 10, i < cells.size() ? cells.get(i) : "", cw[i] - 10);
            float tw = font.getStringWidth(t) / 1000f * 10;
            float tx = i == 0 ? x + 4 : x + cw[i] - 6 - tw;
            text(cs, font, 10, tx, y, t);
            x += cw[i];
        }
        return y - ROW;
    }

    private static void text(PDPageContentStream cs, PDType0Font font, float size, float x, float y, String s)
            throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(s);
        cs.endText();
    }

    private static String fit(PDType0Font font, float size, String s, float max) throws IOException {
        String t = s == null ? "" : s.replace('\u00A0', ' ');
        while (t.length() > 1 && font.getStringWidth(t) / 1000f * size > max) t = t.substring(0, t.length() - 1);
        return t;
    }
}
