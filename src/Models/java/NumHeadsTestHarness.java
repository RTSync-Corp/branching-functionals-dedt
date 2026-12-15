package Models.java;
import java.io.File;
import java.io.IOException;
import java.util.*;
 

public class NumHeadsTestHarness {
	public static final String folder = System.getProperty("user.dir") + File.separator;
	public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

    // ------------------------------------------------------------
    // Functional: returns 1 if all heads, else 0
    // ------------------------------------------------------------
 
       // ------------------------------------------------------------
    static class NumberOfHeadsFunctional implements FunctionalMapping {

        int N;

        NumberOfHeadsFunctional(int N) {
            this.N = N;
        }

        public String[] getInputNames() {
            String[] names = new String[N];
            for (int i = 0; i < N; i++) names[i] = "X" + (i+1);
            return names;
        }

        public String[] getOutputNames() {
            return new String[]{ "NumHeads" };
        }

        public double[] compute(double[] fullInputs) {
        	double sum = 0; // start with 1 for a branch
            for (double v : fullInputs) {
                   sum +=v;
            }
            return new double[]{ sum };       //number 
        }
    }
    static class headsPredicate implements DeterminationPredicate {
        public boolean isDetermined(double[] prefix, int depth) {
            return false;                    //continue
        }
    };
    // ------------------------------------------------------------
    // Prefix equivalence: same functional value (0 or 1)
    // ------------------------------------------------------------
    static class  numHeadsEquivalence implements PrefixEquivalence {
        public boolean equivalent(double[] p1, double[] p2) {
            return fval(p1) == fval(p2);
        }
        int fval(double[] p) {
        	int sum = 0;
            for (double v : p) {
              sum += v;   
            }
            return sum;                   
        }
    };
     
    
    // ------------------------------------------------------------
    // ------------------------------------------------------------
    // ParaDEVS exact computation
    // ------------------------------------------------------------
    static double paraDevsExact(int N,double probOfHeads,boolean prune,boolean merge) {
     	 ComputationGraph graph = new ComputationGraph();
         NumberOfHeadsFunctional f = new NumberOfHeadsFunctional(N);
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
         graph.setDeterminationPredicate(new headsPredicate());

         // Prefix equivalence: same functional value (0 or 1)
         graph.setPrefixEquivalence(new numHeadsEquivalence());

         graph.enablePruning(prune);
         graph.enablePrefixMerge(merge);

         // Run ParaDEVS
        double mean = graph.runWithLogging(f);

         // Extract distribution
         double[] dist = new double[1];   //mean num heads
         double[] outs = graph.displayOutputDistribution("NumHeads");
         double[] probs = graph.displayOutputProbability("NumHeads");
//
//      
         double sum = 0;
         for (int i = 0; i < outs.length; i++) { 
            sum += probs[i];
         }
         for (int i = 0; i < outs.length; i++) { 
             dist[0] += probs[i]* outs[i];;
         }
   //   return  dist[0] ;
         return   mean;
     }
      // ------------------------------------------------------------
    // Exact distribution
    // ------------------------------------------------------------
 
    static double exactDistNumHeads(int N,double probOfHeads) {
        return  N*probOfHeads;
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
         boolean enablePruning =       !true;
         boolean enableMerge =       !true;
        double probOfHeads =   0.6;
        int N = 10   ;//10    
        int repeats =1;//200;
        int runsPerRepeat = 1;//100;
        int M = 1000; //1_000_000; // MC/QMC sample size

 
        double exact = exactDistNumHeads(N,probOfHeads);
////////////////////////////////////////////////////////////////////
        double  paraTime = 0;
        double  paraErr = 0;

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
 
 
 
        }
}
//////////////////////////////////

 
