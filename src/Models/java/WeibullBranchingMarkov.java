package Models.java;
import java.util.Arrays;
import java.util.Random;

public class WeibullBranchingMarkov {

    // Inverse CDF for Weibull(lambda=1, k)
    public static double invWeibull(double u, double k) {
        return Math.pow(-Math.log(1.0 - u), 1.0 / k);
    }

    // Granular estimator of probabilities for intervals [0,0.5), [0.5,1.5), [1.5,inf)
    // using G-point granular ICDF sampling of Weibull(lambda=1, k)
    public static double[] granularIntervalProbs(int G, double k) {
        int[] counts = new int[3];
        double invG = 1.0 / G;

        for (int i = 0; i < G; i++) {
            double u = (i + 0.5) * invG;
            double x = invWeibull(u, k);

            if (x < 0.5) counts[0]++;
            else if (x < 1.5) counts[1]++;
            else counts[2]++;
        }

        double[] probs = new double[3];
        probs[0] = counts[0] / (double) G;
        probs[1] = counts[1] / (double) G;
        probs[2] = counts[2] / (double) G;
        return probs;
    }

    // PRNG-based single trajectory of length T=10
    // State space: {0,1,2}, transitions determined by Weibull intervals
    public static int[] prngTrajectory(int T, Random rng) {
        int[] traj = new int[T + 1];
        int state = 0; // start in state 0
        traj[0] = state;

        for (int t = 1; t <= T; t++) {
            double k = 1.0 / t; // shape parameter depends on step
            double u = rng.nextDouble();
            double x = invWeibull(u, k);

            int next;
            if (x < 0.5) next = 0;
            else if (x < 1.5) next = 1;
            else next = 2;

            state = next;
            traj[t] = state;
        }
        return traj;
    }

    // Branching to depth T with state merging:
    // We track probability mass over states at each depth.
    public static double[] branchingDistribution(int T, int G) {
        double[] mass = {1.0, 0.0, 0.0}; // start fully in state 0

        for (int t = 1; t <= T; t++) {
            double k = 1.0 / t;
            double[] probs = granularIntervalProbs(G, k);

            double[] newMass = new double[3];
            // Transition probabilities are the same from any state:
            // merging states means we just redistribute total mass.
            for (int s = 0; s < 3; s++) {
                double m = mass[s];
                newMass[0] += m * probs[0];
                newMass[1] += m * probs[1];
                newMass[2] += m * probs[2];
            }
            mass = newMass;
        }
        return mass;
    }

    public static void main(String[] args) {
        int T = 100;
        int G = 10000;

        // PRNG trajectory example
        Random rng = new Random(12345);
        int[] traj = prngTrajectory(T, rng);
        System.out.println("PRNG trajectory (states over time): " + Arrays.toString(traj));

        // Branching with state merging using gRNG-derived probabilities
        double[] finalDist = branchingDistribution(T, G);
        System.out.println("gRNG branching final state distribution at depth 10: "
                + Arrays.toString(finalDist));
    }
}
