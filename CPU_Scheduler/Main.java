import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    static class TestCase {
        int q;
        int cs;
        List<Process> processes = new ArrayList<>();
    }

    static Scanner in = new Scanner(System.in);

    static int readInt(String message, int min) {
        while (true) {
            System.out.print(message);
            String line = in.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value >= min) {
                    return value;
                }
                System.out.println("  Please enter a number >= " + min + ".");
            } catch (NumberFormatException e) {
                System.out.println("  That is not a whole number, try again.");
            }
        }
    }

    static Process readProcess(int number, List<Process> alreadyEntered) {
        while (true) {
            System.out.print("Process " + number + " (name arrival burst priority): ");
            String[] parts = in.nextLine().trim().split("\\s+");
            if (parts.length != 4) {
                System.out.println("  Please type 4 values, for example: P1 0 4 2");
                continue;
            }
            try {
                String name = parts[0];
                int arrival = Integer.parseInt(parts[1]);
                int burst = Integer.parseInt(parts[2]);
                int priority = Integer.parseInt(parts[3]);
                if (arrival < 0 || burst <= 0 || priority < 0) {
                    System.out.println("  Arrival must be >= 0, burst > 0, priority >= 0.");
                    continue;
                }
                boolean duplicate = false;
                for (Process p : alreadyEntered) {
                    if (p.id.equalsIgnoreCase(name)) {
                        duplicate = true;
                    }
                }
                if (duplicate) {
                    System.out.println("  The name " + name + " is already used.");
                    continue;
                }
                return new Process(name, arrival, burst, priority);
            } catch (NumberFormatException e) {
                System.out.println("  Arrival, burst and priority must be whole numbers.");
            }
        }
    }

    public static TestCase readTestCase() {
        TestCase tc = new TestCase();
        tc.q = readInt("Time quantum Q: ", 1);
        tc.cs = readInt("Context switch time CS: ", 0);
        int n = readInt("Number of processes: ", 1);
        for (int i = 1; i <= n; i++) {
            tc.processes.add(readProcess(i, tc.processes));
        }
        return tc;
    }

    public static String runAlgorithm(TestCase tc, int algorithm) {
        StringBuilder out = new StringBuilder();
        if (algorithm == 1 || algorithm == 3) {
            out.append("========== Preemptive SJF (CS=" + tc.cs + ") ==========\n");
            out.append(new SJFScheduler().run(Process.copyList(tc.processes), tc.cs));
            out.append("\n");
        }
        if (algorithm == 2 || algorithm == 3) {
            out.append("========== ACS (Q=" + tc.q + ", CS=" + tc.cs + ") ==========\n");
            out.append(new ACSScheduler().run(Process.copyList(tc.processes), tc.cs, tc.q));
            out.append("\n");
        }
        return out.toString();
    }

    public static void main(String[] args) {
        System.out.println("--- CPU Scheduling Simulator ---");
        while (true) {
            System.out.println("\n1. Enter a new test case");
            System.out.println("0. Exit");
            int choice = readInt("Choice: ", 0);
            if (choice == 0) {
                break;
            }
            if (choice != 1) {
                System.out.println("Invalid choice.");
                continue;
            }

            TestCase tc = readTestCase();

            System.out.println("\nAlgorithm: 1) SJF  2) ACS  3) Both");
            int algorithm = readInt("Choice: ", 1);
            if (algorithm > 3) {
                System.out.println("Invalid choice.");
                continue;
            }
            System.out.println();
            System.out.println(runAlgorithm(tc, algorithm));
        }

        System.out.println("Bye!");
    }
}
