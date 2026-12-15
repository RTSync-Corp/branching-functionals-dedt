package Models.java;
import java.io.*;
import java.util.*;


public class PKChildDoseCmaxPrediction {
	public static final String folder = System.getProperty("user.dir") + File.separator;
	public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

  
    static class ChildPK {
        String childId;
        double CL;
        double V;
        double ActualDose;
        double ActualCmax;
        String DosePredictionPass;
        String CMaxPredictionPass;

        ChildPK(String id, double cl, double v,double ActualDose,double ActualCmax) {
            this.childId = id;
            this.CL = cl;
            this.V = v;
            this.ActualDose = ActualDose;
            this.ActualCmax = ActualCmax;
        }
    }

    public static void main(String[] args) throws Exception {

        // Input files
        String adultAUCFile = foldertxt+"AdultAUC.csv";
         // should have the 3 tertile values
        System.out.println("AdultAUC.csv opened.");
        String childPKFile  =   foldertxt+"ChildrenInput.csv";
        System.out.println("ChildrenInput.csv opened.");
        // Output file
        String outputFile   = foldertxt+"ChildrenOutput.csv";

        // Read adult AUC distribution
        List<Double> adultAUCs = readAdultAUCDistribution(adultAUCFile);

        // Read child PK rows
        List<ChildPK> children = readChildPK(childPKFile);

        PrintWriter out = new PrintWriter(new FileWriter(outputFile));
        out.println(
            "childId," +
            "doseActual,doseMinus,dose_mean,dosePlus,dose_min,dose_max,dose_std," +
            "CmaxActual,cmaxMinus,cmax_mean,cmaxPlus,cmax_min,cmax_max,cmax_std,DosePredictionTest,CmaxPredictionTest"
        );

        for (ChildPK c : children) {

            List<Double> doseDist = new ArrayList<>();
            List<Double> cmaxDist = new ArrayList<>();

            // Explicit tree expansion:
            // For each adult AUC value, compute dose and Cmax
            for (double auc : adultAUCs) {
                double dose = auc * c.CL;
   /*
    *          AUC_0�12 = F_effective * dose_mg / individual_CL
    *          dose = AUC(1/F)*CL
    * �F_effective = 0.80 * CES1_activity_score� CES1 activity ranges from 0.6�1.2 based on genotype.
    * 
    *            F = .80 * [.6,1.2]
    *            correction factor  = 	1/F
    *             = 1/[.48,.96]
    */
                
    //         Old   dose *= 2.8;/////////////////////////correction factor
                
                dose  /= .48;//0.48;
                double cmax = dose / c.V;

                doseDist.add(dose);
                cmaxDist.add(cmax);
            }

            // Compute statistics
            double doseMean = mean(doseDist);
            double doseStd  = stddev(doseDist, doseMean);
            double doseMinus = doseMean - doseStd;
            double dosePlus = doseMean + doseStd;
            double doseMin  = Collections.min(doseDist);
            double doseMax  = Collections.max(doseDist);
            
            double cmaxMean = mean(cmaxDist);
            double cmaxStd  = stddev(cmaxDist, cmaxMean);
            double cmaxMinus = cmaxMean - cmaxStd;
            double cmaxPlus = cmaxMean + cmaxStd;
            double cmaxMin  = Collections.min(cmaxDist);
            double cmaxMax  = Collections.max(cmaxDist);

            /////////////////// compare to Actual value
            double doseActual = c.ActualDose;
            double cmaxActual =  c.ActualCmax;
            String DosePredictionTest = "Fail";
            if (doseActual >= doseMinus && doseActual <= dosePlus) {
            	DosePredictionTest = "Pass";
            }
            c.DosePredictionPass = DosePredictionTest;
            String CmaxPredictionTest = "Fail";
            if (doseActual >= doseMinus && doseActual <= dosePlus) {
            	CmaxPredictionTest = "Pass";
            }
            c.CMaxPredictionPass= CmaxPredictionTest;
            
            out.printf(Locale.US,
                "%s,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%s,%s%n",
                c.childId,
                doseActual,doseMinus, doseMean, dosePlus, doseMin, doseMax, doseStd,
                cmaxActual,cmaxMinus, cmaxMean, cmaxPlus, cmaxMin, cmaxMax, cmaxStd,DosePredictionTest,CmaxPredictionTest
            );
        }

        out.close();
        System.out.println("Output written to " + outputFile);
        
        /////////////
        double s = 0;
        for (ChildPK c : children) {	
              double x = c.ActualDose ;
              s += x;
          }
        double meanActualDose = s / children.size(); 
        for (ChildPK c : children) {
        s = 0;
        double x = c.ActualDose ;
         s += (x - meanActualDose) * (x - meanActualDose);
        }
           double stdActualDose =  Math.sqrt(s / children.size());
           System.out.println("Mean and std of ActualDose " +meanActualDose + " , " + stdActualDose);

           /////////////
 
           s = 0;
          for (ChildPK c : children) {	
                double x = c.ActualCmax ;
                s += x;
            }
           double meanActualCmax = s / children.size();
               s = 0;
               for (ChildPK c : children) {	
                   double x = c.ActualCmax ;
               s += (x - meanActualCmax) * (x - meanActualCmax);
               }  
              double stdActualCmax =  Math.sqrt(s / children.size());
              System.out.println("Mean and std of ActualCmax " +meanActualCmax + " , " + stdActualCmax);
              /////////////
              s = 0;
              for (ChildPK c : children) {	
                  double x =  c.DosePredictionPass.equals("Pass")?1:0; ;
                  s += x;
              }  
              System.out.println("Mean PASSPrediction " +100*s/children.size() );

                   }

    // Read adult AUC distribution (one AUC per line, skip header)
    static List<Double> readAdultAUCDistribution(String file) throws Exception {
        List<Double> list = new ArrayList<>();
		List<Double> vals = new ArrayList<>();
		List<Double> prbs = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(file));
		String line;
        while ((line = br.readLine()) != null) {
        	List<String[]> rows = new ArrayList<>();
				rows.add(line.split(","));
     				String s = rows.get(0)[0];
				s= s.trim();
				if (s.equals("")) {
				    br.close();
					return vals;
				}
  			vals.add(Double.parseDouble(s));
 			prbs.add(1.0);
			}

        br.close();
        return vals;
    }

    // Read child PK rows
    static List<ChildPK> readChildPK(String file) throws Exception {
        List<ChildPK> list = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(file));
        br.readLine(); // skip header
        String line;
        while ((line = br.readLine()) != null) {
            String[] parts = line.split(",");
            String id = parts[0].trim();
            double cl = Double.parseDouble(parts[1].trim());
            double v  = Double.parseDouble(parts[2].trim());
            double ActualDose  = Double.parseDouble(parts[3].trim());
            double ActualCmax  = Double.parseDouble(parts[4].trim());
            list.add(new ChildPK(id, cl, v,ActualDose,ActualCmax));
        }
        br.close();
        return list;
    }


  
    // Mean
    static double mean(List<Double> xs) {
        double s = 0;
        for (double x : xs) s += x;
        return s / xs.size();
    }

    // Standard deviation
    static double stddev(List<Double> xs, double mean) {
        double s = 0;
        for (double x : xs) s += (x - mean) * (x - mean);
        return Math.sqrt(s / xs.size());
    }
    
}
