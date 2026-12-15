package Models.java;
public class DiscreteVariable {
    public final String name;
    public final double[] values;
    public final double[] probs;

    public DiscreteVariable(String name, double[] values, double[] probs) {
        this.name   = name;
        this.values = values;
        this.probs  = normalize(probs);
    }
    
    public double[]  normalize(double[] probs) {
    	double sum = 0;
    	for (double p: probs)sum += p;
    	for (int i=0;i<probs.length;i++)probs[i] /= sum;
    	return probs;
    }
}
