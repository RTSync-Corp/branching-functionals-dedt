package Models.java;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class InputVariableLoader {

    public static Map<String, DiscreteVariable> load(String path) throws IOException {
        List<String> lines = Files.readAllLines(Paths.get(path));
        if (!lines.isEmpty() && lines.get(0).trim().startsWith("Variable")) {
            return loadCSV(lines);
        } else {
            return loadBlockFormat(lines);
        }
    }

    private static Map<String, DiscreteVariable> loadBlockFormat(List<String> lines) {
        Map<String, DiscreteVariable> map = new LinkedHashMap<>();

        String currentName = null;
        double[] currentValues = null;
        double[] currentProbs  = null;

        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            if (!line.contains(":")) {
                if (currentName != null && currentValues != null && currentProbs != null) {
                    map.put(currentName, new DiscreteVariable(currentName, currentValues, currentProbs));
                }
                currentName   = line;
                currentValues = null;
                currentProbs  = null;
            } else if (line.startsWith("values:")) {
                currentValues = parseList(line.substring(7));
            } else if (line.startsWith("probs:")) {
                currentProbs = parseList(line.substring(6));
            }
        }

        if (currentName != null && currentValues != null && currentProbs != null) {
            map.put(currentName, new DiscreteVariable(currentName, currentValues, currentProbs));
        }

        validate(map);
        return map;
    }

    private static Map<String, DiscreteVariable> loadCSV(List<String> lines) {
        Map<String, DiscreteVariable> map = new LinkedHashMap<>();

        for (int i = 1; i < lines.size(); i++) {
            String raw = lines.get(i).trim();
            if (raw.isEmpty()) continue;

            String[] parts = raw.split(",", 3);
            if (parts.length < 3) continue;

            String name   = parts[0].trim();
            double[] vals = parseList(parts[1].replace("\"", ""));
            double[] probs = parseList(parts[2].replace("\"", ""));

            map.put(name, new DiscreteVariable(name, vals, probs));
        }

        validate(map);
        return map;
    }

    private static double[] parseList(String s) {
        s = s.replace(",", " ").trim();
        String[] toks = s.split("\\s+");
        double[] arr = new double[toks.length];
        for (int i = 0; i < toks.length; i++) {
            arr[i] = Double.parseDouble(toks[i]);
        }
        return arr;
    }

    private static void validate(Map<String, DiscreteVariable> map) {
        for (DiscreteVariable dv : map.values()) {
            if (dv.values.length != dv.probs.length) {
                throw new RuntimeException("Mismatch values/probs for " + dv.name);
            }
            double sum = 0.0;
            for (double p : dv.probs) sum += p;
            if (Math.abs(sum - 1.0) > 1e-6) {
                throw new RuntimeException("Probabilities for " + dv.name +
                    " do not sum to 1.0 (sum=" + sum + ")");
            }
        }
    }
}
