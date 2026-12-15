package Models.java;
import java.util.*;
import java.io.*;

public class VomitRedoseTestHarness {
    public static final String folder = System.getProperty("user.dir") + File.separator;
    public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

    public static double mean(double[] vals, double[] probs) {
        double m = 0.0;
        for (int i = 0; i < vals.length; i++) {
            m += vals[i] * probs[i];
        }
        return m;
    }

    public static double std(double[] vals, double[] probs, double mean) {
        double var = 0.0;
        for (int i = 0; i < vals.length; i++) {
            double diff = vals[i] - mean;
            var += probs[i] * diff * diff;
        }
        return Math.sqrt(var);
    }

    public static int modeRegime(double[] reg) {
        double p0 = reg[0], p1 = reg[1], p2 = reg[2];

        if (p0 >= p1 && p0 >= p2) return 0;
        if (p1 >= p0 && p1 >= p2) return 1;
        return 2;
    }

    public static void main(String[] args) {

        try {
            FunctionalMapping f = new VomitRedoseMapping();

            System.out.println("Functional: " + f.getClass().getSimpleName());
            System.out.println("Inputs:  " + Arrays.toString(f.getInputNames()));
            System.out.println("Outputs: " + Arrays.toString(f.getOutputNames()));

            String inputFile = foldertxt + "vomit_redose_inputs.txt";
            Map<String, DiscreteVariable> inputs =
                InputVariableLoader.load(inputFile);

            ComputationGraph graph = new ComputationGraph();
            graph.setFunctional(f);
            graph.loadDiscreteVariables(inputs);

            System.out.println("\nRunning vomit-redose branching expansion...");
            graph.runBranchExpansion();

            Map<String, double[]> outVals  = graph.getOutputDistributions();
            Map<String, double[]> outProbs = graph.getOutputProbabilities();

            System.out.println("\nOutput distributions (values with probabilities):");
            for (String name : outVals.keySet()) {
                double[] vals  = outVals.get(name);
                double[] probs = outProbs.get(name);
                System.out.println("Variable: " + name);
                for (int i = 0; i < vals.length; i++) {
                    System.out.printf("  value=%10.4f  prob=%10.6f%n", vals[i], probs[i]);
                }
            }
            System.out.println("\nSummary Statistics (mean, std):");

            for (String name : outVals.keySet()) {

                double[] vals  = outVals.get(name);
                double[] probs = outProbs.get(name);

                if (!name.equals("RegimeFlag")) {
                    double m = mean(vals, probs);
                    double s = std(vals, probs, m);

                    System.out.printf("  %-15s  mean=%10.4f   std=%10.4f%n", name, m, s);
                }
            }

            System.out.println("\nSafety Outcome Distribution (vomit-redose):");
            double[] reg = graph.getSafetyRecommendationOutcomeDistribution();

            System.out.printf("  Normal, safe (0):        %10.6f%n", reg[0]);
            System.out.printf("  Stacked but safe (1):    %10.6f%n", reg[1]);
            System.out.printf("  Over-exposed (2):        %10.6f%n", reg[2]);

            int mode = modeRegime(reg);
            System.out.println("\nMode outcome: " + mode);
            System.out.println("\nCompleted vomit-redose branching run.");

        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}
