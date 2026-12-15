
package Models.java;

import java.util.*;

import Models.java.MeanMHeadsTestHarness.MHeadsEquivalence;
import Models.java.MeanMHeadsTestHarness.MeanTossesToMHeadsFunctional;
 

@FunctionalInterface
interface DeterminationPredicate {
    boolean isDetermined(double[] prefix, int depth);
}

@FunctionalInterface
interface PrefixEquivalence {
    boolean equivalent(double[] p1, double[] p2);
}

class PNode {
    int stage;
    double prob;
    double[] prefix;
    double[] output;

    PNode(int stage, double prob, double[] prefix, double[] output) {
        this.stage = stage;
        this.prob = prob;
        this.prefix = prefix;
        this.output = output;
    }
    PNode(int stage, double prob, double[] prefix) {
        this.stage = stage;
        this.prob = prob;
        this.prefix = prefix;
        this.output = prefix.clone();
    }
}

class NodeView {
    public final int stage;
    public final double prob;
    public final double[] prefix;
    public final double[] output;

    NodeView(PNode n) {
        this.stage = n.stage;
        this.prob = n.prob;
        this.prefix = n.prefix;
        this.output = n.output;
    }
}

interface StageObserver {
    void stageAdvanced(int stage, List<NodeView> front);
}

public class ComputationGraph {

    private StageObserver observer = null;

    protected DeterminationPredicate determinationPredicate = null;
    protected PrefixEquivalence prefixEquivalence = null;

    private FunctionalMapping functional;

    protected String[] varNames;
    protected double[][] varValues;
    protected double[][] varProbs;
    protected int numVariables;

    protected final Map<String, Double> mergedOutputs = new LinkedHashMap<>();


    protected boolean pruningEnabled;// = true;
    protected boolean prefixMergingEnabled;// = true; 

    protected double mean = 0;
    // ------------------------------------------------------------
    // Configuration
    // ------------------------------------------------------------
    public void setStageObserver(StageObserver obs) {
      //  this.observer = obs;
    }

    public void setDeterminationPredicate(DeterminationPredicate predicate) {
        this.determinationPredicate = predicate;
    }

    public void setFunctional(FunctionalMapping f) {
        this.functional = f;
    }

    public void enablePruning(boolean flag) {
        this.pruningEnabled = flag;
    }

    public void enablePrefixMerge(boolean flag) {
        this.prefixMergingEnabled = flag;
    }

    public void setPrefixEquivalence(PrefixEquivalence eq) {
        this.prefixEquivalence = eq;
    }

    // ------------------------------------------------------------
    // Load discrete variables in functional-defined order
    // ------------------------------------------------------------
    public void loadDiscreteVariables(Map<String, DiscreteVariable> map) {

        if (functional == null) {
            throw new RuntimeException("FunctionalMapping must be set before loading variables.");
        }

        String[] expectedNames = functional.getInputNames();
        int M = expectedNames.length;

        this.varNames = new String[M];
        this.varValues = new double[M][];
        this.varProbs = new double[M][];
        this.numVariables = M;

        for (int i = 0; i < M; i++) {
            String name = expectedNames[i];
            DiscreteVariable dv = map.get(name);
            if (dv == null) {
                throw new RuntimeException("Missing input variable: " + name);
            }
            varNames[i] = dv.name;
            varValues[i] = dv.values;
            varProbs[i] = dv.probs;
        }
    }

    // ------------------------------------------------------------
    // Final merging
    // ------------------------------------------------------------
    void mergeFinal(double[] outputs, double prob) {
        String key = tupleKey(outputs);
        mergedOutputs.put(key, prob);
    }

    protected void clearMerged() {
        mergedOutputs.clear();
    }

    // ------------------------------------------------------------
    // Tuple key
    // ------------------------------------------------------------
    protected String tupleKey(double[] outputs) {
        StringBuilder sb = new StringBuilder();
        for (double d : outputs) {
            sb.append(String.format("%.6f", d)).append("|");
        }
        return sb.toString();
    }
 
