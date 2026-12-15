"""
figure_export.py  —  drop-in vector export for the Branching Functionals figures.

Put this file in your plotting folder (next to WeibullEqualTime.py, the coin
speedup script, etc.) and use it in place of plt.savefig(...).

    import figure_export as fx
    fx.apply_style()           # once, before you create figures
    ...                        # build your figure as usual
    fx.save(fig, "fig7")       # writes fig7.pdf (vector), fig7.svg, fig7_preview.png

Why this satisfies the reviewer:
  - PDF/SVG are true vector: lines and text stay sharp at any magnification.
  - pdf.fonttype/ps.fonttype = 42 embeds TrueType fonts as selectable text,
    not Type-3 subsets (which many journal production systems reject).
  - svg.fonttype = 'none' keeps SVG text as text so it stays editable.
Insert the PDFs into Word via Insert > Pictures; modern Word keeps them vector.
"""

import matplotlib as mpl
import matplotlib.pyplot as plt


def apply_style():
    """Journal-friendly, vector-safe defaults. Call once before plotting."""
    mpl.rcParams.update({
        # --- vector/font embedding (the part the reviewer asked for) ---
        "pdf.fonttype": 42,        # embed TrueType, selectable text (not Type 3)
        "ps.fonttype": 42,
        "svg.fonttype": "none",    # SVG text stays as text, editable
        # --- consistent typography across every figure ---
        "font.family": "sans-serif",
        "font.sans-serif": ["Arial", "Helvetica", "Liberation Sans", "DejaVu Sans"],
        "font.size": 9,            # >= 8 pt at final print size
        "axes.titlesize": 10,
        "axes.labelsize": 9,
        "xtick.labelsize": 8,
        "ytick.labelsize": 8,
        "legend.fontsize": 8,
        "axes.linewidth": 0.8,
        "lines.linewidth": 1.4,
        "savefig.bbox": "tight",
        "savefig.facecolor": "white",
        "figure.dpi": 150,
    })


def save(fig, stem, preview_dpi=300):
    """Write <stem>.pdf and <stem>.svg (both vector) plus a raster preview.

    fig        : a matplotlib Figure (or None to use the current figure)
    stem       : output basename without extension, e.g. "fig7" or "figD1"
    preview_dpi: resolution of the PNG preview only (the PDF/SVG are vector)
    """
    if fig is None:
        fig = plt.gcf()
    fig.savefig(f"{stem}.pdf")                       # vector, for Word / production
    fig.savefig(f"{stem}.svg")                       # vector, editable
    fig.savefig(f"{stem}_preview.png", dpi=preview_dpi)
    print(f"saved {stem}.pdf / {stem}.svg (+ {preview_dpi}dpi preview)")


if __name__ == "__main__":
    # tiny self-test so you can confirm it produces real vector output
    apply_style()
    fig, ax = plt.subplots(figsize=(4, 3))
    ax.plot([1, 2, 3], [1, 4, 9], marker="o", label="demo")
    ax.set_xlabel("x"); ax.set_ylabel("y"); ax.legend()
    save(fig, "figure_export_selftest")
