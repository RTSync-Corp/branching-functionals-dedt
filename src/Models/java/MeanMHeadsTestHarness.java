package Models.java;

import java.util.*;

public class MeanMHeadsTestHarness {

    // ------------------------------------------------------------
    // Functional: stopping time to reach M heads
    // ------------------------------------------------------------
    static class MeanTossesToMHeadsFunctional implements FunctionalMapping {

        private final int N;   // maximum tosses
        private final int M;   // required number of heads

        MeanTossesToMHeadsFunctional(int N, int M) {
            this.N = N;
            this.M = M;
        }

        @Override
        public String[] getInputNames() {
            String[] names = new String[N];
            for (int i = 0; i < N; i++) names[i] = "X" + (i+1);
            return names;
        }

        @Override
        public String[] getOutputNames() {
            return new String[]{ "MeanTossesToMHeads" };
        }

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
            return new double[]{0. }; //inputs.length 
        }
    }

    // ------------------------------------------------------------
    // Determination predicate: stop when M heads reached
    // ------------------------------------------------------------
    static class MHeadsPredicate implements DeterminationPredicate {

        private final int M;

        MHeadsPredicate(int M) {
            this.M = M;
        }

        @Override
        public boolean isDetermined(double[] prefix, int depth) {
            int heads = 0;
            for (double v : prefix) {
                if (v == 1.0) heads++;
                if (heads == M) return true;
            }
            return false;
        }
    }

    // ------------------------------------------------------------
    // Prefix equivalence: same head count so far
    // ------------------------------------------------------------
    static class MHeadsEquivalence implements PrefixEquivalence {

        @Override
//        public boolean equivalent(double[] p1, double[] p2) {
//            return countHeads(p1) == countHeads(p2) && p1.length == p2.length;
//        }
        public boolean equivalent(double[] p1, double[] p2) {
            if (p1.length != p2.length) return false;
            return countHeads(p1) == countHeads(p2);
        }
        private int countHeads(double[] p) {
            int h = 0;
            for (double v : p) if (v == 1.0) h++;
            return h;
        }
    }

    // ------------------------------------------------------------
    // ParaDEVS exact mean (via ComputationGraph)
    // ------------------------------------------------------------
    static double paraDevsExact(int N, int M, double pHeads,
                                boolean prune, boolean merge) {

        ComputationGraph graph = new ComputationGraph();
        MeanTossesToMHeadsFunctional f = new MeanTossesToMHeadsFunctional(N, M);
        graph.setFunctional(f);

        Map<String, DiscreteVariable> vars = new LinkedHashMap<>();
        for (int i = 0; i < N; i++) {
            vars.put("X" + (i+1),
                     new DiscreteVariable("X" + (i+1),
                                          new double[]{0,1},     // tail, head
                                          new double[]{1-pHeads, pHeads}));
        }
        graph.loadDiscreteVariables(vars);

        graph.setDeterminationPredicate(new MHeadsPredicate(M));
        graph.setPrefixEquivalence(new MHeadsEquivalence());

        graph.enablePruning(prune);
        graph.enablePrefixMerge(merge);

        double mean = graph.runWithLogging(f);
//
        double[] outs = graph.displayOutputDistribution("MeanTossesToMHeads");
        double[] probs = graph.displayOutputProbability("MeanTossesToMHeads");
//        
//
//
         mean = 0.0;
        for (int i=0;i<outs.length;i++) {
            mean += outs[i] * probs[i];
        	 }
        return mean;
    }

    // ------------------------------------------------------------
    // MC estimator
    // ------------------------------------------------------------
    static double mcEstimate(int N, int M, int samples, double pHeads) {
        Random rng = new Random();
        double sum = 0.0;

        for (int s = 0; s < samples; s++) {
            int heads = 0;
            int tosses = 0;
            while (tosses < N && heads < M) {
                tosses++;
                if (rng.nextDouble() < pHeads) {
                    heads++;
                }
            }
            sum += tosses;
        }
        return sum / samples;
    }

    // ------------------------------------------------------------
    // Simple QMC estimator using ScrambledSobol
    // ------------------------------------------------------------
    static double qmcEstimate(int N, int M, int samples, double pHeads) {
        ScrambledSobol sobol = new ScrambledSobol(N);
        double sum = 0.0;

        for (int s = 0; s < samples; s++) {
            double[] u = sobol.next();
            int heads = 0;
            int tosses = 0;
            while (tosses < N && heads < M) {
                boolean head = (u[tosses] < pHeads);
                tosses++;
                if (head) heads++;
            }
            sum += tosses;
        }
        return sum / samples;
    }

    // ------------------------------------------------------------
    // Relative error
    // ------------------------------------------------------------
    static double relErr(double est, double exact) {
        return Math.abs((est - exact) / exact);
    }

    // ------------------------------------------------------------
    // Main comparison harness
    // ------------------------------------------------------------
    public static void main(String[] args) {

        int N = 22;      // max tosses
        int M =3;       // required heads
        double pHeads =.6;
        int samples = 100000;

        boolean prune =       true;
        boolean merge =     true;

        // Exact mean for negative binomial: E[T] = M / p
        double exact = M / pHeads;

        long tPara0 = System.nanoTime();
        double paraMean = paraDevsExact(N, M, pHeads, prune, merge);
        long tPara1 = System.nanoTime();

        long tMc0 = System.nanoTime();
        double mcMean = mcEstimate(N, M, samples, pHeads);
        long tMc1 = System.nanoTime();

        long tQmc0 = System.nanoTime();
        double qmcMean = qmcEstimate(N, M, samples, pHeads);
        long tQmc1 = System.nanoTime();

        double paraErr = relErr(paraMean, exact);
        double mcErr   = relErr(mcMean, exact);
        double qmcErr  = relErr(qmcMean, exact);

        System.out.println("\n=== Mean Tosses to M Heads (N=" + N + ", M=" + M + ", p=" + pHeads + ") ===");
        System.out.println("Exact: " + exact);

        System.out.println("ParaDEVS: mean=" + paraMean +
                           "  relErr=" + paraErr +
                           "  time=" + (tPara1 - tPara0)/1e9 + "s");

//        System.out.println("MC:       mean=" + mcMean +
//                           "  relErr=" + mcErr +
//                           "  time=" + (tMc1 - tMc0)/1e9 + "s");
//
//        System.out.println("QMC:      mean=" + qmcMean +
//                           "  relErr=" + qmcErr +
//                           "  time=" + (tQmc1 - tQmc0)/1e9 + "s");
    }
}