    // ------------------------------------------------------------
    // Generic non-pipeline runner with logging
    // ------------------------------------------------------------
    protected double runWithLogging(FunctionalMapping fm) {

        clearMerged();

        int M = numVariables;

        // Stage 1(stage = depth = index of X)
        List<PNode> currentFront = new ArrayList<>();

        double[] x1Values = varValues[0];
        double[] p1Values = varProbs[0];

        for (int i = 0; i < x1Values.length; i++) {

            double x1 = x1Values[i];
            double p1 = p1Values[i];

            double[] prefix = new double[]{ x1 };

            if (isPruned(prefix, 1)) {
                double[] fullInputs = completeInputs(prefix, M, varValues);
                double[] out = fm.compute(fullInputs);
          mergeFinal(out, p1);
                mean += out[0]*p1;
                continue;
            }

            PNode node = new PNode(1, p1, prefix, prefix.clone());
            currentFront.add(node);
        }

        if (prefixMergingEnabled && prefixEquivalence != null) {
            currentFront = mergeByPrefix(currentFront, 1);
        }

        if (observer != null)
            observer.stageAdvanced(1, viewOf(currentFront));
        
     // Depth 2..M
        for (int depth = 2; depth <= M; depth++) {

            List<PNode> newFront = new ArrayList<>();

            double[] xiValues = varValues[depth - 1];
            double[] piValues = varProbs[depth - 1];

            for (PNode node : currentFront) {

                if (isPruned(node.prefix, node.stage)) {
                    double[] fullInputs = completeInputs(node.prefix, M, varValues);
                    double[] out = fm.compute(fullInputs);
               mergeFinal(out, node.prob);
                    mean += out[0]*node.prob;
                    continue;
                }

                for (int k = 0; k < xiValues.length; k++) {

                    double xi = xiValues[k];
                    double pi = piValues[k];

                    double[] newPrefix = Arrays.copyOf(node.prefix, depth);
                    newPrefix[depth - 1] = xi;

                    double newProb = node.prob * pi;

                    PNode child = new PNode(depth, newProb, newPrefix, newPrefix.clone());

                    
                    if (prefixMergingEnabled) {
                    	 if (prefixEquivalence != null) {
                        newFront = mergeChildIntoNewFront(child, newFront, depth);
                    } else {
                    	newFront.add(child); 
                  }
                }
                    else newFront.add(child); 
            }
            }
        
            currentFront = newFront;
      
            if (observer != null)
                observer.stageAdvanced(depth, viewOf(currentFront));
        }
        // Final merging
        for (PNode node : currentFront) {
 //     System.out.println(node.prefix.toString()+" "+node.prob);
            double[] out = fm.compute(node.prefix);
            mergeFinal(out, node.prob);
            mean += out[0] * node.prob;
        }
 

//     
    return mean;
    }
    /**
     * Merge a child into a newFront list by producing a NEW list.
     * This avoids concurrent modification and ensures correctness.
     */
    private ArrayList<PNode> mergeChildIntoNewFront(PNode child,
                                                    List<PNode> current,
                                                    int depth) {

        ArrayList<PNode> copyFront = new ArrayList<>();

        boolean merged = false;

        for (PNode rep : current) {

            if (prefixEquivalence.equivalent(rep.prefix, child.prefix)) {

                // merge child into representative
                double newProb = rep.prob + child.prob;

                PNode newRep = new PNode(
                        depth,
                        newProb,
                        rep.prefix.clone(),
                        rep.output.clone()
                );

                copyFront.add(newRep);
                merged = true;

            } else {
                // keep existing representative
                copyFront.add(new PNode(
                        rep.stage,
                        rep.prob,
                        rep.prefix.clone(),
                        rep.output.clone()
                ));
            }
        }

        if (!merged) {
            // child becomes a new representative
            copyFront.add(new PNode(
                    child.stage,
                    child.prob,
                    child.prefix.clone(),
                    child.output.clone()
            ));
        }

        return copyFront;
    }
    // ------------------------------------------------------------
    // Pipeline runner with logging
    // ------------------------------------------------------------
//    protected void runWithLogging(PipelineFunctionalMapping pipeline) {
//
//        clearMerged();
//
//        int numStages = pipeline.getNumStages();
//
//        // Stage 1
//        List<PNode> currentFront = new ArrayList<>();
//
//        double[] x1Values = varValues[0];
//        double[] p1Values = varProbs[0];
//        StageFunctional f1 = pipeline.getStage(0);
//        double[] initialOutput = new double[0];
//
//        for (int i = 0; i < x1Values.length; i++) {
//
//            double x1 = x1Values[i];
//            double p1 = p1Values[i];
//
//            double[] y1 = f1.computeStage(initialOutput, x1);
//            double[] prefix = new double[]{ x1 };
//
//            if (isPruned(prefix, 1)) {
//                double[] fullInputs = completeInputs(prefix, numStages, varValues);
//                double[] finalOut = pipeline.compute(fullInputs);
//                mergeFinal(finalOut, p1);
//                continue;
//            }
//
//            PNode node = new PNode(1, p1, prefix, y1);
//            currentFront.add(node);
//        }
//
//        if (prefixMergingEnabled && prefixEquivalence != null) {
//            currentFront = mergeByPrefix(currentFront, 1);
//        }
//
//        if (observer != null)
//            observer.stageAdvanced(1, viewOf(currentFront));
//
//        // Stages 2..N
//        for (int stage = 2; stage <= numStages; stage++) {
//
//            List<PNode> nextFront = new ArrayList<>();
//            StageFunctional fi = pipeline.getStage(stage - 1);
//
//            double[] xiValues = varValues[stage - 1];
//            double[] piValues = varProbs[stage - 1];
//
//            for (PNode node : currentFront) {
//
//                if (isPruned(node.prefix, node.stage)) {
//                    double[] fullInputs = completeInputs(node.prefix, numStages, varValues);
//                    double[] finalOut = pipeline.compute(fullInputs);
//                    mergeFinal(finalOut, node.prob);
//                    continue;
//                }
//
//                for (int k = 0; k < xiValues.length; k++) {
//
//                    double xi = xiValues[k];
//                    double pi = piValues[k];
//
//                    double[] newPrefix = Arrays.copyOf(node.prefix, stage);
//                    newPrefix[stage - 1] = xi;
//
//                    double newProb = node.prob * pi;
//
//                    double[] yiNext = fi.computeStage(node.output, xi);
//
//                    PNode child = new PNode(stage, newProb, newPrefix, yiNext);
//                    nextFront.add(child);
//                }
//            }
//            prefixMergingEnabled =false;
//            if (prefixMergingEnabled && prefixEquivalence != null) {
//                currentFront = mergeByPrefix(nextFront, stage);
//            } else {
//                currentFront = nextFront;
//            }
//
//            if (observer != null)
//                observer.stageAdvanced(stage, viewOf(currentFront));
//        }
//
//        // Final merging
//        for (PNode node : currentFront) {
//            mergeFinal(node.output, node.prob);
//        }
//    }

