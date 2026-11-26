import java.util.List;

public class AgingManager {

    private static final int AGING_INTERVAL = 4;


    public static Process getHighestPriorityProcess(
            List<Process> tier2,
            int currentTime
    ) {

        updatePriorities(tier2, currentTime);

        Process best = tier2.get(0);

        for (Process p : tier2) {

            if (p.effectivePriority < best.effectivePriority) {
                best = p;
            }
        }

        return best;
    }

    public static void updatePriorities(
            List<Process> tier2,
            int currentTime
    ) {

        for (Process p : tier2) {

            if (p.tier2Entry != -1) {

                p.effectivePriority =
                        calculateEffectivePriority(p, currentTime);
            }
        }
    }

    public static int calculateEffectivePriority(
            Process process,
            int currentTime
    ) {

        int waitingTime = currentTime - process.tier2Entry;

        int agingSteps = waitingTime / AGING_INTERVAL;

        return process.priority - agingSteps;
    }

    public static String describeAging(List<Process> tier2, int currentTime) {
    StringBuilder sb = new StringBuilder();
    for (Process p : tier2) {
        int waited = currentTime - p.tier2Entry;
        int steps = waited / AGING_INTERVAL;
        int effective = p.priority - steps;
        sb.append(String.format(
            "      %s: Waited from T=%d to T=%d (%d units). Aging: floor(%d/%d)=%d. Effective Priority = %d - %d = %d%n",
            p.id, p.tier2Entry, currentTime, waited,
            waited, AGING_INTERVAL, steps,
            p.priority, steps, effective));
    }
    return sb.toString();
}

    
}
