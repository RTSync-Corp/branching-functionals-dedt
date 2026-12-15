# Availability of Data and Code statement

Paste the following into the manuscript (fill the two placeholders once the
archive is minted):

> **Availability of Data and Code.** The source code and data supporting this
> study are openly available at https://github.com/<org>/<repo> and archived at
> Zenodo, https://doi.org/10.5281/zenodo.XXXXXXX. The repository contains the
> branching-functional engine and the harnesses that reproduce the
> coin-functional benchmarks (Appendix D.1), the Weibull benchmark with its data
> and generated figures (Appendix D.2), the merge–pruning verification (Table 1),
> the pediatric dose–SRO pipeline and emesis–redose case study (Appendices A and
> B, Figures 3–4), and the figure-export utilities. The core engine and the
> coin/Weibull harnesses are plain Java (JDK 8+); the DEVS models and the
> pediatric PK-derivation classes additionally require the MS4 Systems DEVS
> library, which is available separately from MS4 Systems / RTSync Corp. All code
> and data are © RTSync Corp., all rights reserved; they are provided for
> inspection and reproduction of the results reported here, and no reuse license
> is granted.

## Minting the DOI (GitHub + Zenodo)

1. Create a GitHub repository (public) and push this folder.
   - With no license file present, the code is "all rights reserved" by default
     on GitHub, matching `COPYRIGHT.txt`.
2. Log in to https://zenodo.org with the GitHub account and, under
   **Settings → GitHub**, flip the repository switch to **On**.
3. In GitHub, create a **Release** (e.g. tag `v1.0.0`). Zenodo captures that
   release automatically and mints a DOI for the snapshot.
4. On the Zenodo deposit, set access to **Restricted / All rights reserved** if
   you do not wish to grant reuse (Zenodo requires a choice; this preserves the
   same terms as `COPYRIGHT.txt`).
5. Copy the DOI into `CITATION.cff`, into the statement above, and into the
   manuscript, then update the GitHub URL in both files.
