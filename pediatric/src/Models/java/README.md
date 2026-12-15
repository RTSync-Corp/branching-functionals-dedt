# Pediatric lineage — Appendix A, Appendix B, Figures 3–4

These sources were built against a **different `ComputationGraph` snapshot** than
the coin/Weibull code under the top-level `src/Models/java/`. This one exposes
`runBranchExpansion()` and `getSafetyRecommendationOutcomeDistribution()` (the
dose→SRO pipeline); the Appendix D one does not. The two are kept in separate
source trees so each compiles against the engine that actually produced its
results. Compile this tree on its own (do not mix the two `ComputationGraph`
classes on one classpath).

## Engine (this lineage)
`ComputationGraph.java` (SRO API), `DiscreteVariable.java`,
`FunctionalMapping.java`, `InputVariableLoader.java`.

## Figures 3–4 — SRO vs threshold
`PediatricDoseTestHarness.java` (sweeps the safety threshold, writes
`safety_thresholds.csv`) with `PediatricDoseMapping.java`.

## Appendix B — emesis–redose branching functional
- `VomitRedoseMapping.java`, `VomitRedoseCES1Mapping.java` — the functional and
  its CES1-phenotype variant (Tables B.1, B.4, B.5).
- `VomitRedoseTestHarness.java` — single-case run.
- `VomitRedoseSweepHarness.java` — sweeps the emesis rate → `vomit_sweep_results.csv`
  (Figure B.2).
- `VomitRedoseCES1SweepHarness.java` — stratifies by CES1 phenotype →
  `vomit_ces1_sweep.csv` (Figure B.3).

Data for these lives in `pediatric/src/Models/txt/`.

## Appendix A — pediatric PK derivation (DEVS / MS4-dependent)
`PediatricPKEstimation`, `ParameterScaling`, `ModifiedAllometry_AllometricScaler`,
`HillFunction_MaturationAdjuster`, `WeightBasedDosing_DoseSelector`,
`BioavailabilityComputer`, `AUCCalculator`, `AdultReference`, `PKComputation`,
`PKValidator`, `VariabilityEngine` — the clearance/volume/CES1/F_eff/maturation
machinery. Several import `com.ms4systems.devs.*` and need the MS4 Systems
library (as with the DEVS models in the top-level tree).
