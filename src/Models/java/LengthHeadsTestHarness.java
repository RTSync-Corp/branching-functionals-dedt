package Models.java;
import java.io.File;
import java.io.IOException;
import java.util.*;
 

public class LengthHeadsTestHarness {
	public static final String folder = System.getProperty("user.dir") + File.separator;
	public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

    // ------------------------------------------------------------
    // Functional: returns 1 if all heads, else 0
    // ------------------------------------------------------------
 
       // ------------------------------------------------------------
    static class LengthHeadsFunctional implements FunctionalMapping {

        int N;

        LengthHeadsFunctional(int N) {
            this.N = N;
        }

        public String[] getInputNames() {
            String[] names = new String[N];
            for (int i = 0; i < N; i++) names[i] = "X" + (i+1);
            return names;
        }

        public String[] getOutputNames() {
            return new String[]{ "Length" };
        }

        public double[] compute(double[] fullInputs) {
        	 int count =0;
        	 double res = 0;
        	 for (int i = 0; i < N; i++) {
        		 double v = fullInputs[i];
        		 if (v == 1)count++;
        		 res = i;
        		 if (count>=5)break;
        		 }
              return new double[]{ res};       //length 
        }
    }
    static class headsGT5Predicate implements DeterminationPredicate {
    	double sum = 0; 
        public boolean isDetermined(double[] prefix, int depth) {
        	if (depth < 2)return false;
            for (double v : prefix) {
            	sum += v;
                if (sum >= 5.0) return true;    
            }
            return false;                    //continue
        }
    };
    // ------------------------------------------------------------
    // Prefix equivalence: same functional value (0 or 1)
    // ------------------------------------------------------------
    static class  lengthEquivalence implements PrefixEquivalence {
        public boolean equivalent(double[] p1, double[] p2) {
            return fval(p1) == fval(p2) && p1.length == p2.length;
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
         LengthHeadsFunctional f = new LengthHeadsFunctional(N);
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

 
         graph.setDeterminationPredicate(new headsGT5Predicate());

         // Prefix equivalence: same functional value (0 or 1)
         graph.setPrefixEquivalence(new lengthEquivalence());

         graph.enablePruning(prune);
         graph.enablePrefixMerge(merge);

         // Run ParaDEVS
         graph.runWithLogging(f);

         // Extract distribution
         double[] dist = new double[1];   //mean num heads
         double[] outs = graph.displayOutputDistribution("Length");
         double[] probs = graph.displayOutputProbability("Length");


         for (int i = 0; i < outs.length; i++) { 
             dist[0] += probs[i]* outs[i];;
         }
      return  dist[0] ;
     }
      // ------------------------------------------------------------
    // Exact distribution
    // ------------------------------------------------------------
 
    static double exactDistNumHeads(int N,double probOfHeads) {
        return  5/probOfHeads;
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
         boolean enableMerge =       true;
        double probOfHeads = 1;
        int N = 20 ;//10  // N*probOfHeads >> 5
        int repeats = 1;//200;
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

 
