import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExperimentRunner {

    static class TestData {
        String name;
        List<Process> processes = new ArrayList<>();
    }

    public static TestData loadTestCase(File file) throws Exception {
        TestData data = new TestData();
        data.name = file.getName().replace(".txt", "");
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                if (parts.length == 4 && !parts[0].equalsIgnoreCase("Q") && !parts[0].equalsIgnoreCase("CS")) {
                    data.processes.add(new Process(
                            parts[0],
                            Integer.parseInt(parts[1]),
                            Integer.parseInt(parts[2]),
                            Integer.parseInt(parts[3])
                    ));
                }
            }
        }
        return data;
    }

    public static double[] parseMetrics(String output) {
        double avgTurnaround = extractValue(output, "Average Turnaround Time:\\s*([0-9.]+)");
        double avgWaiting = extractValue(output, "Average Waiting Time:\\s*([0-9.]+)");
        return new double[]{avgTurnaround, avgWaiting};
    }

    private static double extractValue(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        if (m.find()) {
            return Double.parseDouble(m.group(1));
        }
        return 0.0;
    }

    public static void main(String[] args) throws Exception {
        File testDir = new File("testcases");
        String[] testFiles = {"test1.txt", "test2.txt", "test3.txt", "test4.txt"};
        int[] qValues = {1, 2, 3, 4, 6};
        int[] csValues = {0, 1, 2, 3};

        System.out.println("TestCase,Algorithm,Q,CS,AvgWaiting,AvgTurnaround");

        try (PrintWriter pw = new PrintWriter(new FileWriter("experiment_results.csv"))) {
            pw.println("TestCase,Algorithm,Q,CS,AvgWaiting,AvgTurnaround");

            for (String fileName : testFiles) {
                File f = new File(testDir, fileName);
                if (!f.exists()) {
                    continue;
                }
                TestData tc = loadTestCase(f);

                for (int cs : csValues) {
                    String sjfOut = new SJFScheduler().run(Process.copyList(tc.processes), cs);
                    double[] sjfStats = parseMetrics(sjfOut);
                    String sjfRow = String.format("%s,SJF,0,%d,%.2f,%.2f",
                            tc.name, cs, sjfStats[1], sjfStats[0]);
                    System.out.println(sjfRow);
                    pw.println(sjfRow);

                    for (int q : qValues) {
                        String acsOut = new ACSScheduler().run(Process.copyList(tc.processes), cs, q);
                        double[] acsStats = parseMetrics(acsOut);
                        String acsRow = String.format("%s,ACS,%d,%d,%.2f,%.2f",
                                tc.name, q, cs, acsStats[1], acsStats[0]);
                        System.out.println(acsRow);
                        pw.println(acsRow);
                    }
                }
            }
        }
    }
}
