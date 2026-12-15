package Models.java;
import java.util.*;

public class TestHarnessMerge {

    // Simple PNode for testing
    static class PNode {
        int stage;
        double prob;
        double[] prefix;
        double[] output;

        PNode(int stage, double prob, double[] prefix) {
            this.stage = stage;
            this.prob = prob;
            this.prefix = prefix;
            this.output = prefix.clone();
        }

        @Override
        public String toString() {
            return "PNode(stage=" + stage +
                   ", prob=" + prob +
                   ", prefix=" + Arrays.toString(prefix) + ")";
        }
    }

    // Equivalence: same length, same number of heads
    static PrefixEquivalence eq = (p1, p2) -> {
        if (p1.length != p2.length) return false;
        int h1 = 0, h2 = 0;
        for (double v : p1) if (v == 1.0) h1++;
        for (double v : p2) if (v == 1.0) h2++;
        return h1 == h2;
    };

    // Your requested merge function
    static ArrayList<PNode> mergeChildIntoNewFront(PNode child,
                                                   List<PNode> current,
                                                   int depth) {

        ArrayList<PNode> copyFront = new ArrayList<>();
        boolean merged = false;

        for (PNode rep : current) {

            if (eq.equivalent(rep.prefix, child.prefix)) {

                double newProb = rep.prob + child.prob;

                copyFront.add(new PNode(
                        depth,
                        newProb,
                        rep.prefix.clone()
                ));

                merged = true;

            } else {
                copyFront.add(new PNode(
                        rep.stage,
                        rep.prob,
                        rep.prefix.clone()
                ));
            }
        }

        if (!merged) {
            copyFront.add(new PNode(
                    child.stage,
                    child.prob,
                    child.prefix.clone()
            ));
        }

        return copyFront;
    }

    // Utility: compare lists
    static boolean same(List<PNode> a, List<PNode> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            PNode x = a.get(i);
            PNode y = b.get(i);
            if (x.prob != y.prob) return false;
            if (!Arrays.equals(x.prefix, y.prefix)) return false;
        }
        return true;
    }

    // ------------------------------------------------------------
    // TEST CASES
    // ------------------------------------------------------------
    public static void main(String[] args) {

        int depth = 3;

        // Test 1: merging into empty list
        {
            List<PNode> current = new ArrayList<>();
            PNode child = new PNode(depth, 0.5, new double[]{1,0,1});

            List<PNode> out = mergeChildIntoNewFront(child, current, depth);

            List<PNode> expected = Arrays.asList(
                    new PNode(depth, 0.5, new double[]{1,0,1})
            );

            System.out.println("Test 1: " + (same(out, expected) ? "PASS" : "FAIL"));
            System.out.println(out);
        }

        // Test 2: merge with equivalent prefix
        {
            List<PNode> current = Arrays.asList(
                    new PNode(depth, 0.3, new double[]{1,0,1})
            );

            PNode child = new PNode(depth, 0.4, new double[]{0,1,1}); // same heads=2

            List<PNode> out = mergeChildIntoNewFront(child, current, depth);

            List<PNode> expected = Arrays.asList(
                    new PNode(depth, 0.7, new double[]{1,0,1})
            );

            System.out.println("Test 2: " + (same(out, expected) ? "PASS" : "FAIL"));
            System.out.println(out);
        }

        // Test 3: no merge (different head count)
        {
            List<PNode> current = Arrays.asList(
                    new PNode(depth, 0.3, new double[]{1,0,1})
            );

            PNode child = new PNode(depth, 0.4, new double[]{0,0,1}); // heads=1

            List<PNode> out = mergeChildIntoNewFront(child, current, depth);

            List<PNode> expected = Arrays.asList(
                    new PNode(depth, 0.3, new double[]{1,0,1}),
                    new PNode(depth, 0.4, new double[]{0,0,1})
            );

            System.out.println("Test 3: " + (same(out, expected) ? "PASS" : "FAIL"));
            System.out.println(out);
        }

        // Test 4: multiple reps, merge into correct one
        {
            List<PNode> current = Arrays.asList(
                    new PNode(depth, 0.2, new double[]{1,1,0}), // heads=2
                    new PNode(depth, 0.5, new double[]{0,0,1})  // heads=1
            );

            PNode child = new PNode(depth, 0.3, new double[]{1,0,1}); // heads=2

            List<PNode> out = mergeChildIntoNewFront(child, current, depth);

            List<PNode> expected = Arrays.asList(
                    new PNode(depth, 0.5, new double[]{1,1,0}), // 0.2 + 0.3
                    new PNode(depth, 0.5, new double[]{0,0,1})
            );

            System.out.println("Test 4: " + (same(out, expected) ? "PASS" : "FAIL"));
            System.out.println(out);
        }
    }
}
