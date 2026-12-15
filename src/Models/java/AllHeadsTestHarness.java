package Models.java;
import java.io.File;
import java.io.IOException;
import java.util.*;
 

public class AllHeadsTestHarness {
	public static final String folder = System.getProperty("user.dir") + File.separator;
	public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

    // ------------------------------------------------------------
    // Functional: returns 1 if all heads, else 0
    // ------------------------------------------------------------
    static class AllHeadsFunctional implements FunctionalMapping {

        int N;

        AllHeadsFunctional(int N) {
            this.N = N;
        }

        public String[] getInputNames() {
            String[] names = new String[N];
            for (int i = 0; i < N; i++) names[i] = "X" + (i+1);
            return names;
        }

        public String[] getOutputNames() {
            return new String[]{ "AllHeads" };
        }

        public double[] compute(double[] fullInputs) {
        	double sum = 1; // start with 1 for a branch
            for (double v : fullInputs) {
                if (v == 0.0)break;
                else sum +=1;
            }
            return new double[]{ sum };       //length of all heads
        }
    }
    // ------------------------------------------------------------
  
    // ------------------------------------------------------------
    // Determination predicate: determined as soon as a tail appears
    // ------------------------------------------------------------
    static class allHeadsPredicate implements DeterminationPredicate {
        public boolean isDetermined(double[] prefix, int depth) {
            for (double v : prefix) {
                if (v == 0.0) return true;   // tail ? functional determined (0)
            }
            return false;                    // still possible to be all heads
        }
    };

    // ------------------------------------------------------------
    // Prefix equivalence: same functional value (0 or 1)
    // ------------------------------------------------------------
    static class  allHeadsEquivalence implements PrefixEquivalence {
        public boolean equivalent(double[] p1, double[] p2) {
            return fval(p1) == fval(p2);
        }
        int fval(double[] p) {
            for (double v : p) {
                if (v == 0.0) return 0;   // tail seen ? functional value 0
            }
            return 1;                    // all heads so far
        }
    };
    // Functional: returns 1 if all heads, else 0
    
    
      
    // ------------------------------------------------------------
    // ------------------------------------------------------------
    // ParaDEVS exact computation
    // ------------------------------------------------------------
    static double paraDevsExact(int N,double probOfHeads,boolean prune,boolean merge) {
 
        ComputationGraph graph = new ComputationGraph();
        AllHeadsFunctional f = new AllHeadsFunctional(N);
        graph.setFunctional(f);

        // Load discrete variables X1..XN
        Map<String, DiscreteVariable> vars = new LinkedHashMap<>();
        for (int i = 0; i < N; i++) {
            vars.put("X" + (i+1),
                     new DiscreteVariable("X" + (i+1),
                                          new double[]{0,1},     // tail, head
                                          new double[]{1-probOfHeads,probOfHeads}));
        }
        graph.loadDiscreteVariables(vars);

        // Determination predicate: tail ? determined
        graph.setDeterminationPredicate(new allHeadsPredicate());

        // Prefix equivalence: same functional value (0 or 1)
        graph.setPrefixEquivalence(new allHeadsEquivalence());

        graph.enablePruning(prune);
        graph.enablePrefixMerge(merge);

        // Run ParaDEVS
        graph.runWithLogging(f);

        // Extract distribution
        double[] dist = new double[1];   //mean length
        double[] outs = graph.displayOutputDistribution("AllHeads");
        double[] probs = graph.displayOutputProbability("AllHeads");
//
//
        for (int i = 0; i < outs.length; i++) { 
            dist[0] += probs[i]* outs[i];;
        }
//     return  dist[0] ;
        return graph.mean;
    }
 
     
    // ------------------------------------------------------------
    // Monte Carlo estimator
    // ------------------------------------------------------------
    static double mcEstimate(int N, int M,double probOfHeads) {
        Random rng = new Random();
        double sum = 0.0;

        for (int i = 0; i < M; i++) {
            int k = 0;
            // generate a run of heads up to N
            while (k < N ) {
            	if (rng.nextDouble()>1-probOfHeads) {
                k++;
            	}
                else break;
            }
            sum += k;
  //System.out.println(sum);
        }
//System.out.println("mean "+sum/M);
        return sum / M;   // estimated mean run length
    }


    // ------------------------------------------------------------
    // Quasi-Monte Carlo estimator (simple low-discrepancy)
    // ------------------------------------------------------------
    static double[] qmcEstimateAllHeads(int N, int M) {
        double[] counts = new double[2];

        ScrambledSobol sobol = new ScrambledSobol(N);

        for (int i = 0; i < M; i++) {
            double[] u = sobol.next();
            boolean allHeads = true;

            // Same per-toss test as MC
            for (int k = 0; k < N; k++) {
                boolean head = (u[k] < 0.5);
                if (!head) {
                    allHeads = false;
                    break;        // terminate as soon as a tail appears
                }
            }

            counts[allHeads ? 1 : 0] += 1.0;
        }

        counts[0] /= M;
        counts[1] /= M;
        return counts;
    }


