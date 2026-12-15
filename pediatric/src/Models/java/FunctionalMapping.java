package Models.java;
public interface FunctionalMapping {

    /**
     * Compute F(inputs) -> outputs.
     */
    double[] compute(double[] inputs);

    /**
     * Names of input variables, in order.
     */
    String[] getInputNames();

    /**
     * Names of output variables, in order.
     */
    String[] getOutputNames();
}
