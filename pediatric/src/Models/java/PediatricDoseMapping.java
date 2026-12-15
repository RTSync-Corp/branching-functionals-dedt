package Models.java;
public class PediatricDoseMapping implements FunctionalMapping {

    private final String[] inputNames = {
        "AUC_adult",
        "CL_child",
        "V_child",
        "Cmax_threshold"
    };

    private final String[] outputNames = {
        "Dose_child",
        "Cmax_single",
        "Cmax_split_max",
        "RegimeFlag"
    };

    @Override
    public String[] getInputNames() {
        return inputNames;
    }

    @Override
    public String[] getOutputNames() {
        return outputNames;
    }

    @Override
    public double[] compute(double[] v) {

        double aucAdult      = v[0];
        double clChild       = v[1];
        double vChild        = v[2];
        double cmaxThreshold = v[3];

        double doseChild   = aucAdult * clChild;
        double cmaxSingle  = doseChild / vChild;

        double dosePart    = doseChild / 2.0;
        double cmaxPart1   = dosePart / vChild;
        double cmaxPart2   = dosePart / vChild;
        double cmaxSplitMax = Math.max(cmaxPart1, cmaxPart2);

        double regimeFlag;
        if (cmaxSingle <= cmaxThreshold) {
            regimeFlag = 0.0;          // single dose safe
            cmaxSplitMax = cmaxSingle; // for consistency
        } else if (cmaxSplitMax <= cmaxThreshold) {
            regimeFlag = 1.0;          // split dose safe
        } else {
            regimeFlag = 2.0;          // unsafe even when split
        }

        return new double[] {
            doseChild,
            cmaxSingle,
            cmaxSplitMax,
            regimeFlag
        };
    }
}
