package Models.java;

import java.util.*;

/**
 * StageFunctional:
 * A single pipeline stage f_i(y_{i-1}, x_i) → y_i.
 *
 * This is NOT a FunctionalMapping.
 * It is used internally by PipelineFunctionalMapping.
 */
@FunctionalInterface
interface StageFunctional {
    double[] computeStage(double[] prevOutput, double input);
}

/**
 * PipelineFunctionalMapping:
 * A multi-stage functional mapping f = f_k ∘ ... ∘ f_1.
 *
 * Implements FunctionalMapping so it can be used by both
 * ComputationGraph and PipelineComputationGraph.
 */
public class PipelineFunctionalMapping implements FunctionalMapping {

    private final List<StageFunctional> stages;
    private final String[] inputNames;
    private final String[] outputNames;

    public PipelineFunctionalMapping(List<StageFunctional> stages,
                                     String[] inputNames,
                                     String[] outputNames) {
        this.stages = stages;
        this.inputNames = inputNames;
        this.outputNames = outputNames;
    }

    @Override
    public String[] getInputNames() {
        return inputNames;
    }

    @Override
    public String[] getOutputNames() {
        return outputNames;
    }

    public int getNumStages() {
        return stages.size();
    }

    public StageFunctional getStage(int i) {
        return stages.get(i);
    }

