package Models.java;

import java.util.*;

public class ComputationGraph {

	private FunctionalMapping functional;

	// Input variable structures
	private String[] varNames;
	private double[][] varValues;
	private double[][] varProbs;
	private int numVariables;

	// Merged safe outputs: key = output tuple string, value = probability
	private Map<String, Double> mergedOutputs = new LinkedHashMap<>();

	// Full SafetyRecommendationOutcome distribution (0,1,2) BEFORE pruning
	private double[] SafetyRecommendationProbs = new double[3];

	// ------------------------------------------------------------
	// Set functional
	// ------------------------------------------------------------
	public void setFunctional(FunctionalMapping f) {
		this.functional = f;
	}

	// ------------------------------------------------------------
	// Load discrete variables in functional-defined order
	// ------------------------------------------------------------
	public void loadDiscreteVariables(Map<String, DiscreteVariable> map) {

		if (functional == null) {
			throw new RuntimeException("FunctionalMapping must be set before loading variables.");
		}

		String[] expectedNames = functional.getInputNames();
		int M = expectedNames.length;

		this.varNames = new String[M];
		this.varValues = new double[M][];
		this.varProbs = new double[M][];
		this.numVariables = M;

		for (int i = 0; i < M; i++) {
			String name = expectedNames[i];
			DiscreteVariable dv = map.get(name);
			if (dv == null) {
				throw new RuntimeException("Missing input variable: " + name);
			}
			varNames[i] = dv.name;
			varValues[i] = dv.values;
			varProbs[i] = dv.probs;
		}
	}

	// ------------------------------------------------------------
	// Run full branch expansion with merging + pruning
	// ------------------------------------------------------------
	public void runBranchExpansion() {

		if (functional == null) {
			throw new RuntimeException("FunctionalMapping not set.");
		}
		if (varValues == null) {
			throw new RuntimeException("Discrete variables not loaded.");
		}

		double[] currentInputs = new double[numVariables];
		expandRecursive(0, 1.0, currentInputs);
	}

	// ------------------------------------------------------------
	// Recursive expansion
	// ------------------------------------------------------------
	private void expandRecursive(int depth, double prefixProb, double[] currentInputs) {

		if (depth == numVariables) {

			double[] outputs = functional.compute(currentInputs);
			double SafetyRecommendation = outputs[outputs.length - 1]; // last output = SafetyRecommendationOutcome

			// ALWAYS record SafetyRecommendation probability (0,1,2)
			if (SafetyRecommendation == 0.0)
				SafetyRecommendationProbs[0] += prefixProb;
			else if (SafetyRecommendation == 1.0)
				SafetyRecommendationProbs[1] += prefixProb;
			else if (SafetyRecommendation == 2.0)
				SafetyRecommendationProbs[2] += prefixProb;

			// PRUNING: remove unsafe branches from merged safe-output space
			if (SafetyRecommendation == 2.0) {
				return;
			}

			// MERGING: combine identical safe output tuples
			String key = tupleKey(outputs);
			mergedOutputs.put(key, mergedOutputs.getOrDefault(key, 0.0) + prefixProb);

			return;
		}

		double[] vals = varValues[depth];
		double[] probs = varProbs[depth];

		for (int i = 0; i < vals.length; i++) {
			double newProb = prefixProb * probs[i];
			currentInputs[depth] = vals[i];
			expandRecursive(depth + 1, newProb, currentInputs);
		}
	}

	public void runBranchExpansionPlain() {

		if (functional == null) {
			throw new RuntimeException("FunctionalMapping not set.");
		}
		if (varValues == null) {
			throw new RuntimeException("Discrete variables not loaded.");
		}

		double[] currentInputs = new double[numVariables];
		expandRecursivePlain(0, 1.0, currentInputs);
	}

