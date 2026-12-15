package Models.java;

import java.util.Random;

public class StoppingTimeTestHarness {

    // ------------------------------------------------------------
    // Monte Carlo estimator
    // ------------------------------------------------------------
    static double mcEstimate(int N, int M, int samples, double p) {
        Random rng = new Random();
        double sum = 0.0;

        for (int s = 0; s < samples; s++) {
            int heads = 0;
            int tosses = 0;

            while (tosses < N && heads < M) {
                tosses++;
                if (rng.nextDouble() < p) heads++;
            }
            sum += tosses;
        }
        return sum / samples;
    }

    // ------------------------------------------------------------
    // Simple QMC estimator using ScrambledSobol
    // ------------------------------------------------------------
    static double qmcEstimate(int N, int M, int samples, double p) {
        ScrambledSobol sobol = new ScrambledSobol(N);
        double sum = 0.0;

        for (int s = 0; s < samples; s++) {
            double[] u = sobol.next();
            int heads = 0;
            int tosses = 0;

            while (tosses < N && heads < M) {
                boolean head = (u[tosses] < p);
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

        int N = 500;      // max tosses
        int M = 10;       // required heads
        double p = 0.85;  // P(head)
        int samples = 200000;

        // Exact analytic mean (valid when N >> M/p)
        double exactMean = M / p;

        // ------------------------------------------------------------
        // ParaDEVS optimized DP
        // ------------------------------------------------------------
        long t0 = System.nanoTime();
        double paraMean = StoppingTimeComputationGraph.meanStoppingTime(N, M, p);
        long t1 = System.nanoTime();
        double paraTime = (t1 - t0) / 1e9;

        // ------------------------------------------------------------
        // Monte Carlo
        // ------------------------------------------------------------
        long t2 = System.nanoTime();
        double mcMean = mcEstimate(N, M, samples, p);
        long t3 = System.nanoTime();
        double mcTime = (t3 - t2) / 1e9;

        // ------------------------------------------------------------
        // Quasi-Monte Carlo
        // ------------------------------------------------------------
        long t4 = System.nanoTime();
        double qmcMean = qmcEstimate(N, M, samples, p);
        long t5 = System.nanoTime();
        double qmcTime = (t5 - t4) / 1e9;

        // ------------------------------------------------------------
        // Print results
        // ------------------------------------------------------------
        System.out.println("\n=== Stopping-Time Comparison (N=" + N + ", M=" + M + ", p=" + p + ") ===");
        System.out.println("Exact analytic mean (M/p): " + exactMean);

        System.out.println("\nParaDEVS DP:");
        System.out.println("  mean = " + paraMean);
        System.out.println("  relErr = " + relErr(paraMean, exactMean));
        System.out.println("  time = " + paraTime + "s");

        System.out.println("\nMonte Carlo:");
        System.out.println("  mean = " + mcMean);
        System.out.println("  relErr = " + relErr(mcMean, exactMean));
        System.out.println("  time = " + mcTime + "s");

        System.out.println("\nQuasi-Monte Carlo:");
        System.out.println("  mean = " + qmcMean);
        System.out.println("  relErr = " + relErr(qmcMean, exactMean));
        System.out.println("  time = " + qmcTime + "s");
    }
}
