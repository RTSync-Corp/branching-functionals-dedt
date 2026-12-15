package Models.java;
import java.util.*;
import java.io.*;

public class VomitRedoseCES1SweepHarness {
    public static final String folder = System.getProperty("user.dir") + File.separator;
    public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

    public static void main(String[] args) throws Exception {

        String inputFile = foldertxt + "vomit_redose_inputs.txt";
        Map<String, DiscreteVariable> base = InputVariableLoader.load(inputFile);

        String[] phenotypes = { "Normal", "Intermediate", "Poor" };
        double[] fValues    = { 1.0, 0.6, 0.3 };

        double[] vomitRates = { 0.00, 0.05, 0.10, 0.15, 0.20, 0.25, 0.30 };

        String csvPath = foldertxt + "vomit_ces1_sweep.csv";
        PrintWriter csv = new PrintWriter(new FileWriter(csvPath));
        csv.println("phenotype,vomit_rate,safe,stacked_safe,over_exposed");

        System.out.println("Vomit-redose x CES1 sweep");
        System.out.printf("%-14s %-6s %-10s %-14s %-12s%n",
            "phenotype", "vr", "safe", "stacked_safe", "over_exposed");

        for (int p = 0; p < phenotypes.length; p++) {

            String phenotype = phenotypes[p];
            double fEff = fValues[p];

            for (double vr : vomitRates) {

                Map<String, DiscreteVariable> inputs = new LinkedHashMap<>(base);

                inputs.put("vomit_flag", new DiscreteVariable("vomit_flag",
                    new double[]{0, 1}, new double[]{1.0 - vr, vr}));

                inputs.put("F_effective", new DiscreteVariable("F_effective",
                    new double[]{fEff}, new double[]{1.0}));

                ComputationGraph graph = new ComputationGraph();
                graph.setFunctional(new VomitRedoseCES1Mapping());
                graph.loadDiscreteVariables(inputs);
                graph.runBranchExpansion();

                double[] reg = graph.getSafetyRecommendationOutcomeDistribution();

                System.out.printf("%-14s %-6.2f %-10.4f %-14.4f %-12.4f%n",
                    phenotype, vr, reg[0], reg[1], reg[2]);

                csv.printf(Locale.US, "%s,%.4f,%.4f,%.4f,%.4f%n",
                    phenotype, vr, reg[0], reg[1], reg[2]);
            }
        }

        csv.close();
        System.out.println("\nCSV written: " + csvPath);
    }
}
