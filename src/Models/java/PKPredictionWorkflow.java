package Models.java;
import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class PKPredictionWorkflow {
	public static final String folder = System.getProperty("user.dir") + File.separator;
	public static final String foldertxt = folder + "src\\Models\\txt" + File.separator;

  
    public static void main(String[] args) throws Exception {
//
//        // Hard‑coded input/output paths
//        String summaryFile = "C:\\Users\\berni\\Downloads\\adult_summary_output.csv";
//        String outputFile  = "C:\\Users\\berni\\Downloads\\AdultAUC.csv";
//        String childPKFile  =   "C:\\Users\\berni\\Downloads\\ChildrenInput.csv";
//        String finalOutputFile   = "C:\\Users\\berni\\Downloads\\ChildrenOutput.csv";

        PKAdultSummary.main(args);
        PKAdultAUCDistribution.main(args); 
        PKChildDoseCmaxPrediction.main(args);
        System.out.println("WorkflowDone.");
    }
  
}
