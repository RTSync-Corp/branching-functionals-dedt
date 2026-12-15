package Models.java;

public class StoppingTimeComputationGraph {

    /**
     * Compute the exact distribution of the stopping time T:
     * number of tosses required to accumulate M heads,
     * with per-toss P(Head) = p, truncated at max depth N.
     *
     * Returns an array dist[k] = P(T = k), for k = 1..N.
     */
    public static double[] computeStoppingTimeDistribution(int N, int M, double p) {

        double q = 1.0 - p;

        // dp[stage][heads] = probability of being at given stage with given head count
        double[][] dp = new double[N + 1][M + 1];

        // initial state: 0 tosses, 0 heads
        dp[0][0] = 1.0;

        // result distribution
        double[] dist = new double[N + 1]; // dist[k] = P(T = k)

        for (int stage = 0; stage < N; stage++) {
            for (int h = 0; h <= M; h++) {

                double prob = dp[stage][h];
                if (prob == 0.0) continue;

                // If already reached M heads, stopping time is determined at this stage
                if (h >= M) {
                    dist[stage] += prob;
                    continue;
                }

                // Otherwise, extend by one toss
                int nextStage = stage + 1;

                // Head
                int hHead = h + 1;
                if (hHead >= M) {
                    // stopping time is nextStage
                    dist[nextStage] += prob * p;
                } else {
                    dp[nextStage][hHead] += prob * p;
                }

                // Tail
                dp[nextStage][h] += prob * q;
            }
        }

        // Any remaining mass with h < M at stage N corresponds to truncation at N
        double remaining = 0.0;
        for (int h = 0; h < M; h++) {
            remaining += dp[N][h];
        }
        dist[N] += remaining;

        return dist;
    }

    /**
     * Compute the exact mean stopping time E[T] from the distribution.
     */
    public static double meanStoppingTime(int N, int M, double p) {
        double[] dist = computeStoppingTimeDistribution(N, M, p);
        double mean = 0.0;
        for (int k = 1; k <= N; k++) {
            mean += k * dist[k];
        }
        return mean;
    }
}
