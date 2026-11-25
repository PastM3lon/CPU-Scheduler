import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class ACSScheduler {

    private List<Process> sorted;      // all processes sorted by arrival time
    private int next;                  // index of the next process that has not arrived yet
    private Queue<Process> tier1;
    private List<Process> tier2;
    private int time;                  // current time
    private StringBuilder log;

    public String run(List<Process> list, int cs, int q) {
        sorted = new ArrayList<>(list);
        sorted.sort((a, b) -> Integer.compare(a.arrival, b.arrival));
        next = 0;
        tier1 = new LinkedList<>();
        tier2 = new ArrayList<>();
        time = 0;
        log = new StringBuilder();

        Process lastProcess = null;
        int finished = 0; // # of finished processes
        int busyTime = 0; // time spent executing

        while (finished < list.size()) {
            addArrivals();

            // choose who runs next
            Process current;
            boolean fromTier1;
            if (!tier1.isEmpty()) {
                current = tier1.poll();
                fromTier1 = true;
            } else if (!tier2.isEmpty()) {
                current = pickFromTier2();
                tier2.remove(current);
                fromTier1 = false;
            } else {
                // the CPU is idle until the next process arrives
                int arrivalTime = sorted.get(next).arrival;
                log.append(String.format("%3d-%-3d idle%n", time, arrivalTime));
                time = arrivalTime;
                lastProcess = null;     // no context switch after being idle
                continue;
            }

            // context switch
            if (lastProcess != null && lastProcess != current && cs > 0) {
                log.append(String.format("%3d-%-3d context switch %s -> %s%n", time, time + cs, lastProcess.id, current.id));
                time += cs;
                addArrivals();
            }

            // 3) run the process
            if (current.startTime == -1) {
                current.startTime = time;
            }

            int execution_time;
            if (fromTier1) {
                execution_time = Math.min(q, current.remaining);
            } else {
                execution_time = current.remaining;
            }
            int start = time;
            time += execution_time;
            busyTime += execution_time;
            current.remaining -= execution_time;
            addArrivals();              // processes that arrived while it was running

            String tier = fromTier1 ? "Tier 1" : "Tier 2";
            if (current.remaining == 0) {
                current.finishTime = time;
                finished++;
                log.append(String.format("%3d-%-3d %s (%s) finished%n", start, time, current.id, tier));
            } else {
                current.tier2Entry = time;
                tier2.add(current);
                log.append(String.format("%3d-%-3d %s (%s) used the full quantum -> demoted to Tier 2 (remaining %d)%n",
                        start, time, current.id, tier, current.remaining));
            }
            lastProcess = current;
        }

        log.append("\n");
        log.append(Process.resultsTable(list));
        log.append(String.format("CPU utilization:         %.1f%%%n", 100.0 * busyTime / time));
        return log.toString();
    }

    private void addArrivals() {
        while (next < sorted.size() && sorted.get(next).arrival <= time) {
            tier1.add(sorted.get(next));
            next++;
        }
    }

    private Process pickFromTier2() {
        Process best = tier2.get(0);
        for (Process p : tier2) {
            if (p.priority < best.priority) {
                best = p;
            }
        }
        return best;
    }
}