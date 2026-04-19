import java.util.ArrayList;
import java.util.List;

/**
 * Concrete implementation of EnergyObserver.
 * Attaches to all sensor nodes and collects simulation-wide energy statistics.
 *
 * Tracks:
 *   - Total energy consumed across all nodes
 *   - Per-round energy consumption
 *   - List of dead node IDs and the rounds they died
 *   - The round at which the FIRST node died (key lifetime metric)
 *
 * Design Pattern: Observer (Concrete Observer)
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public class EnergyMonitor implements EnergyObserver {

    private double totalEnergyConsumed = 0.0;
    private double roundEnergyConsumed = 0.0;
    private int    firstDeathRound     = -1;  // -1 means no node has died yet

    // Record which nodes died and when
    private final List<int[]> deathLog = new ArrayList<>(); // [nodeId, round]

    // Track energy consumed per round for average calculation
    private final List<Double> roundEnergies = new ArrayList<>();

    // ---- EnergyObserver callbacks ----

    @Override
    public void onEnergyUpdate(int nodeId, double oldEnergy, double newEnergy) {
        double consumed = oldEnergy - newEnergy;
        if (consumed > 0) {
            totalEnergyConsumed += consumed;
            roundEnergyConsumed += consumed;
        }
    }

    @Override
    public void onNodeDead(int nodeId, int round) {
        deathLog.add(new int[]{ nodeId, round });
        if (firstDeathRound == -1) {
            firstDeathRound = round;
        }
    }

    // ---- Round Lifecycle ----

    /** Called by WSNSimulator at the start of each round to reset per-round counter */
    public void beginRound() {
        roundEnergyConsumed = 0.0;
    }

    /** Called by WSNSimulator at the end of each round to record per-round energy */
    public void endRound() {
        roundEnergies.add(roundEnergyConsumed);
    }

    // ---- Stats ----

    public double getTotalEnergyConsumed()  { return totalEnergyConsumed; }
    public double getRoundEnergyConsumed()  { return roundEnergyConsumed; }
    public int    getFirstDeathRound()      { return firstDeathRound; }
    public int    getDeadNodeCount()        { return deathLog.size(); }
    public List<int[]> getDeathLog()        { return deathLog; }

    public double getAvgEnergyPerRound() {
        if (roundEnergies.isEmpty()) return 0.0;
        double sum = 0;
        for (double e : roundEnergies) sum += e;
        return sum / roundEnergies.size();
    }

    /** Has the network experienced its first node death yet? */
    public boolean hasFirstDeathOccurred() {
        return firstDeathRound != -1;
    }
}
