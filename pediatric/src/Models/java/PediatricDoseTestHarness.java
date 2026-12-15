package Models.java;
import java.util.*;
import java.io.*;

public class PediatricDoseTestHarness {
	public static final String folder = System.getProperty("user.dir") + File.separator;
	public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

    public static void main(String[] args) throws Exception {
    	ThresholdCSVWriter csv = new ThresholdCSVWriter(foldertxt+"safety_thresholds.csv");
        
        // ------------------------------------------------------------
        // 1. Create the functional
        // ------------------------------------------------------------
        PediatricDoseMapping functional = new PediatricDoseMapping();

        // ------------------------------------------------------------
        // 2. Generate an input template for the user
        // ------------------------------------------------------------
        writeTemplate(functional, foldertxt+"pediatric_template.txt");

        // ------------------------------------------------------------
        // 3. Provide concrete input contents
        //    (normally the user edits the template; here we hardcode)
        // ------------------------------------------------------------
        Map<String, DiscreteVariable> inputs = new LinkedHashMap<>();

        inputs.put("AUC_adult",
            new DiscreteVariable("AUC_adult",
                new double[]{40, 50, 60},
                new double[]{0.3, 0.4, 0.3}));

        inputs.put("CL_child",
            new DiscreteVariable("CL_child",
                new double[]{0.8, 1.0, 1.2},
                new double[]{0.2, 0.5, 0.3}));

        inputs.put("V_child",
            new DiscreteVariable("V_child",
                new double[]{20, 25},
                new double[]{0.6, 0.4}));

        // Cmax_threshold will be varied dynamically
        // so we insert a placeholder here
        inputs.put("Cmax_threshold",
            new DiscreteVariable("Cmax_threshold",
                new double[]{0.0},   // placeholder
                new double[]{1.0}));

        // ------------------------------------------------------------
        // 4. Compute max possible Cmax_single to define threshold range
        // ------------------------------------------------------------
        double maxAUC = 60;
        double maxCL  = 1.2;
        double minV   = 20;

        double maxDose   = maxAUC * maxCL;
        double maxCmax   = maxDose / minV;

        System.out.println("Max possible Cmax_single = " + maxCmax);

        // ------------------------------------------------------------
        // 5. Loop over 100 threshold values from 0 to maxCmax
        // ------------------------------------------------------------
        int N = 100;
        for (int k = 0; k <= N; k++) {

            double threshold = (maxCmax * k) / N;

            // update threshold variable
            inputs.put("Cmax_threshold",
                new DiscreteVariable("Cmax_threshold",
                    new double[]{threshold},
                    new double[]{1.0}));

            // --------------------------------------------------------
            // Build computation graph
            // --------------------------------------------------------
            ComputationGraph graph = new ComputationGraph();
            graph.setFunctional(functional);
            graph.loadDiscreteVariables(inputs);

            // --------------------------------------------------------
            // Run branching functional with merging + pruning
            // --------------------------------------------------------
            graph.runBranchExpansion();

            // --------------------------------------------------------
            // Retrieve full SafetyRecommendationOutcomeDistribution
            // --------------------------------------------------------
            double[] rf = graph.getSafetyRecommendationOutcomeDistribution();

            // --------------------------------------------------------
            // Print summary for this threshold
            // --------------------------------------------------------
            System.out.printf("%nThreshold = %.4f%n", threshold);
            System.out.printf(" SafetyRecommendation 0 (single safe):   %.6f%n", rf[0]);
            System.out.printf("  SafetyRecommendation 1 (split safe):    %.6f%n", rf[1]);
            System.out.printf("  SafetyRecommendation 2 (unsafe):        %.6f%n", rf[2]);

            // Mode
            int mode = (rf[0] >= rf[1] && rf[0] >= rf[2]) ? 0 :
                       (rf[1] >= rf[0] && rf[1] >= rf[2]) ? 1 : 2;

            System.out.println("  Mode SafetyRecommendation = " + mode);

        	// Probability of the mode
         	double modeProb = rf[mode];

        	// Write to CSV
        	csv.writeRow(threshold, mode, modeProb,rf[0], rf[1] ,rf[2] );
        }
        csv.close();
        System.out.println("\nsafety_thresholds.csv printed");
        System.out.println("\nCompleted Pediatric Dose Functional Test Harness.");
    
   
    }

    // ------------------------------------------------------------
    // Write template file for user
    // ------------------------------------------------------------
    public static void writeTemplate(FunctionalMapping f, String path) throws IOException {
        PrintWriter pw = new PrintWriter(new FileWriter(path));

        pw.println("# Template for " + f.getClass().getSimpleName());
        pw.println("# Fill in values and probabilities for each variable.");
        pw.println();

        for (String name : f.getInputNames()) {
            pw.println(name);
            pw.println("values: ");
            pw.println("probs: ");
            pw.println();
        }

        pw.close();
        System.out.println("Template written to " + path);
    }
}
 class ThresholdCSVWriter {

    private PrintWriter pw;

    public ThresholdCSVWriter(String filename) throws IOException {
        pw = new PrintWriter(new FileWriter(filename));
        writeHeader();
    }

    private void writeHeader() {
        pw.println("threshold,SafetyRecommendation_mode,mode_probability");
    }

    /**
     * Write one row:
     *   threshold, mode, probability(mode)
     */
    public void writeRow(double threshold, int mode, double modeProb,double r1,double r2,double r3) {
        pw.printf("%.6f,%d,%.6f,%.6f,%.6f,%.6f%n", threshold, mode, modeProb,r1,r2,r3);
    }

    public void close() {
        pw.close();
    }
}