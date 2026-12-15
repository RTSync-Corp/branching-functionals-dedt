**Table X.** Verification of the merging–pruning interaction on the All-heads run-length functional (horizon *N* = 20). Each execution configuration's computed mean is compared against the exact closed form $(1-p^{N+1})/(1-p)$. The three exact configurations reproduce the closed form; merging without pruning reproduces the biased estimate $1+N p^{N}$ of Proposition C.7, whose relative error equals $p$ independent of horizon. Values are produced by the differential verification test of Section 5.3.

| Execution configuration | Mean, *p* = 0.05 | Mean, *p* = 0.5 | Result |
|---|---|---|---|
| Pruning only | 1.05263158 | 1.99999905 | exact |
| Merging on undetermined prefixes only | 1.05263158 | 1.99999905 | exact |
| Merging with pruning | 1.05263158 | 1.99999905 | exact |
| Merging **without** pruning | 1.00000000 | 1.00001907 | biased |
| *Exact / closed form* $(1-p^{N+1})/(1-p)$ | *1.05263158* | *1.99999905* | *reference* |

Relative error of merging without pruning: 0.0500 at *p* = 0.05 and 0.500 at *p* = 0.5 — equal to *p* and independent of *N*. (At smaller horizons the $N p^{N}$ term remains visible: *N* = 10, *p* = 0.5 gives 0.495, approaching *p* as *N* grows.)
