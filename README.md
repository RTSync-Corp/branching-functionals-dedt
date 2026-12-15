# Branching Functionals — Reproducibility Package

Code and results accompanying the paper **"Branching Functionals: Stochastic
Decision Support for Digital Twins"** (Zeigler, Carter, Koertje, Kim),
manuscript **DEDT-88565**, accepted for publication.

This repository is provided so that readers can inspect the implementation and
regenerate the paper's reported numbers and figures.

This package contains the core branching-functional engine, the coin-functional
harnesses (Appendix D.1 / Figure 7 and the merge-pruning verification), the
Weibull benchmark (Appendix D.2 / Figure 8, D.1–D.3) with its data and figures,
the pediatric PK / dose-prediction pipeline (Appendix A) and the DEVS PK models,
and the figure-export helpers. See `src/Models/java/README.md` for the engine
and harness map and `results/README.md` for the figure/table → source mapping.

---

## Layout

```
src/Models/java/            Appendix D (coin + Weibull) engine, harnesses,
                            the standalone PK pipeline, and the DEVS models
src/Models/txt/             CSV inputs/outputs for the PK pipeline + Weibull data
pediatric/src/Models/java/  Appendix A/B + Figures 3-4 (dose→SRO) — SEPARATE engine
pediatric/src/Models/txt/   emesis–redose sweep data
scripts/                    Vector figure-export helpers (Java + Python)
results/                    Reported result tables and figures
```

> **Two engine snapshots.** The coin/Weibull code (`src/Models/java/`) and the
> pediatric SRO code (`pediatric/src/Models/java/`) were built against two
> different `ComputationGraph` versions and do not share a classpath. Each tree
> compiles on its own; see `pediatric/src/Models/java/README.md`. Consolidating
> to a single engine is a cleanup to do before final release if desired.

## Requirements

- **Java 8+** (the pipeline tools are plain Java; the DEVS models need the MS4
  Systems library — see below).
- For the figure helpers: Python 3 with matplotlib, **or** Java with JFreeChart
  1.5.4 + JFreeSVG 3.4 + OrsonPDF 1.9. See `scripts/`.

## Two tiers of code

**1. Standalone PK pipeline (no external dependencies).** Reproduces the
Appendix A cohort and the Appendix A.3 dose/Cmax validation:

| Class | Role |
|---|---|
| `PKAdultSummary` | summarizes the adult PK cohort |
| `PKAdultAUCDistribution` | produces `AdultAUC.csv` (three AUC tertiles) |
| `PKChildDoseCmaxPrediction` | reads `AdultAUC.csv` + `ChildrenInput.csv`, writes `ChildrenOutput.csv` (per-child predicted dose and Cmax with pass/fail) |
| `PKPredictionWorkflow` | runs the three above in order |

Build and run from the project root:

```bash
mkdir -p out
javac -d out src/Models/java/PKAdultSummary.java \
             src/Models/java/PKAdultAUCDistribution.java \
             src/Models/java/PKChildDoseCmaxPrediction.java \
             src/Models/java/PKPredictionWorkflow.java
java -cp out Models.java.PKPredictionWorkflow
```

Inputs and outputs live under `src/Models/txt/` (see that folder's README).

**2. DEVS PK models (require the MS4 Systems DEVS library).** `DoseGenerator`,
`PKDecay`, `PKObserver`, and the coupled `PKExperiment` (with SimViewer) import
`com.ms4systems.devs.*`. That library is **not bundled** — obtain it from MS4
Systems / RTSync and place its JARs on the classpath to build and run these.

## Reproducing figures

The figures were plotted and exported as vector graphics. `scripts/` contains
the export helpers used (`figure_export.py` for Python/matplotlib,
`FigureExport.java` for Java/JFreeChart) that emit PDF + SVG with embedded
fonts. See `results/README.md` for the figure/table → source mapping.

## Known portability note

`PKPredictionWorkflow` and `PKChildDoseCmaxPrediction` reference the input
folder with a Windows path literal (`src\Models\txt`). On macOS/Linux, adjust
that literal (or run on Windows) so the tools find `src/Models/txt/`.

## License

See `COPYRIGHT.txt`. © RTSync Corp. All rights reserved. No reuse license is
granted at this time.

## Citation

See `CITATION.cff`. Update the DOI once the Zenodo archive is minted.