	private void expandRecursivePlain(int depth, double prefixProb, double[] currentInputs) {

		if (depth == numVariables) {

			double[] outputs = functional.compute(currentInputs);

			// MERGING: combine identical safe output tuples
			String key = tupleKey(outputs);
			mergedOutputs.put(key, mergedOutputs.getOrDefault(key, 0.0) + prefixProb);

			return;
		}

		double[] vals = varValues[depth];
		double[] probs = varProbs[depth];

		for (int i = 0; i < vals.length; i++) {
			double newProb = prefixProb * probs[i];
			currentInputs[depth] = vals[i];
			expandRecursivePlain(depth + 1, newProb, currentInputs);
		}
	}

	// ------------------------------------------------------------
	// Convert output tuple to string key
	// ------------------------------------------------------------
	private String tupleKey(double[] outputs) {
		StringBuilder sb = new StringBuilder();
		for (double d : outputs) {
			sb.append(String.format("%.6f", d)).append("|");
		}
		return sb.toString();
	}

	// ------------------------------------------------------------
	// Extract merged output distributions (values only)
	// ------------------------------------------------------------
	public Map<String, double[]> getOutputDistributions() {

		Map<String, double[]> result = new LinkedHashMap<>();

		String[] outNames = functional.getOutputNames();
		int m = outNames.length;

		double[][] perVar = new double[m][mergedOutputs.size()];

		int idx = 0;
		for (String key : mergedOutputs.keySet()) {
			String[] toks = key.split("\\|");
			for (int j = 0; j < m; j++) {
				perVar[j][idx] = Double.parseDouble(toks[j]);
			}
			idx++;
		}

		for (int j = 0; j < m; j++) {
			result.put(outNames[j], perVar[j]);
		}

		return result;
	}

	// ------------------------------------------------------------
	// Extract merged probabilities
	// ------------------------------------------------------------
	public Map<String, double[]> getOutputProbabilities() {

		Map<String, double[]> result = new LinkedHashMap<>();

		String[] outNames = functional.getOutputNames();
		int m = outNames.length;

		double[] probs = new double[mergedOutputs.size()];
		int idx = 0;
		for (double p : mergedOutputs.values()) {
			probs[idx++] = p;
		}

		for (String name : outNames) {
			result.put(name, probs);
		}

		return result;
	}

	public double[] displayOutputDistribution(String varname) {

		double[] result = new double[mergedOutputs.size()];

		String[] outNames = functional.getOutputNames();
		int m = outNames.length;

		double[][] perVar = new double[m][mergedOutputs.size()];

		int idx = 0;
		for (String key : mergedOutputs.keySet()) {
			String[] toks = key.split("\\|");
			for (int j = 0; j < m; j++) {
				if (!outNames[j].equals(varname))
					continue;
				perVar[j][idx] = Double.parseDouble(toks[j]);
				// System.out.println( Double.parseDouble(toks[j]));
				result[idx] = Double.parseDouble(toks[j]);
			}
			idx++;
		}

		return result;
	}

	public double[] displayOutputProbability(String name) {

		double[] result = new double[mergedOutputs.size()];

		String[] outNames = functional.getOutputNames();
		int m = outNames.length;

		double[] probs = new double[mergedOutputs.size()];
		int idx = 0;
		for (double p : mergedOutputs.values()) {
			probs[idx++] = p;
		}

		for (String nm : outNames) {
			if (!nm.equals(name))
				continue;
			result = probs;
		}

		return result;
	}

	public String displayOutputDistributions() {
		String res = "";
		for (String s : functional.getOutputNames()) {
			res += "\nOutput Variable: " + s + ": ";
			for (double d : displayOutputDistribution(s)) {
				res += d + ",";
			}
			res += "\n";
			for (double d : displayOutputProbability(s)) {
				res += d + ",";
			}
		}
		return res;
	}

	public double mean(String var) {
		double m = 0.0;
		double[] dd = displayOutputDistribution(var);
		for (int t = 0; t <dd.length; t++) {
			double v = dd[t];
			double p = displayOutputProbability(var)[t];
			m += v * p;
		}
		return m;
	}

	public double std(String var, double mean) {
		double sq = 0.0;
		for (int t = 0; t < displayOutputDistribution(var).length; t++) {
			double v = displayOutputDistribution(var)[t];
			double diff = v - mean;
			double p = displayOutputProbability(var)[t];
			sq += diff * diff * p;
		}
		return Math.sqrt(sq);
	}

