import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.ui.Drawable;          // JFreeChart implements this
import org.jfree.graphics2d.svg.SVGGraphics2D;
import org.jfree.graphics2d.svg.SVGUtils;

import com.orsonpdf.PDFDocument;
import com.orsonpdf.Page;

/**
 * FigureExport — drop-in vector export for the Branching Functionals figures,
 * the Java 8 counterpart of figure_export.py.
 *
 * Usage:
 *     JFreeChart chart = ...;            // build your chart as usual
 *     FigureExport.applyStyle(chart);    // consistent, vector-safe typography
 *     FigureExport.save(chart, "fig7", 720, 540);   // fig7.pdf, fig7.svg, fig7_preview.png
 *
 * Why this satisfies the reviewer:
 *   - PDF (OrsonPDF) and SVG (JFreeSVG) are true vector: every line and glyph is
 *     drawn through Graphics2D, so nothing pixelates at any magnification.
 *   - Text is emitted as text (drawString), not rasterized, and OrsonPDF embeds
 *     the TrueType fonts it uses, so labels stay selectable in the PDF.
 *   - Insert the PDFs into Word via Insert > Pictures; modern Word keeps them vector.
 *
 * Build dependencies (Java 8 compatible versions):
 *   org.jfree:jfreechart:1.5.4
 *   org.jfree:jfreesvg:3.4            (package org.jfree.graphics2d.svg)
 *   com.orsonpdf:orsonpdf:1.9         (package com.orsonpdf)
 */
public final class FigureExport {

    private FigureExport() { }

    /** Journal-friendly, vector-safe defaults applied to a chart. */
    public static void applyStyle(JFreeChart chart) {
        String family = "Arial";                 // falls back to the JVM's sans-serif
        Font base    = new Font(family, Font.PLAIN, 9);
        Font axis    = new Font(family, Font.PLAIN, 9);
        Font tick    = new Font(family, Font.PLAIN, 8);
        Font legend  = new Font(family, Font.PLAIN, 8);
        Font title   = new Font(family, Font.BOLD, 10);

        StandardChartTheme theme = new StandardChartTheme("BF");
        theme.setExtraLargeFont(title);          // chart title   ~10 pt
        theme.setLargeFont(axis);                // axis labels    ~9 pt
        theme.setRegularFont(legend);            // legend         ~8 pt
        theme.setSmallFont(tick);                // tick labels    ~8 pt
        theme.setChartBackgroundPaint(Color.WHITE);
        theme.setPlotBackgroundPaint(Color.WHITE);
        theme.setDomainGridlinePaint(new Color(0xCC, 0xCC, 0xCC));
        theme.setRangeGridlinePaint(new Color(0xCC, 0xCC, 0xCC));
        theme.setGridBandPaint(Color.WHITE);
        theme.apply(chart);

        chart.setBackgroundPaint(Color.WHITE);
        if (chart.getTitle() != null) chart.getTitle().setFont(title);
        // keep axis lines thin, like the matplotlib 0.8 pt default
        chart.getPlot().setOutlineStroke(new BasicStroke(0.8f));
        // silence unused-variable warnings on the explicitly named fonts
        if (base == null) throw new IllegalStateException();
    }

    /**
     * Write {stem}.pdf and {stem}.svg (both vector) plus {stem}_preview.png.
     *
     * @param chart  the chart to export
     * @param stem   output basename without extension, e.g. "fig7" or "figD1"
     * @param w      width in points/pixels at final size
     * @param h      height in points/pixels at final size
     */
    public static void save(JFreeChart chart, String stem, int w, int h) throws IOException {
        Rectangle2D bounds = new Rectangle2D.Double(0, 0, w, h);
        savePdf(chart, stem + ".pdf", bounds);
        saveSvg(chart, stem + ".svg", w, h, bounds);
        savePreviewPng(chart, stem + "_preview.png", w, h, 3);  // 3x = ~300 dpi preview
        System.out.println("saved " + stem + ".pdf / " + stem + ".svg (+ 3x png preview)");
    }

    /** Generic overload: export anything that can paint into a Graphics2D (vector). */
    public static void save(Drawable drawable, String stem, int w, int h) throws IOException {
        Rectangle2D bounds = new Rectangle2D.Double(0, 0, w, h);
        savePdf(drawable, stem + ".pdf", bounds);
        saveSvg(drawable, stem + ".svg", w, h, bounds);
        if (drawable instanceof JFreeChart) {
            savePreviewPng((JFreeChart) drawable, stem + "_preview.png", w, h, 3);
        }
        System.out.println("saved " + stem + ".pdf / " + stem + ".svg");
    }

    // ---- vector PDF via OrsonPDF ----
    private static void savePdf(Drawable drawable, String file, Rectangle2D bounds) {
        PDFDocument pdf = new PDFDocument();
        Page page = pdf.createPage(bounds);
        Graphics2D g2 = page.getGraphics2D();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawable.draw(g2, bounds);
        pdf.writeToFile(new File(file));
    }

    // ---- vector SVG via JFreeSVG ----
    private static void saveSvg(Drawable drawable, String file, int w, int h,
                                Rectangle2D bounds) throws IOException {
        SVGGraphics2D g2 = new SVGGraphics2D(w, h);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawable.draw(g2, bounds);
        SVGUtils.writeToSVG(new File(file), g2.getSVGElement());
    }

    // ---- raster preview only (the PDF/SVG above are the vector deliverables) ----
    private static void savePreviewPng(JFreeChart chart, String file, int w, int h, int scale)
            throws IOException {
        BufferedImage img = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.scale(scale, scale);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        chart.draw(g2, new Rectangle2D.Double(0, 0, w, h));
        g2.dispose();
        ImageIO.write(img, "png", new File(file));
    }

    // ---- self-test: build a simple chart and export it as real vector ----
    public static void main(String[] args) throws IOException {
        org.jfree.data.xy.XYSeries s = new org.jfree.data.xy.XYSeries("demo");
        s.add(1, 1); s.add(2, 4); s.add(3, 9);
        org.jfree.data.xy.XYSeriesCollection ds = new org.jfree.data.xy.XYSeriesCollection(s);
        JFreeChart chart = org.jfree.chart.ChartFactory.createXYLineChart(
                "self-test", "x", "y", ds);
        applyStyle(chart);
        save(chart, "figure_export_selftest", 480, 360);
    }
}
