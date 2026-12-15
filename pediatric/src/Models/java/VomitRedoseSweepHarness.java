package Models.java;
import java.util.*;
import java.io.*;

public class VomitRedoseSweepHarness {
    public static final String folder = System.getProperty("user.dir") + File.separator;
    public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

    public static void main(String[] args) throws Exception {

        String inputFile = foldertxt + "vomit_redose_inputs.txt";
        Map<String, DiscreteVariable> base = InputVariableLoader.load(inputFile);

        double[] vomitRates = { 0.00, 0.05, 0.10, 0.15, 0.20, 0.25, 0.30 };

        String csvPath = foldertxt + "vomit_sweep_results.csv";
        PrintWriter csv = new PrintWriter(new FileWriter(csvPath));
        csv.println("vomit_rate,safe,stacked_safe,over_exposed");

        System.out.println("Vomit-redose sweep: vomiting rate 0.00 -> 0.30");
        System.out.printf("%-10s %-10s %-14s %-12s%n", "vr", "safe", "stacked_safe", "over_exposed");

        for (double vr : vomitRates) {

            base.put("vomit_flag", new DiscreteVariable("vomit_flag",
                new double[]{0, 1}, new double[]{1.0 - vr, vr}));

            ComputationGraph graph = new ComputationGraph();
            graph.setFunctional(new VomitRedoseMapping());
            graph.loadDiscreteVariables(base);
            graph.runBranchExpansion();

            double[] reg = graph.getSafetyRecommendationOutcomeDistribution();

            System.out.printf("%-10.2f %-10.4f %-14.4f %-12.4f%n", vr, reg[0], reg[1], reg[2]);

            csv.printf(Locale.US, "%.4f,%.4f,%.4f,%.4f%n", vr, reg[0], reg[1], reg[2]);
        }

        csv.close();
        System.out.println("\nCSV written: " + csvPath);
    }
}
