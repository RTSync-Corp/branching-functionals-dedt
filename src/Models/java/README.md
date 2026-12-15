# Branching-functional engine and harnesses

Core engine (package `Models.java`):

| File | Role |
|---|---|
| `FunctionalMapping.java` | interface: a functional `F(inputs) → outputs` |
| `ComputationGraph.java` | the engine — branch expansion with determination pruning and prefix merging, producing the exact output distribution (`runBranchExpansion`) |
| `StoppingTimeComputationGraph.java` | exact distribution of a stopping time `T` |
| `DiscreteVariable.java` | a coordinate: finite domain with a normalized mass function |
| `PipelineFunctionalMapping.java` | staged / pipeline functional (the pediatric dose→SRO pipeline used for the SRO results and Appendix B) |

Coin-functional harnesses (Appendix D.1, the four functionals of Figure 7, and
the merge/pruning verification). Each is runnable (`main`) and prints its
results; none reads external data:

| File | Functional / purpose |
|---|---|
| `AllHeadsTestHarness.java` | All-heads, `F = P(Hᴺ)` (pruning-dominated rare event) |
| `NumHeadsTestHarness.java` | number of heads |
| `MeanMHeadsTestHarness.java` | mean heads / `E[·]` over the count |
| `LengthHeadsTestHarness.java` | All-heads run length |
| `StoppingTimeTestHarness.java` | Stop-at-M and tail probabilities `P(T_M > t*)` |
| `StoppingTimeMergeDriftHarness.java` | merging **without** pruning — reproduces the systematic bias of Proposition C.7 / Corollary C.8 (Table 1 / Table X) |
| `TestHarnessMerge.java` | merge-correctness verification |

Build and run (from the project root), e.g. the All-heads harness:

```bash
mkdir -p out
javac -d out src/Models/java/FunctionalMapping.java \
             src/Models/java/DiscreteVariable.java \
             src/Models/java/ComputationGraph.java \
             src/Models/java/AllHeadsTestHarness.java
java -cp out Models.java.AllHeadsTestHarness
```

The stopping-time harnesses also need `StoppingTimeComputationGraph.java` on the
compile line; `PipelineFunctionalMapping.java` needs `ComputationGraph.java`.
These classes are plain Java (no external libraries).
