package Models.java;
import java.util.Random;

public class WeibullBenchmark {

    // ------------------------------------------------------------
    // Inverse CDF for Weibull(k, ?)
    // ------------------------------------------------------------
    public static double invWeibull(double u, double k, double lambda) {
        return lambda * Math.pow(-Math.log(1.0 - u), 1.0 / k);
    }

    // ------------------------------------------------------------
    // Granular RNG for Weibull
    // ------------------------------------------------------------
    public static class GranularWeibullRNG {
        private final int G;
        private final double k, lambda;
        private int index;
        private final double invG;

        public GranularWeibullRNG(int G, double k, double lambda) {
            this.G = G;
            this.k = k;
            this.lambda = lambda;
            this.index = 0;
            this.invG = 1.0 / G;
        }

        public double next() {
            double u = (index + 0.5) * invG;
            index++;
            if (index >= G) index = 0;
            return invWeibull(u, k, lambda);
        }
    }

    // ------------------------------------------------------------
    // True mean and variance of Weibull(k, ?)
    // ------------------------------------------------------------
    public static double trueMean(double k, double lambda) {
        return lambda * gamma(1.0 + 1.0 / k);
    }

    public static double trueVar(double k, double lambda) {
        double m1 = gamma(1.0 + 1.0 / k);
        double m2 = gamma(1.0 + 2.0 / k);
        return lambda * lambda * (m2 - m1 * m1);
    }

    // ------------------------------------------------------------
    // Gamma function via Lanczos approximation
    // ------------------------------------------------------------
    public static double gamma(double z) {
        double[] p = {
            676.5203681218851, -1259.1392167224028,
            771.32342877765313, -176.61502916214059,
            12.507343278686905, -0.13857109526572012,
            9.9843695780195716e-6, 1.5056327351493116e-7
        };
        int g = 7;
        if (z < 0.5) {
            return Math.PI / (Math.sin(Math.PI * z) * gamma(1 - z));
        }
        z -= 1;
        double x = 0.99999999999980993;
        for (int i = 0; i < p.length; i++) {
            x += p[i] / (z + i + 1);
        }
        double t = z + g + 0.5;
        return Math.sqrt(2 * Math.PI) * Math.pow(t, z + 0.5) * Math.exp(-t) * x;
    }

    // ------------------------------------------------------------
    // Benchmark sweep
    // ------------------------------------------------------------
    public static void sweepWeibull() {

        int[] Gvalues = {200, 500, 1000, 2000, 5000, 10000};

        // Choose Weibull parameters
        double k = 1.5;      // try 0.5, 1.0, 1.5, 3.0
        double lambda = 1.0;

        double trueMean = trueMean(k, lambda);
        double trueVar  = trueVar(k, lambda);

        System.out.println("G, "
                + "meanErr_g, varErr_g, time_g_ms, "
                + "meanErr_mc, varErr_mc, time_mc_ms");

        for (int G : Gvalues) {

            long N = G;  // fair comparison: same number of samples

            // ---------------- Granular ----------------
            GranularWeibullRNG grng = new GranularWeibullRNG(G, k, lambda);

            long t0 = System.nanoTime();
            double sumG = 0.0, sumG2 = 0.0;
            for (long i = 0; i < N; i++) {
                double x = grng.next();
                sumG += x;
                sumG2 += x * x;
            }
            long t1 = System.nanoTime();

            double meanG = sumG / N;
            double varG  = sumG2 / N - meanG * meanG;

            double meanErrG = Math.abs(meanG - trueMean);
            double varErrG  = Math.abs(varG - trueVar);
            double timeGms  = (t1 - t0) / 1e6;

            // ---------------- Monte Carlo ----------------
            Random rng = new Random(12345);

            long t2 = System.nanoTime();
            double sumM = 0.0, sumM2 = 0.0;
            for (long i = 0; i < N; i++) {
                double u = rng.nextDouble();
                double x = invWeibull(u, k, lambda);
                sumM += x;
                sumM2 += x * x;
            }
            long t3 = System.nanoTime();

            double meanM = sumM / N;
            double varM  = sumM2 / N - meanM * meanM;

            double meanErrM = Math.abs(meanM - trueMean);
            double varErrM  = Math.abs(varM - trueVar);
            double timeMms  = (t3 - t2) / 1e6;

            System.out.printf("%d, %.6e, %.6e, %.3f, %.6e, %.6e, %.3f%n",
                    G, meanErrG, varErrG, timeGms,
                    meanErrM, varErrM, timeMms);
        }
    }

    public static void main(String[] args) {
        sweepWeibull();
    }
}
