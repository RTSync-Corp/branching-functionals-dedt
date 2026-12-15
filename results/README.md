# Results

Reported result artifacts and the source that regenerates each.

| Manuscript item | How to regenerate | Status |
|---|---|---|
| Appendix A.3 dose/Cmax validation | `Models.java.PKPredictionWorkflow` → `src/Models/txt/ChildrenOutput.csv` | included (standalone Java) |
| Table 1 / Table X (four-configuration verification) | `StoppingTimeMergeDriftHarness` (merging without pruning → the C.7/C.8 bias) and `TestHarnessMerge`; `results/table_X.md` holds the All-heads instance | **included** |
| **Appendix D.1 coin functionals (Figure 7)** | the coin harnesses in `src/Models/java/` (All-heads, num-heads, mean-heads, run-length, stopping-time) — see that folder's README | **included** |
| **Appendix D.2 Weibull — Figure 8 + D.1–D.3** | `WeibullMultiKBenchmark` sweeps G per k → `src/Models/txt/Book3.csv`; `WeibullPlotter` writes the PNG panels in `weibull_figures/` | **included** |
| Figures 3, 4 (SRO vs threshold) | `pediatric/.../PediatricDoseTestHarness` (+ `PediatricDoseMapping`) → `safety_thresholds.csv` | **included** (pediatric lineage) |
| Appendix B — Figure B.2 (emesis-rate sweep) | `pediatric/.../VomitRedoseSweepHarness` → `vomit_sweep_results.csv` | **included** |
| Appendix B — Figure B.3 (CES1 stratification) | `pediatric/.../VomitRedoseCES1SweepHarness` → `vomit_ces1_sweep.csv` | **included** |
| Appendix A — PK derivation (CL, V, CES1, F_eff) | `pediatric/.../PediatricPKEstimation`, `ParameterScaling`, etc. (MS4-dependent) | **included** |

## Weibull benchmark (Appendix D.2)

- `WeibullMultiKBenchmark.java` — sweeps G ∈ {200, 500, 1000, 2000, 5000, 10000}
  for each shape k, recording the granular estimate, mean error, and time, and
  the Monte Carlo estimate (N = 1000·G draws, seed 12345, 30 repeats). This is
  the raw benchmark behind the paper.
- `WeibullBenchmark.java` — single-k version.
- `WeibullBranchingMarkov.java`, `WeibullBranchingMarkovTimed.java` — the
  branching-Markov Weibull computation (untimed / timed).
- `WeibullPlotter.java` — the analysis script: reads `src/Models/txt/Book3.csv`
  and writes the figure panels. **Needs JFreeChart** (see `scripts/`).

`weibull_figures/` holds the generated panels for k = 0.5, 1.0, 1.5, 3.0:
`speedup_k*` (Figure 8, equal-error speedup), `meanErr_k*` and `runtime_k*`
(Figure D.1 error-vs-time and the D.3 flipped view), `varErr_k*` (variance
error). `Book3.csv` / `Book3.xlsx` is the benchmark results file the plotter
consumes.

> Note: `WeibullPlotter` currently writes raster PNG. For the camera-ready
> figures, route it through `scripts/FigureExport.java` to emit vector PDF/SVG
> (manuscript Minor 9).

## Table X

`table_X.md` holds the four-configuration result for the All-heads run-length
functional (N = 20, p = 0.05 and p = 0.5): the three exact configurations
reproduce the closed form and merging-without-pruning reproduces the biased
estimate 1 + N·pᴺ of Proposition C.7.