    // ------------------------------------------------------------
    // Prefix-based merging
    // ------------------------------------------------------------
    protected List<PNode> mergeByPrefix(List<PNode> nodes, int stage) {

//        System.out.println("\n=== PREFIX MERGE GROUPS AT STAGE " + stage + " ===");

        List<PNode> merged = new ArrayList<>();
        boolean[] used = new boolean[nodes.size()];

        for (int i = 0; i < nodes.size(); i++) {

            if (used[i]) continue;

            PNode base = nodes.get(i);
            List<PNode> group = new ArrayList<>();
            group.add(base);
            used[i] = true;

            for (int j = i + 1; j < nodes.size(); j++) {
                if (used[j]) continue;

                PNode other = nodes.get(j);

                if (prefixEquivalence != null &&
                    prefixEquivalence.equivalent(base.prefix, other.prefix)) {

                    group.add(other);
                    used[j] = true;
                }
            }

//            System.out.println("Group:");
//            for (PNode n : group) {
//                System.out.println("  prefix=" + Arrays.toString(n.prefix) +
//                                   "  prob=" + n.prob);
//            }

            PNode rep = group.get(0);
            double totalProb = 0.0;

            for (PNode n : group) {
                totalProb += n.prob;
            }

            rep.prob = totalProb;
            merged.add(rep);
        }

        return merged;
    }

