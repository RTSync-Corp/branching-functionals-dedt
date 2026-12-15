package Models.java;
public class VomitRedoseMapping implements FunctionalMapping {

    private final String[] inputNames = {
        "AUC_adult",
        "CL_child",
        "V_child",
        "Cmax_threshold",
        "vomit_flag",
        "absorbed_frac",
        "redose_frac"
    };

    private final String[] outputNames = {
        "Dose_normal",
        "Cmax_normal",
        "Cmax_stacked",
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
        double vomitFlag     = v[4];
        double absorbedFrac  = v[5];
        double redoseFrac    = v[6];

        double doseNormal = aucAdult * clChild;
        double cmaxNormal = doseNormal / vChild;

        double cmaxStacked;
        double regimeFlag;

        if (vomitFlag < 0.5) {
            // no vomiting: normal single administration
            cmaxStacked = cmaxNormal;
            if (cmaxNormal <= cmaxThreshold) regimeFlag = 0.0;   // safe
            else                              regimeFlag = 2.0;  // over-exposed even normally
        } else {
            // vomited -> partial absorption of first dose + a re-dose stacks on top
            double doseStacked = doseNormal * absorbedFrac + doseNormal * redoseFrac;
            cmaxStacked = doseStacked / vChild;
            if (cmaxStacked <= cmaxThreshold) regimeFlag = 1.0;  // stacked but safe
            else                              regimeFlag = 2.0;  // over-exposed from stacking
        }

        return new double[] { doseNormal, cmaxNormal, cmaxStacked, regimeFlag };
    }
}