	public String displayMeanStd(String var) {
		String s = "";
		double d = mean(var);
	    s+="Mean "+ d;
	    s+=", Std "+ std(var,d);
		return s;
	}
	public String displayMeanStd() {
		String[] vars = this.functional.getOutputNames();
		String s = "";
		for (String v: vars) {
			s += " "+v+": "+displayMeanStd(v);
		}
		return s;
	}
	// ------------------------------------------------------------
	// Full SafetyRecommendationOutcome distribution (0,1,2)
	// ------------------------------------------------------------
	public double[] getSafetyRecommendationOutcomeDistribution() {
		return Arrays.copyOf(SafetyRecommendationProbs, 3);
	}
	// ============================================================================
	// Statistical Helper Methods for Output Variables
	// ============================================================================

	/**
	 * Returns sorted (value, probability) pairs for the given output variable.
	 */
	public List<double[]> getSortedDistribution(String var) {
	    double[] dist  = displayOutputDistribution(var);
	    double[] probs = displayOutputProbability(var);

	    List<double[]> rows = new ArrayList<>();
	    for (int i = 0; i < dist.length; i++) {
	        rows.add(new double[]{ dist[i], probs[i] });
	    }

	    rows.sort(Comparator.comparingDouble(a -> a[0]));
	    return rows;
	}

	/**
	 * Computes the CDF for the given output variable.
	 */
	public double[] computeCDF(String var) {
	    List<double[]> rows = getSortedDistribution(var);
	    double[] cdf = new double[rows.size()];

	    double sum = 0.0;
	    for (int i = 0; i < rows.size(); i++) {
	        sum += rows.get(i)[1];
	        cdf[i] = sum;
	    }
	    return cdf;
	}

	/**
	 * Computes the q-quantile (0 ≤ q ≤ 1) for the given output variable.
	 */
	public double quantile(String var, double q) {
	    List<double[]> rows = getSortedDistribution(var);
	    double[] cdf = computeCDF(var);

	    for (int i = 0; i < rows.size(); i++) {
	        if (cdf[i] >= q) {
	            return rows.get(i)[0];
	        }
	    }
	    return rows.get(rows.size() - 1)[0];  // fallback: max
	}

	/**
	 * Median = quantile(0.5)
	 */
	public double median(String var) {
	    return quantile(var, 0.5);
	}

	/**
	 * Returns mode as {value, probability}.
	 */
	public double[] mode(String var) {
	    double[] dist  = displayOutputDistribution(var);
	    double[] probs = displayOutputProbability(var);

	    int modeIndex = 0;
	    for (int i = 1; i < probs.length; i++) {
	        if (probs[i] > probs[modeIndex]) {
	            modeIndex = i;
	        }
	    }

	    return new double[]{ dist[modeIndex], probs[modeIndex] };
	}

	/**
	 * Returns minimum value and its probability.
	 */
	public double[] minValue(String var) {
	    List<double[]> rows = getSortedDistribution(var);
	    double value = rows.get(0)[0];
	    double prob  = rows.get(0)[1];
	    return new double[]{ value, prob };
	}

	/**
	 * Returns maximum value and its probability.
	 */
	public double[] maxValue(String var) {
	    List<double[]> rows = getSortedDistribution(var);
	    double value = rows.get(rows.size() - 1)[0];
	    double prob  = rows.get(rows.size() - 1)[1];
	    return new double[]{ value, prob };
	}

	/**
	 * Returns sum of probabilities for the given output variable.
	 */
	public double probabilitySum(String var) {
	    double[] probs = displayOutputProbability(var);
	    double sum = 0.0;
	    for (double p : probs) sum += p;
	    return sum;
	}

	/**
	 * Checks whether probability sum is numerically equal to 1.
	 */
	public boolean probabilitySumIsOne(String var) {
	    double sum = probabilitySum(var);
	    return (sum > 0.999999 && sum < 1.000001);
	}