    // ------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------
    protected boolean isPruned(double[] prefix, int depth) {
        return pruningEnabled &&
               determinationPredicate != null &&
               determinationPredicate.isDetermined(prefix, depth);
    }

    protected double[] completeInputs(double[] prefix,
                                      int numStages,
                                      double[][] varValues) {
        double[] fullInputs = new double[numStages];
        System.arraycopy(prefix, 0, fullInputs, 0, prefix.length);
        for (int i = prefix.length; i < numStages; i++) {
            fullInputs[i] = varValues[i][0];
        }
        return fullInputs;
    }

    protected List<NodeView> viewOf(List<PNode> nodes) {
        List<NodeView> out = new ArrayList<>();
        for (PNode n : nodes) {
            out.add(new NodeView(n));
        }
        return out;
    }

    // ------------------------------------------------------------
    // Output distributions and statistics
    // ------------------------------------------------------------
    public Map<String, double[]> getOutputDistributions() {

        Map<String, double[]> result = new LinkedHashMap<>();

        String[] outNames = functional.getOutputNames();
        int m = outNames.length;

        double[][] perVar = new double[m][mergedOutputs.size()];

        int idx = 0;
        for (String key : mergedOutputs.keySet()) {
            String[] toks = key.split("\\|");
            for (int j = 0; j < m; j++) {
                perVar[j][idx] = Double.parseDouble(toks[j]);
            }
            idx++;
        }

        for (int j = 0; j < m; j++) {
            result.put(outNames[j], perVar[j]);
        }

        return result;
    }

    public Map<String, double[]> getOutputProbabilities() {

        Map<String, double[]> result = new LinkedHashMap<>();

        String[] outNames = functional.getOutputNames();
        int m = outNames.length;

        double[] probs = new double[mergedOutputs.size()];
        int idx = 0;
        for (double p : mergedOutputs.values()) {
            probs[idx++] = p;
        }

        for (String name : outNames) {
            result.put(name, probs);
        }

        return result;
    }

    public double[] displayOutputDistribution(String varname) {

        double[] result = new double[mergedOutputs.size()];

        String[] outNames = functional.getOutputNames();
        int m = outNames.length;

        double[][] perVar = new double[m][mergedOutputs.size()];

        int idx = 0;
        for (String key : mergedOutputs.keySet()) {
            String[] toks = key.split("\\|");
            for (int j = 0; j < m; j++) {
                if (!outNames[j].equals(varname))
                    continue;
                perVar[j][idx] = Double.parseDouble(toks[j]);
                result[idx] = Double.parseDouble(toks[j]);
            }
            idx++;
        }

        return result;
    }

    public double[] displayOutputProbability(String name) {

        double[] result = new double[mergedOutputs.size()];

        String[] outNames = functional.getOutputNames();
        int m = outNames.length;

        double[] probs = new double[mergedOutputs.size()];
        int idx = 0;
        for (double p : mergedOutputs.values()) {
            probs[idx++] = p;
        }

        for (String nm : outNames) {
            if (!nm.equals(name))
                continue;
            result = probs;
        }

        return result;
    }

    public String displayOutputDistributions() {
        String res = "";
        for (String s : functional.getOutputNames()) {
            res += "\nOutput Variable: " + s + ": ";
            for (double d : displayOutputDistribution(s)) {
                res += d + ",";
            }
            res += "\n";
            for (double d : displayOutputProbability(s)) {
                res += d + ",";
            }
        }
        return res;
    }

    public double mean(String var) {
        double m = 0.0;
        double[] dd = displayOutputDistribution(var);
        for (int t = 0; t < dd.length; t++) {
            double v = dd[t];
            double p = displayOutputProbability(var)[t];
            m += v * p;
        }
        return m;
    }

    public double std(String var, double mean) {
        double sq = 0.0;
        for (int t = 0; t < displayOutputDistribution(var).length; t++) {
            double v = displayOutputDistribution(var)[t];
            double diff = v - mean;
            double p = displayOutputProbability(var)[t];
            sq += diff * diff * p;
        }
        return Math.sqrt(sq);
    }

