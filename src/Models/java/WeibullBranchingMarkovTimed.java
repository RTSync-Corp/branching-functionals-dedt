package Models.java;
import java.util.Arrays;
import java.util.Random;

public class WeibullBranchingMarkovTimed {

    // ------------------------------------------------------------
    // Inverse CDF for Weibull(lambda=1, k)
    // ------------------------------------------------------------
    public static double invWeibull(double u, double k) {
        return Math.pow(-Math.log(1.0 - u), 1.0 / k);
    }

    // ------------------------------------------------------------
    // Granular estimator of probabilities for intervals:
    // [0,0.5), [0.5,1.0), [1.0,inf)
    // using G-point granular ICDF sampling of Weibull(lambda=1, k=T)
    // ------------------------------------------------------------
    public static double[] granularIntervalProbs(int G, double k) {
        int[] counts = new int[3];
        double invG = 1.0 / G;

        for (int i = 0; i < G; i++) {
            double u = (i + 0.5) * invG;
            double x = invWeibull(u, k);

            if (x < 0.5) counts[0]++;
            else if (x < 1.0) counts[1]++;
            else counts[2]++;
        }

        return new double[]{
            counts[0] / (double) G,
            counts[1] / (double) G,
            counts[2] / (double) G
        };
    }

    // ------------------------------------------------------------
    // PRNG-based single trajectory of length T
    // ------------------------------------------------------------
    public static int[] prngTrajectory(int T, Random rng) {
        int[] traj = new int[T + 1];
        int state = 0; // start in state 0
        traj[0] = state;

        for (int t = 1; t <= T; t++) {
            double k = t; // <-- k = T (the step number)
            double u = rng.nextDouble();
            double x = invWeibull(u, k);

            int next;
            if (x < 0.5) next = 0;
            else if (x < 1.0) next = 1;
            else next = 2;

            state = next;
            traj[t] = state;
        }
        return traj;
    }

    // ------------------------------------------------------------
    // Branching to depth T with state merging:
    // Track probability mass over states at each depth.
    // ------------------------------------------------------------
    public static double[] branchingDistribution(int T, int G) {
        double[] mass = {1.0, 0.0, 0.0}; // start fully in state 0

        for (int t = 1; t <= T; t++) {
            double k = t; // <-- k = T
            double[] probs = granularIntervalProbs(G, k);

            double[] newMass = new double[3];

            // Transition probabilities identical for all states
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

    // ------------------------------------------------------------
    // Main: timing + outputs
    // ------------------------------------------------------------
    public static void main(String[] args) {
        int T = 10;
        int[] Gvalues = {100, 200, 500, 1000, 2000};
        for (int G : Gvalues) {
         System.out.println("G : "+G);
         int N = G*G;
        // ---------------- gRNG branching with merging ----------------
        long t2 = System.nanoTime();
        double[] finalDist = branchingDistribution(T, G);
        long t3 = System.nanoTime();
        double timeGRNGms = (t3 - t2) / 1e6;

        System.out.println("\ngRNG branching final distribution at depth 10:");
        System.out.println(Arrays.toString(finalDist));
        System.out.println("gRNG branching time (ms): " + timeGRNGms);
        
        // ---------------- PRNG trajectory ----------------
        int[] traj = new int[T];
        int[] counts = new int[3];
        long t0 = System.nanoTime();
        Random rng = new Random(12345);
        for (int i=0;i<N;i++) {
        int state = 0; // start in state 0
        traj = prngTrajectory(T, rng);
        state = traj[T];
        counts[state]++; // record final state at depth 10
        }
        long t1 = System.nanoTime();

        double timePRNGms = (t1 - t0) / 1e6;


        double[] dist = new double[3];
        dist[0] = counts[0] / (double) N;
        dist[1] = counts[1] / (double) N;
        dist[2] = counts[2] / (double) N;

        System.out.println("PRNG Monte Carlo distribution at depth 10:");
        System.out.println("  State 0: " + dist[0]);
        System.out.println("  State 1: " + dist[1]);
        System.out.println("  State 2: " + dist[2]);
        System.out.println("PRNG Monte Carlo time (ms): " + timePRNGms);
        }

    }
}
