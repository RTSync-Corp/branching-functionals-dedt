package Models.java;

import java.io.*;
import java.util.*;
import java.util.List;

import org.jfree.chart.*;
import org.jfree.chart.plot.*;
import org.jfree.chart.renderer.xy.*;
import org.jfree.data.xy.*;
import org.jfree.chart.axis.*;
import org.jfree.chart.title.TextTitle;
import java.awt.*;

public class WeibullPlotter {
	static String folder = System.getProperty("user.dir") + File.separator;
	static String foldertxt = folder + "src\\Models\\txt"+ File.separator;
	static String folderpes = folder + "src\\Models\\pes"+ File.separator;
	static String folderses = folder + "src\\Models\\ses"+ File.separator;
    static String base_url = "https://firesim.cs.gsu.edu";
    // ------------------------------------------------------------
    // Data structure for long-format rows
    // ------------------------------------------------------------
    public static class Row {
        public double k;
        public int G;
        public String method;
        public double meanErr;
        public double varErr;
        public double timeMs;

        public Row(double k, int G, String method,
                   double meanErr, double varErr, double timeMs) {
            this.k = k;
            this.G = G;
            this.method = method;
            this.meanErr = meanErr;
            this.varErr = varErr;
            this.timeMs = timeMs;
        }
    }

    // ------------------------------------------------------------
    // Load CSV (long-format)
    // ------------------------------------------------------------
    public static List<Row> loadCSV(String filename) {
        List<Row> rows = new ArrayList<Row>();

        try {
            File f = new File(filename);
            System.out.println("Attempting to load CSV: " + f.getAbsolutePath());

            BufferedReader br = new BufferedReader(new FileReader(f));
            String line;

            // --- Skip blank lines and BOM ---
            line = br.readLine();
            while (line != null && line.trim().isEmpty()) {
                line = br.readLine();
            }

            // --- Skip header ---
            line = br.readLine();

            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] parts = line.split(",");

                if (parts.length < 6) {
                    System.err.println("Malformed CSV line: " + line);
                    continue;
                }

                double k = Double.parseDouble(parts[0]);
                int G = Integer.parseInt(parts[1]);
                String method = parts[2];
                double meanErr = Double.parseDouble(parts[3]);
                double varErr = Double.parseDouble(parts[4]);
                double timeMs = Double.parseDouble(parts[5]);

                rows.add(new Row(k, G, method, meanErr, varErr, timeMs));
            }

            br.close();

        } catch (Exception e) {
            System.err.println("Error loading CSV: " + e);
            e.printStackTrace();
        }

        return rows;   // never null
    }

    // ------------------------------------------------------------
    // Create XY dataset for a given metric
    // ------------------------------------------------------------
    public static XYSeriesCollection makeDataset(List<Row> rows,
                                                 String metric,
                                                 double kValue) {

        XYSeries para = new XYSeries("ParaDEVS");
        XYSeries mc   = new XYSeries("MC");

        for (Row r : rows) {
            if (r.k == kValue) {
                double y = 0;
                if (metric.equals("meanErr")) y = r.meanErr;
                else if (metric.equals("varErr")) y = r.varErr;
                else if (metric.equals("timeMs")) y = r.timeMs;

                if (r.method.equals("ParaDEVS"))
                    para.add(r.G, y);
                else
                    mc.add(r.G, y);
            }
        }

        XYSeriesCollection ds = new XYSeriesCollection();
        ds.addSeries(para);
        ds.addSeries(mc);
        return ds;
    }

    // ------------------------------------------------------------
    // Create speedup dataset
    // ------------------------------------------------------------
    public static XYSeriesCollection makeSpeedupDataset(List<Row> rows,
                                                        double kValue) {

        XYSeries speed = new XYSeries("Speedup (MC / ParaDEVS)");

        // group by G
        Map<Integer, Double> paraTimes = new HashMap<Integer, Double>();
        Map<Integer, Double> mcTimes   = new HashMap<Integer, Double>();

        for (Row r : rows) {
            if (r.k == kValue) {
                if (r.method.equals("ParaDEVS"))
                    paraTimes.put(r.G, r.timeMs);
                else
                    mcTimes.put(r.G, r.timeMs);
            }
        }

//        for (Integer G : paraTimes.keySet()) {
//            if (mcTimes.containsKey(G)) {
//                double speedup = mcTimes.get(G) / paraTimes.get(G);
//                speed.(G, speedup);
//            }
//        }

        XYSeriesCollection ds = new XYSeriesCollection();
        ds.addSeries(speed);
        return ds;
    }

    // ------------------------------------------------------------
    // Plot helper
    // ------------------------------------------------------------
    public static void makePlot(XYSeriesCollection ds,
                                String title,
                                String xLabel,
                                String yLabel,
                                String filename,
                                boolean loglog) throws Exception {

        JFreeChart chart = ChartFactory.createXYLineChart(
                title, xLabel, yLabel, ds,
                PlotOrientation.VERTICAL, true, true, false);

        XYPlot plot = chart.getXYPlot();
        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();

        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesShapesVisible(1, true);

        plot.setRenderer(renderer);

        if (loglog) {
            plot.setDomainAxis(new LogAxis(xLabel));
            plot.setRangeAxis(new LogAxis(yLabel));
        }

        chart.addSubtitle(new TextTitle("Generated by MS4 Me Java 8"));

        ChartUtilities.saveChartAsPNG(new File(filename), chart, 900, 600);
    }

    // ------------------------------------------------------------
    // Main: generate all plots
    // ------------------------------------------------------------
    public static void main(String[] args) throws Exception {

        List<Row> rows = loadCSV(foldertxt+"Book3.csv");

        double[] kValues = {0.50, 1.00, 1.50, 3.00};

        for (double k : kValues) {

            // Mean error (log-log)
            makePlot(
                makeDataset(rows,foldertxt+ "meanErr", k),
                "Mean Error vs G (k=" + k + ")",
                "G", "Mean Error",
                "meanErr_k" + k + ".png",
                true
            );

            // Variance error (log-log)
            makePlot(
                makeDataset(rows, foldertxt+"varErr", k),
                "Variance Error vs G (k=" + k + ")",
                "G", "Variance Error",
                "varErr_k" + k + ".png",
                true
            );

            // Runtime (linear)
            makePlot(
                makeDataset(rows,foldertxt+ "timeMs", k),
                "Runtime vs G (k=" + k + ")",
                "G", "Time (ms)",
                "runtime_k" + k + ".png",
                false
            );

            // Speedup
//            makePlot(
//                makeSpeedupDataset(rows, k),
//                "ParaDEVS Speedup vs G (k=" + k + ")",
//                "G", "Speedup (MC / ParaDEVS)",
//                "speedup_k" + k + ".png",
//                false
//            );
        }

        System.out.println("All plots generated.");
    }
}
