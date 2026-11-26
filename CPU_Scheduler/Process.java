import java.util.ArrayList;
import java.util.List;

public class Process {
    String id;
    int arrival;
    int burst;
    int priority;

    int remaining;
    int startTime = -1;
    int finishTime;
    int tier2Entry = -1;

    int effectivePriority;

    int turnaround;
    int waiting;
    int response;

    public Process(String id, int arrival, int burst, int priority) {
        this.id = id;
        this.arrival = arrival;
        this.burst = burst;
        this.priority = priority;
        this.remaining = burst;
        this.effectivePriority = priority;
    }

    public Process copy() {
        return new Process(id, arrival, burst, priority);
    }

    public static List<Process> copyList(List<Process> list) {
        List<Process> result = new ArrayList<>();
        for (Process p : list) {
            result.add(p.copy());
        }
        return result;
    }

    public void calculateStats() {
        turnaround = finishTime - arrival;
        waiting = turnaround - burst;
        response = startTime - arrival;
    }


    public static String resultsTable(List<Process> list) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-8s %-8s %-8s %-11s %-9s %-9s %-9s%n",
                "Process", "Arrival", "Finish", "Turnaround", "Waiting", "Response", "Burst"));

        double totalTurnaround = 0, totalWaiting = 0, totalResponse = 0;
        for (Process p : list) {
            p.calculateStats();
            sb.append(String.format("%-8s %-8d %-8d %-11d %-9d %-9d %-9d%n",
                    p.id, p.arrival, p.finishTime, p.turnaround, p.waiting, p.response, p.burst));
            totalTurnaround += p.turnaround;
            totalWaiting += p.waiting;
            totalResponse += p.response;
        }

        int n = list.size();
        sb.append(String.format("%nAverage Turnaround Time: %.2f time units%n", totalTurnaround / n));
        sb.append(String.format("Average Waiting Time:    %.2f time units%n", totalWaiting / n));
        sb.append(String.format("Average Response Time:   %.2f time units%n", totalResponse / n));
        return sb.toString();
    }
}