	/**
	 * Verifies that min/max values match the actual distribution.
	 */
	public boolean verifyMinMax(String var) {
	    double[] dist = displayOutputDistribution(var);

	    double computedMin = Arrays.stream(dist).min().getAsDouble();
	    double computedMax = Arrays.stream(dist).max().getAsDouble();

	    double[] minPair = minValue(var);
	    double[] maxPair = maxValue(var);

	    return (computedMin == minPair[0] && computedMax == maxPair[0]);
	}
	// ============================================================================
	// Array Printing Helpers (1D, 2D, 3D)
	// ============================================================================

	/**
	 * Prints a 1D array of doubles.
	 */
	public void printArray1D(double[] arr) {
	    System.out.print("[ ");
	    for (int i = 0; i < arr.length; i++) {
	        System.out.printf("%.6f", arr[i]);
	        if (i < arr.length - 1) System.out.print(", ");
	    }
	    System.out.println(" ]");
	}

	/**
	 * Prints a 2D array of doubles.
	 */
	public void printArray2D(double[][] arr) {
	    System.out.println("[");
	    for (int i = 0; i < arr.length; i++) {
	        System.out.print("  [ ");
	        for (int j = 0; j < arr[i].length; j++) {
	            System.out.printf("%.6f", arr[i][j]);
	            if (j < arr[i].length - 1) System.out.print(", ");
	        }
	        System.out.println(" ]");
	    }
	    System.out.println("]");
	}

	/**
	 * Prints a 3D array of doubles.
	 */
	public void printArray3D(double[][][] arr) {
	    System.out.println("[");
	    for (int i = 0; i < arr.length; i++) {
	        System.out.println("  [");
	        for (int j = 0; j < arr[i].length; j++) {
	            System.out.print("    [ ");
	            for (int k = 0; k < arr[i][j].length; k++) {
	                System.out.printf("%.6f", arr[i][j][k]);
	                if (k < arr[i][j].length - 1) System.out.print(", ");
	            }
	            System.out.println(" ]");
	        }
	        System.out.println("  ]");
	    }
	    System.out.println("]");
	}

	/**
	 * Generic dispatcher: prints 1D, 2D, or 3D arrays automatically.
	 */
	public void printArray(Object arr) {
	    if (arr instanceof double[]) {
	        printArray1D((double[]) arr);
	    } else if (arr instanceof double[][]) {
	        printArray2D((double[][]) arr);
	    } else if (arr instanceof double[][][]) {
	        printArray3D((double[][][]) arr);
	    } else {
	        System.out.println("Unsupported array type: " + arr.getClass());
	    }
	}
	// ============================================================================
	// Horizontal Pair Printing Helper
	// ============================================================================

	/**
	 * Prints (value, probability) pairs in one horizontal line.
	 */
	public void printValueProb(String var) {
	    double[] dist  = displayOutputDistribution(var);
	    double[] probs = displayOutputProbability(var);

	    System.out.print(var + " (value,prob):  ");
	    for (int i = 0; i < dist.length; i++) {
	        System.out.printf("[%.6f, %.6f]  ", dist[i], probs[i]);
	    }
	    System.out.println();
	}

	/**
	 * Prints (value, probability, CDF) triples in one horizontal line.
	 */
	public void printValueProbCDF(String var) {
	    List<double[]> rows = getSortedDistribution(var);
	    double[] cdf = computeCDF(var);

	    System.out.print(var + " (value,prob,cdf):  ");
	    for (int i = 0; i < rows.size(); i++) {
	        double value = rows.get(i)[0];
	        double prob  = rows.get(i)[1];
	        double cdfv  = cdf[i];
	        System.out.printf("[%.6f, %.6f, %.6f]  ", value, prob, cdfv);
	    }
	    System.out.println();
	}

	/**
	 * Prints only the CDF values horizontally.
	 */
	public void printCDF(String var) {
	    double[] cdf = computeCDF(var);

	    System.out.print(var + " CDF:  ");
	    for (int i = 0; i < cdf.length; i++) {
	        System.out.printf("%.6f  ", cdf[i]);
	    }
	    System.out.println();
	}

}
