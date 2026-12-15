package Models.java;
import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class PKAdultAUCDistribution {
	public static final String folder = System.getProperty("user.dir") + File.separator;
	public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

    static class PatientRow {
    	
      
    	
    	
        String patientId;
        double meanAUC;
        double meanCmax;
        double exposureScore;
    }

    public static void main(String[] args) throws Exception {

        // Hard‑coded input/output paths
        String summaryFile = foldertxt+"adult_summary_output.csv";
        System.out.println("adult_summary_output opened.");
        String outputFile  = foldertxt+"AdultAUC.csv";

        // Load all adults
        List<PatientRow> rows = loadSummary(summaryFile);

        // Build sorted distributions
        List<Double> aucList = rows.stream()
                .map(r -> r.meanAUC)
                .sorted()
                .collect(Collectors.toList());

        List<Double> cmaxList = rows.stream()
                .map(r -> r.meanCmax)
                .sorted()
                .collect(Collectors.toList());

        List<Double> scoreList = rows.stream()
                .map(r -> r.exposureScore)
                .sorted()
                .collect(Collectors.toList());



     // AUC midpoints
     double auc33 = percentile(aucList, 33);
     double auc66 = percentile(aucList, 66);
     double auc99 = percentile(aucList, 99);

     // midpoint of T1
     double aucT1 = auc33 / 2.0;

     // midpoint of T2
     double aucT2 = aucT1 + (auc66 - aucT1) / 2.0;

     // midpoint of T3
     double aucT3 = aucT2 + (auc99 - aucT2) / 2.0;


     // Cmax midpoints
     double cmax33 = percentile(cmaxList, 33);
     double cmax66 = percentile(cmaxList, 66);
     double cmax99 = percentile(cmaxList, 99);

     double cmaxT1 = cmax33 / 2.0;
     double cmaxT2 = cmaxT1 + (cmax66 - cmaxT1) / 2.0;
     double cmaxT3 = cmaxT2 + (cmax99 - cmaxT2) / 2.0;


     // Exposure score midpoints
     double score33 = percentile(scoreList, 33);
     double score66 = percentile(scoreList, 66);
     double score99 = percentile(scoreList, 99);

     double scoreT1 = score33 / 2.0;
     double scoreT2 = scoreT1 + (score66 - scoreT1) / 2.0;
     double scoreT3 = scoreT2 + (score99 - scoreT2) / 2.0;


     // Print results
     System.out.println("=== MIDPOINT TERTILES ===");

     System.out.println("mean_weighted_auc midpoints:");
     System.out.println("  T1 midpoint: " + aucT1);
     System.out.println("  T2 midpoint: " + aucT2);
     System.out.println("  T3 midpoint: " + aucT3);

     System.out.println("mean_weighted_cmax midpoints:");
     System.out.println("  T1 midpoint: " + cmaxT1);
     System.out.println("  T2 midpoint: " + cmaxT2);
     System.out.println("  T3 midpoint: " + cmaxT3);

     System.out.println("exposure_score midpoints:");
     System.out.println("  T1 midpoint: " + scoreT1);
     System.out.println("  T2 midpoint: " + scoreT2);
     System.out.println("  T3 midpoint: " + scoreT3);

        // Write output CSV
         try (PrintWriter pw = new PrintWriter(new FileWriter(outputFile))) {

        	   pw.printf("%.2f%n",aucT1);
        	   pw.printf("%.2f%n",aucT2);
        	   pw.printf("%.2f%n",aucT3);

         }
      
         
        System.out.println("AdultAUC.csv printed.");
    }

    private static List<PatientRow> loadSummary(String file) throws Exception {
        List<PatientRow> list = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String header = br.readLine(); // skip header
            String line;

            while ((line = br.readLine()) != null) {
                String[] v = line.split(",");

                PatientRow r = new PatientRow();
                r.patientId = v[0];
                r.meanAUC = Double.parseDouble(v[6]);
                r.meanCmax = Double.parseDouble(v[7]);
                r.exposureScore = Double.parseDouble(v[8]);

                list.add(r);
            }
        }
        return list;
    }

    private static double percentile(List<Double> sorted, int pct) {
        if (sorted.isEmpty()) return 0;
        int index = (int) Math.floor((pct / 100.0) * sorted.size());
        index = Math.min(index, sorted.size() - 1);
        return sorted.get(index);
    }

    private static String tertile(double value, double t1, double t2) {
        if (value <= t1) return "T1";
        if (value <= t2) return "T2";
        return "T3";
    }
}