    public String displayMeanStd(String var) {
        String s = "";
        double d = mean(var);
        s += "Mean " + d;
        s += ", Std " + std(var, d);
        return s;
    }

    public String displayMeanStd() {
        String[] vars = this.functional.getOutputNames();
        String s = "";
        for (String v : vars) {
            s += " " + v + ": " + displayMeanStd(v);
        }
        return s;
    }
    
    // Utility: compare lists
    static boolean same(List<PNode> a, List<PNode> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            PNode x = a.get(i);
            PNode y = b.get(i);
            if (x.prob != y.prob) return false;
            if (!Arrays.equals(x.prefix, y.prefix)) return false;
        }
        return true;
    }
    // Equivalence: same length, same number of heads
    static PrefixEquivalence eq = (p1, p2) -> {
        if (p1.length != p2.length) return false;
        int h1 = 0, h2 = 0;
        for (double v : p1) if (v == 1.0) h1++;
        for (double v : p2) if (v == 1.0) h2++;
        return h1 == h2;
    };

//    public static void main(String[] args) {
//        ComputationGraph graph = new ComputationGraph();
//        MeanTossesToMHeadsFunctional f = new MeanTossesToMHeadsFunctional(5, 2);
//        graph.setFunctional(f);
//        graph.setPrefixEquivalence(new MHeadsEquivalence());
//        int depth = 3;
//
//        // Test 1: merging into empty list
//        {
//            List<PNode> current = new ArrayList<>();
//            PNode child = new PNode(depth, 0.5, new double[]{1,0,1});
//
//            List<PNode> out = graph.mergeChildIntoNewFront(child, current, depth);
//
//            List<PNode> expected = Arrays.asList(
//                    new PNode(depth, 0.5, new double[]{1,0,1})
//            );
//
//            System.out.println("Test 1: " + (same(out, expected) ? "PASS" : "FAIL"));
//            System.out.println(out);
//        }
//
//        // Test 2: merge with equivalent prefix
//        {
//            List<PNode> current = Arrays.asList(
//                    new PNode(depth, 0.3, new double[]{1,0,1})
//            );
//
//            PNode child = new PNode(depth, 0.4, new double[]{0,1,1}); // same heads=2
//
//            List<PNode> out = graph.mergeChildIntoNewFront(child, current, depth);
//
//            List<PNode> expected = Arrays.asList(
//                    new PNode(depth, 0.7, new double[]{1,0,1})
//            );
//
//            System.out.println("Test 2: " + (same(out, expected) ? "PASS" : "FAIL"));
//            System.out.println(out);
//        }
//
//        // Test 3: no merge (different head count)
//        {
//            List<PNode> current = Arrays.asList(
//                    new PNode(depth, 0.3, new double[]{1,0,1})
//            );
//
//            PNode child = new PNode(depth, 0.4, new double[]{0,0,1}); // heads=1
//
//            List<PNode> out = graph.mergeChildIntoNewFront(child, current, depth);
//
//            List<PNode> expected = Arrays.asList(
//                    new PNode(depth, 0.3, new double[]{1,0,1}),
//                    new PNode(depth, 0.4, new double[]{0,0,1})
//            );
//
//            System.out.println("Test 3: " + (same(out, expected) ? "PASS" : "FAIL"));
//            System.out.println(out);
//        }
//
//        // Test 4: multiple reps, merge into correct one
//        {
//            List<PNode> current = Arrays.asList(
//                    new PNode(depth, 0.2, new double[]{1,1,0}), // heads=2
//                    new PNode(depth, 0.5, new double[]{0,0,1})  // heads=1
//            );
//
//            PNode child = new PNode(depth, 0.3, new double[]{1,0,1}); // heads=2
//
//            List<PNode> out = graph.mergeChildIntoNewFront(child, current, depth);
//
//            List<PNode> expected = Arrays.asList(
//                    new PNode(depth, 0.5, new double[]{1,1,0}), // 0.2 + 0.3
//                    new PNode(depth, 0.5, new double[]{0,0,1})
//            );
//
//            System.out.println("Test 4: " + (same(out, expected) ? "PASS" : "FAIL"));
//            System.out.println(out);
//        }
//    }
}