    // ------------------------------------------------------------
    // Exact distribution
    // ------------------------------------------------------------
    static double exactDistAllHeads(int N,double probOfHeads) {
       return 1/(1-probOfHeads);
    }
 
    // ------------------------------------------------------------
    // Relative error
    // ------------------------------------------------------------
    static double relErr(double est, double exact) {
        return Math.abs((est-exact)/exact);
    }

    // ------------------------------------------------------------
    // Main comparison harness
    // ------------------------------------------------------------
    public static void main(String[] args) throws IOException {
         boolean enablePruning =      true;
         boolean enableMerge =      true;
        double probOfHeads = .05;
        int N =  10000;//10 
        int repeats = 1;//200;
        int runsPerRepeat = 1;//100;
        int M = 10000; //1_000_000; // MC/QMC sample size

    double exact = exactDistAllHeads(N,probOfHeads);
   

        double mcTime = 0, qmcTime = 0, paraTime = 0;
        double mcErr = 0, qmcErr = 0, paraErr = 0;

        for (int r = 0; r < repeats; r++) {
             // ParaDEVS
          long  t0 = System.nanoTime();
            for (int i = 0; i < runsPerRepeat; i++) {
                double est = paraDevsExact(N,probOfHeads,enablePruning,enableMerge);
                paraErr += relErr(est, exact);
            }
           long t1 = System.nanoTime();
            paraTime += (t1 - t0);
        }
        paraErr /= (repeats * runsPerRepeat);
//        System.out.println("\n=== All-Heads Comparison Results (N=" + N + ") ===");
//  
        System.out.println("Para: time=" + paraTime/1e9 + "s  avgRelErr=" + paraErr);
    //    System.out.println( paraTime/1e9 +","+N);
 
        //    
//        // QMC
       long t0 = System.nanoTime();
        for (int i = 0; i < runsPerRepeat; i++) {
            double[] est = qmcEstimateAllHeads(N, M);
            qmcErr += relErr(est[0], exact);
        }
       long t1 = System.nanoTime();
       qmcErr /= (repeats * runsPerRepeat);
       
        qmcTime += (t1 - t0);
        System.out.println("QMC:  time=" + qmcTime/1e9 + "s  avgRelErr=" + qmcErr);
        
//            // MC
       //    Long
           t0 = System.nanoTime();
            for (int i = 0; i < runsPerRepeat; i++) {
                double est = mcEstimate(N, M,probOfHeads);
                mcErr += relErr(est, exact);
            }
        //  Long 
          t1 = System.nanoTime();
            mcTime += (t1 - t0);

       
        
        mcErr /= (repeats * runsPerRepeat);

        
        System.out.println("MC:   time=" + mcTime/1e9 + "s  avgRelErr=" + mcErr);
       
 //    }
 
        }
}
//////////////////////////////////
class SobolSequence {
    private final int dim;
    private long count = 0;
    private final int[] direction;

    SobolSequence(int dim) {
        this.dim = dim;
        this.direction = new int[dim];
        for (int i = 0; i < dim; i++) {
            direction[i] = 1 << (31 - i);  // simple direction numbers
        }
    }

    public double[] next() {
        double[] u = new double[dim];
        long c = ++count;
        int gray = (int)(c ^ (c >> 1));
        for (int d = 0; d < dim; d++) {
            int v = gray & direction[d];
            u[d] = (v & 0x7FFFFFFF) / (double)(1L << 31);
        }
        return u;
    }
}
class ScrambledSobol {
    private final int dim;
    private long count = 0;
    private final int[][] direction;   // direction numbers
    private final int[] scramble;      // fixed XOR masks per dimension

    ScrambledSobol(int dim) {
        this.dim = dim;
        this.direction = new int[dim][32];
        this.scramble = new int[dim];

        // Simple direction numbers (placeholder; can be replaced with proper table)
        for (int d = 0; d < dim; d++) {
            for (int k = 0; k < 32; k++) {
                direction[d][k] = 1 << (31 - k);
            }
        }

        // Fixed deterministic scramble masks (no Random)
        for (int d = 0; d < dim; d++) {
            scramble[d] = 0x9E3779B9 ^ (d * 0x7F4A7C15);  // e.g. golden ratio-based
        }
    }

    public double[] next() {
        double[] u = new double[dim];
        long c = ++count;
        int gray = (int)(c ^ (c >> 1));

        for (int d = 0; d < dim; d++) {
            int v = 0;
            int g = gray;
            for (int k = 0; k < 32; k++) {
                if ((g & 1) != 0) {
                    v ^= direction[d][k];
                }
                g >>= 1;
            }
            v ^= scramble[d];  // deterministic XOR scrambling
            u[d] = (v & 0x7FFFFFFF) / (double)(1L << 31);
        }
        return u;
    }
}