    @Override
    public double[] compute(double[] fullInputs) {

        if (fullInputs.length != stages.size()) {
            throw new RuntimeException("PipelineFunctionalMapping: input length mismatch.");
        }

        double[] y = new double[0];

        for (int i = 0; i < stages.size(); i++) {
            StageFunctional fi = stages.get(i);
            double xi = fullInputs[i];
            y = fi.computeStage(y, xi);
        }

        return y;
    }
}
//
///**
// * PipelineComputationGraph:
// * Extends ComputationGraph with:
// *  - partial-output merging at each stage
// *  - pruning at each node creation
// *  - final output merging only for pruned or complete nodes
// *  - public NodeView for test harnesses
// *  - public StageObserver hook for printing partial merge groups
// */
//public class PipelineComputationGraph extends ComputationGraph {
//
//   // private PipelineFunctionalMapping pipeline;
//
//    // ------------------------------------------------------------
//    // Public read-only node view for test harnesses
//    // ------------------------------------------------------------
//    public static class NodeView {
//        public final int stage;
//        public final double prob;
//        public final double[] prefix;
//        public final double[] output;
//        public final List<double[]> outputs;
//
//        NodeView(PNode n) {
//            this.stage = n.stage;
//            this.prob = n.prob;
//            this.prefix = n.prefix;
//            this.output = n.output;
//            this.outputs = n.outputs;
//        }
//    }
//
//    // ------------------------------------------------------------
//    // Optional observer hook for test harnesses
//    // ------------------------------------------------------------
//    public interface StageObserver {
//        void stageAdvanced(int stage, List<NodeView> front);
//    }
//
////    private StageObserver observer = null;
////
////    public void setStageObserver(StageObserver obs) {
////        this.observer = obs;
////    }
//
//    // ------------------------------------------------------------
//    // Internal pipeline node
//    // ------------------------------------------------------------
//    static class PNode {
//        int stage;
//        double prob;
//        double[] prefix;
//        double[] output;
//        List<double[]> outputs;
//
//        PNode(int stage, double prob, double[] prefix, double[] output) {
//            this.stage = stage;
//            this.prob = prob;
//            this.prefix = prefix;
//            this.output = output;
//            this.outputs = new ArrayList<>();
//            this.outputs.add(output);
//        }
//    }
//    private PipelineFunctionalMapping pipeline;
//
//    // ------------------------------------------------------------
//    // Public read-only node view for test harnesses
//    // ------------------------------------------------------------
//    public static class NodeView {
//        public final int stage;
//        public final double prob;
//        public final double[] prefix;
//        public final double[] output;
//        public final List<double[]> outputs;
//
//        NodeView(PNode n) {
//            this.stage = n.stage;
//            this.prob = n.prob;
//            this.prefix = n.prefix;
//            this.output = n.output;
//            this.outputs = n.outputs;
//        }
//    }
//
//    // ------------------------------------------------------------
//    // Optional observer hook for test harnesses
//    // ------------------------------------------------------------
//    public interface StageObserver {
//        void stageAdvanced(int stage, List<NodeView> front);
//    }
//
//    private StageObserver observer = null;
//
//    public void setStageObserver(StageObserver obs) {
//        this.observer = obs;
//    }
//
//    public void setPipelineFunctional(PipelineFunctionalMapping pf) {
//        this.pipeline = pf;
//        super.setFunctional(pf);
//    }
//
//    // ------------------------------------------------------------
//    // Main pipeline expansion
//    // ------------------------------------------------------------
//    @Override
////    public void runBranchExpansion() {
////
////        if (pipeline == null) {
////            throw new RuntimeException("PipelineFunctionalMapping must be set before running expansion.");
////        }
////
////        clearMerged();
////
////        int numStages = pipeline.getNumStages();
////
////        // -------------------------------
////        // Stage 1 initialization
////        // -------------------------------
////        List<PNode> currentFront = new ArrayList<>();
////
////        double[] x1Values = varValues[0];
////        double[] p1Values = varProbs[0];
////        StageFunctional f1 = pipeline.getStage(0);
////
////        double[] initialOutput = new double[0];
////
////        for (int i = 0; i < x1Values.length; i++) {
////
////            double x1 = x1Values[i];
////            double p1 = p1Values[i];
////
////            double[] y1 = f1.computeStage(initialOutput, x1);
////            double[] prefix = new double[]{ x1 };
////
////            PNode node = new PNode(1, p1, prefix, y1);
////
////            // PRUNING: final merge only
////            if (isPruned(prefix, 1)) {
////                double[] fullInputs = completeInputs(prefix, numStages);
////                double[] finalOut = pipeline.compute(fullInputs);
////                mergeFinal(finalOut, p1);
////                continue;
////            }
////
////            currentFront.add(node);
////        }
////
////        currentFront = mergeByPartialOutput(currentFront);
////
////        if (observer != null)
////            observer.stageAdvanced(1, viewOf(currentFront));
////
////        // -------------------------------
////        // Stages 2..numStages
////        // -------------------------------
////        for (int stage = 2; stage <= numStages; stage++) {
////
////            List<PNode> nextFront = new ArrayList<>();
////            StageFunctional fi = pipeline.getStage(stage - 1);
////
////            double[] xiValues = varValues[stage - 1];
////            double[] piValues = varProbs[stage - 1];
////
////            for (PNode node : currentFront) {
////
////                // PRUNING: final merge only
////                if (isPruned(node.prefix, node.stage)) {
////                    double[] fullInputs = completeInputs(node.prefix, numStages);
////                    double[] finalOut = pipeline.compute(fullInputs);
////                    mergeFinal(finalOut, node.prob);
////                    continue;
////                }
////
////                // Expand node
////                for (int k = 0; k < xiValues.length; k++) {
////
////                    double xi = xiValues[k];
////                    double pi = piValues[k];
////
////                    double[] newPrefix = Arrays.copyOf(node.prefix, stage);
////                    newPrefix[stage - 1] = xi;
////
////                    double newProb = node.prob * pi;
////
////                    List<double[]> newOutputs = new ArrayList<>();
////                    for (double[] yi : node.outputs) {
////                        double[] yiNext = fi.computeStage(yi, xi);
////                        newOutputs.add(yiNext);
////                    }
////
////                    PNode child = new PNode(stage, newProb, newPrefix, newOutputs.get(0));
////                    child.outputs = newOutputs;
////
////                    nextFront.add(child);
////                }
////            }
////
////            currentFront = mergeByPartialOutput(nextFront);
////
////            if (observer != null)
////                observer.stageAdvanced(stage, viewOf(currentFront));
////        }
////
////        // -------------------------------
////        // Final stage: merge final outputs
////        // -------------------------------
////        for (PNode node : currentFront) {
////            mergeFinal(node.output, node.prob);
////        }
////    }
//
//    // ------------------------------------------------------------
//    // Partial-output merging
//    // ------------------------------------------------------------
//    private List<PNode> mergeByPartialOutput(List<PNode> nodes) {
//
//        Map<String, PNode> merged = new LinkedHashMap<>();
//
//        for (PNode node : nodes) {
//            String key = tupleKey(node.output);
//
//            if (!merged.containsKey(key)) {
//                PNode rep = new PNode(node.stage, node.prob,
//                                      node.prefix, node.output);
//                rep.outputs.addAll(node.outputs);
//                merged.put(key, rep);
//            } else {
//                PNode rep = merged.get(key);
//                rep.prob += node.prob;
//                rep.outputs.addAll(node.outputs);
//            }
//        }
//
//        return new ArrayList<>(merged.values());
//    }
//
//    // ------------------------------------------------------------
//    // Public read-only view of PNodes
//    // ------------------------------------------------------------
//    public List<NodeView> viewOf(List<PNode> nodes) {
//        List<NodeView> out = new ArrayList<>();
//        for (PNode n : nodes) {
//            out.add(new NodeView(n));
//        }
//        return out;
//    }
//
//    // ------------------------------------------------------------
//    // Pruning helper
//    // ------------------------------------------------------------
//    private boolean isPruned(double[] prefix, int depth) {
//        return determinationPredicate != null &&
//               pruningEnabled &&
//               determinationPredicate.isDetermined(prefix, depth);
//    }
//
//    // ------------------------------------------------------------
//    // Complete prefix to full input vector
//    // ------------------------------------------------------------
//    private double[] completeInputs(double[] prefix, int numStages) {
//        double[] fullInputs = new double[numStages];
//        System.arraycopy(prefix, 0, fullInputs, 0, prefix.length);
//        for (int i = prefix.length; i < numStages; i++) {
//            fullInputs[i] = varValues[i][0];
//        }
//        return fullInputs;
//    }
//
//    // ------------------------------------------------------------
//    // Final merging (inherited)
//    // ------------------------------------------------------------
//    void mergeFinal(double[] outputs, double prob) {
//        String key = tupleKey(outputs);
//        mergedOutputs.put(key, mergedOutputs.getOrDefault(key, 0.0) + prob);
//        mergedMultiplicity.put(key, mergedMultiplicity.getOrDefault(key, 0) + 1);
//    }
//
//    // ------------------------------------------------------------
//    // Access inherited protected fields
//    // ------------------------------------------------------------
//    private void clearMerged() {
//        mergedOutputs.clear();
//        mergedMultiplicity.clear();
//    }
//}
