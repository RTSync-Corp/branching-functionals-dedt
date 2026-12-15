# Figure export helpers

Both helpers export charts as **vector** graphics (PDF + SVG, fonts embedded as
selectable text) with a raster PNG preview — satisfying the production
requirement that graphs not be raster.

- `figure_export.py` — Python/matplotlib. `fx.apply_style()` then
  `fx.save(fig, "fig7")` → `fig7.pdf`, `fig7.svg`, `fig7_preview.png`.
- `FigureExport.java` — Java/JFreeChart. `FigureExport.applyStyle(chart)` then
  `FigureExport.save(chart, "fig7", w, h)`. Dependencies (Java 8 compatible):
  `org.jfree:jfreechart:1.5.4`, `org.jfree:jfreesvg:3.4`,
  `com.orsonpdf:orsonpdf:1.9`.

Use whichever matches the environment the paper's plots were generated in, then
import the resulting PDFs into the manuscript.
