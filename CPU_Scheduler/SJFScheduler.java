import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SJFScheduler
{

    private List<Process> sorted;
    private int next;
    private List<Process> ready;
    private int time;
    private StringBuilder log;

    public String run(List<Process> list, int cs)
    {
        sorted = new ArrayList<>(list);
        sorted.sort(Comparator.comparingInt((Process p) -> p.arrival)
                .thenComparing(p -> p.id));

        next = 0;
        ready = new ArrayList<>();
        time = 0;
        log = new StringBuilder();

        Process last = null; 
        int finished = 0;
        int busyTime = 0;

        while (finished < list.size())
        {
            addArrivals();


            if (ready.isEmpty())
            {
                if (next < sorted.size())
                {
                    int nextArrival = sorted.get(next).arrival;
                    log.append(String.format("%3d-%-3d idle%n", time, nextArrival));
                    time = nextArrival;
                    last = null;   
                    continue;
                }
                break;
            }

            Process chosen = pickShortestRemaining(last);

            
            if (last != null && last != chosen && cs > 0)
            {
                log.append(String.format("%3d-%-3d context switch %s -> %s%n",
                        time, time + cs, last.id, chosen.id));

                time += cs;
                addArrivals();
                
            }
            Process running = chosen;

            if (running.startTime == -1)
            {
                running.startTime = time;
            }

            int tickStart = time;
            time++;
            busyTime++;
            running.remaining--;

            addArrivals();

            if (running.remaining == 0)
            {
                running.finishTime = time;
                finished++;
                ready.remove(running);
                log.append(String.format("%3d-%-3d %s finished%n", tickStart, time, running.id));
            }
            else
            {
                
                Process shortestNow = pickShortestRemaining(running);
                if (shortestNow != running)
                {
                    log.append(String.format("%3d-%-3d %s preempted by %s (rem: %s=%d, %s=%d)%n",
                            tickStart, time, running.id, shortestNow.id,
                            running.id, running.remaining, shortestNow.id, shortestNow.remaining));
                }
                else
                {
                    log.append(String.format("%3d-%-3d %s ran (rem: %d)%n",
                            tickStart, time, running.id, running.remaining));
                }
            }
            last = running;
        }

        log.append("\n");
        log.append(Process.resultsTable(list));
        log.append(String.format("CPU utilization:         %.1f%%%n",
                time == 0 ? 0.0 : 100.0 * busyTime / time));

        return log.toString();
    }

    private void addArrivals()
    {
        while (next < sorted.size() && sorted.get(next).arrival <= time)
        {
            Process p = sorted.get(next);
            if (p.remaining > 0 && !ready.contains(p))
            {
                ready.add(p);
            }
            next++;
        }
    }

    
    private Process pickShortestRemaining(Process current)
    {
        Process best = null;
        for (Process p : ready)
        {
            if (best == null || isBetter(p, best, current))
            {
                best = p;
            }
        }
        return best;
    }

    private boolean isBetter(Process p, Process best, Process current)
    {
        if (p.remaining != best.remaining)
        {
            return p.remaining < best.remaining;
        }
        
        if (p == current)
        {
            return true;
        }

        if (best == current)
        {
            return false;
        }

        if (p.arrival != best.arrival)
        {
            return p.arrival < best.arrival;
        }
        
        return p.id.compareTo(best.id) < 0;
    }
}