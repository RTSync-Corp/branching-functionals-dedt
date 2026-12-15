package Models.java;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public class PKAdultSummary {

	public static final String folder = System.getProperty("user.dir") + File.separator;
	public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

  
    static class PatientMetrics {
        String patientId;
        double age;
        double weight;
        double height;
        double bmi;
        double bsa;

        List<Double> weightedAUC = new ArrayList<>();
        List<Double> weightedCmax = new ArrayList<>();
    }
    static int count = 0;
    public static void main(String[] args) throws Exception {

        String inputFolder = foldertxt+"adults";
        System.out.println("adults folder opened.");
      
        String outputFile = foldertxt+"adult_summary_output.csv";
        Map<String, PatientMetrics> map = new HashMap<>();

        // Read all CSV files in folder
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(Paths.get(inputFolder), "*.csv")) {
            count = 0;
        	for (Path file : stream) {

                processFile(file.toFile(), map);
            }
        }

        // Write output CSV
        try (PrintWriter pw = new PrintWriter(new FileWriter(outputFile))) {
            pw.println("patient_id,current_age_years,current_weight_kg,current_height_cm,current_bmi,current_bsa_m2,"
                    + "mean_weighted_auc,mean_weighted_cmax,exposure_score,auc_variability,cmax_variability");

            for (PatientMetrics p : map.values()) {

                double meanAUC = p.weightedAUC.stream().mapToDouble(x -> x).average().orElse(0);
                double meanCmax = p.weightedCmax.stream().mapToDouble(x -> x).average().orElse(0);

                double aucCV = computeCV(p.weightedAUC);
                double cmaxCV = computeCV(p.weightedCmax);

                double exposureScore = meanAUC + meanCmax;

                if (p.bmi +  p.bsa >0)
                pw.printf(Locale.US,
                        "%s,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.3f,%.3f%n",
                        p.patientId, p.age, p.weight, p.height, p.bmi, p.bsa,
                        meanAUC, meanCmax, exposureScore, aucCV, cmaxCV);
            }
        }

        System.out.println("adult_summary_output.csv printed.");
    }

    private static void processFile(File file, Map<String, PatientMetrics> map) throws Exception {

        String patientId = file.getName().replace(".csv", "");

        PatientMetrics p = map.computeIfAbsent(patientId, k -> new PatientMetrics());
        p.patientId = patientId;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String header = br.readLine();
            if (header == null) return;
if (count > 29)return;
count++;
            String[] cols = header.split(",");

            int idxAge = indexOf(cols, "current_age_years");
            int idxWeight = indexOf(cols, "current_weight_kg");
            int idxHeight = indexOf(cols, "current_height_cm");
            int idxBMI = indexOf(cols, "current_bmi");
            int idxBSA = indexOf(cols, "current_bsa_m2");

            int idxAUC = indexOf(cols, "auc_0_12_calc");
            int idxCmax = indexOf(cols, "cmax_calc");
            int idxAdh = indexOf(cols, "adherence_pct");

            String line;
            while ((line = br.readLine()) != null) {
                String[] v = line.split(",");

                // Demographics (only set once)
                if (p.age == 0 && idxAge >= 0) {
                    p.age = parse(v[idxAge]);
                    p.weight = parse(v[idxWeight]);
                    p.height = parse(v[idxHeight]);
                    p.bmi = parse(v[idxBMI]);
                    p.bsa = parse(v[idxBSA]);
                }

                // Weighted AUC
                if (idxAUC >= 0 && idxAdh >= 0) {
                    double auc = parse(v[idxAUC]);
                    auc = auc/1000;// to convert from mL to L.
                    double adh = parse(v[idxAdh]) / 100.0;
                    p.weightedAUC.add(auc * adh);
                }

                // Weighted Cmax
                if (idxCmax >= 0 && idxAdh >= 0) {
                    double cmax = parse(v[idxCmax]);
                    double adh = parse(v[idxAdh]) / 100.0;
                    p.weightedCmax.add(cmax * adh);
                }
            }
        }
    }

    private static int indexOf(String[] cols, String name) {
        for (int i = 0; i < cols.length; i++)
            if (cols[i].trim().equalsIgnoreCase(name))
                return i;
        return -1;
    }

    private static double parse(String s) {
        try { return Double.parseDouble(s); }
        catch (Exception e) { return 0; }
    }

    private static double computeCV(List<Double> list) {
        if (list.isEmpty()) return 0;
        double mean = list.stream().mapToDouble(x -> x).average().orElse(0);
        if (mean == 0) return 0;
        double variance = list.stream().mapToDouble(x -> Math.pow(x - mean, 2)).sum() / list.size();
        return Math.sqrt(variance) / mean;
    }
}
