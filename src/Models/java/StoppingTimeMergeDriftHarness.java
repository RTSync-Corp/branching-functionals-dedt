package Models.java;

import java.util.*;

public class StoppingTimeMergeDriftHarness {

    // ------------------------------------------------------------
    // Functional: stopping time to reach M heads
    // ------------------------------------------------------------
    static class MHeadsFunctional implements FunctionalMapping {

        int M;

        MHeadsFunctional(int M) { this.M = M; }

        @Override
        public double[] compute(double[] inputs) {
            int heads = 0;
            for (int i = 0; i < inputs.length; i++) {
                if (inputs[i] == 1.0) {
                    heads++;
                    if (heads == M) {
                        return new double[]{ i+1 };  // index of M-th head
                    }
                }
            }
            // never reached M heads
            return new double[]{ inputs.length };
        }

        @Override
        public String[] getInputNames() { return new String[]{ "x1","x2","x3","x4","x5","x6","x7","x8","x9","x10" }; }

        @Override
        public String[] getOutputNames() { return new String[]{ "T" }; }
    }

    // ------------------------------------------------------------
    // Prefix equivalence: same depth, same head count
    // ------------------------------------------------------------
    static PrefixEquivalence headsEquivalence = (p1, p2) -> {
        if (p1.length != p2.length) return false;
        int h1 = 0, h2 = 0;
        for (double v : p1) if (v == 1.0) h1++;
        for (double v : p2) if (v == 1.0) h2++;
        return h1 == h2;
    };

    // ------------------------------------------------------------
    // Build variables: N Bernoulli(p)
    // ------------------------------------------------------------
    static Map<String,DiscreteVariable> buildBernoulliChain(int N, double p) {
        Map<String,DiscreteVariable> map = new LinkedHashMap<>();
        for (int i = 1; i <= N; i++) {
            map.put("x"+i, new DiscreteVariable("x"+i,
                    new double[]{1.0,0.0},
                    new double[]{p,1.0-p}));
        }
        return map;
    }

    // ------------------------------------------------------------
    // Run ComputationGraph with given settings
    // ------------------------------------------------------------
    static double runCG(int N, int M, double p, boolean merge, boolean prune) {

        ComputationGraph cg = new ComputationGraph();
        FunctionalMapping fm = new MHeadsFunctional(M);
        cg.setFunctional(fm);
        cg.enablePrefixMerge(merge);
        cg.enablePruning(prune);
        cg.setPrefixEquivalence(headsEquivalence);

        cg.loadDiscreteVariables(buildBernoulliChain(N,p));

        cg.runWithLogging(fm);

        return cg.mean("T");
    }

    // ------------------------------------------------------------
    // Exact DP reference
    // ------------------------------------------------------------
    static double exactDP(int N, int M, double p) {
        double[][] dp = new double[N+1][M+1];
        dp[0][0] = 1.0;
        double[] dist = new double[N+1];

        for (int t = 0; t < N; t++) {
            for (int h = 0; h <= M; h++) {
                double pr = dp[t][h];
                if (pr == 0) continue;

                if (h >= M) {
                    dist[t] += pr;
                    continue;
                }

                dp[t+1][h+1] += pr * p;
                dp[t+1][h]   += pr * (1-p);
            }
        }

        double mean = 0.0;
        for (int t = 1; t <= N; t++) mean += t * dist[t];
        return mean;
    }

    // ------------------------------------------------------------
    // Main drift demonstration
    // ------------------------------------------------------------
    public static void main(String[] args) {

        int N = 50;
        int M = 5;
        double p = 0.6;

        double exact = exactDP(N,M,p);

        double mergeOnly = runCG(N,M,p, true, false);
        double pruneOnly = runCG(N,M,p, false, true);
        double mergePrune = runCG(N,M,p, true, true);

        System.out.println("\n=== Stopping-Time Merge Drift Demonstration ===");
        System.out.println("N=" + N + ", M=" + M + ", p=" + p);
        System.out.println("Exact DP mean: " + exact);

        System.out.println("\nMerge only (NO pruning): " + mergeOnly);
        System.out.println("Drift = " + (mergeOnly - exact));

        System.out.println("\nPrune only: " + pruneOnly);
        System.out.println("Error = " + (pruneOnly - exact));

        System.out.println("\nMerge + prune: " + mergePrune);
        System.out.println("Error = " + (mergePrune - exact));
    }
}
