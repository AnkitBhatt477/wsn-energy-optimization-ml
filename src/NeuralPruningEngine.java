import java.util.ArrayList;
import java.util.List;

/**
 * Adaptive Neural Pruning Engine — the core ML component of the framework.
 *
 * Each sensor node owns one instance of this engine. The engine:
 *   1. Maintains a small feedforward neural network (for data classification)
 *   2. Monitors the node's remaining energy budget
 *   3. Dynamically adjusts model complexity (number of active neurons per layer)
 *      to stay within energy constraints
 *
 * Pruning Tiers:
 *   - FULL    (energy > 70%) : all neurons active — highest accuracy
 *   - MEDIUM  (energy 35-70%): ~50% neurons active — balanced
 *   - MINIMAL (energy < 35%) : ~25% neurons active — maximum energy saving
 *
 * Design Pattern: Observer (this engine subscribes to EnergyObserver events
 * so it reacts in real-time when a node's energy falls into a lower tier).
 *
 * Network Architecture (per sensor node):
 *   Input(8) → Hidden1(16) → Hidden2(12) → Hidden3(8) → Output(4)
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public class NeuralPruningEngine implements EnergyObserver {

    // Pruning tier thresholds
    private static final double TIER_FULL_MIN   = 0.70; // above this → full model
    private static final double TIER_MEDIUM_MIN = 0.35; // above this → medium pruning

    // Pruning ratios for each tier
    private static final double PRUNE_FULL    = 0.00; // no pruning
    private static final double PRUNE_MEDIUM  = 0.48; // prune ~half
    private static final double PRUNE_MINIMAL = 0.75; // prune 3/4

    private final int        nodeId;
    private final List<ModelLayer> layers;
    private double           currentEnergyRatio;
    private double           lastPruneRatio;
    private boolean          pruningEnabled;

    // Track how much inference energy we saved via pruning
    private double totalEnergySavedByPruning = 0.0;

    public NeuralPruningEngine(int nodeId, boolean pruningEnabled) {
        this.nodeId          = nodeId;
        this.pruningEnabled  = pruningEnabled;
        this.currentEnergyRatio = 1.0;
        this.lastPruneRatio  = 0.0;
        this.layers          = new ArrayList<>();

        // Build the network architecture:
        // Layer 0: input -> hidden1   (8 inputs,  16 neurons)
        // Layer 1: hidden1 -> hidden2 (16 inputs, 12 neurons)
        // Layer 2: hidden2 -> hidden3 (12 inputs, 8 neurons)
        // Layer 3: hidden3 -> output  (8 inputs,  4 neurons)
        layers.add(new ModelLayer(0, 16,  8));
        layers.add(new ModelLayer(1, 12, 16));
        layers.add(new ModelLayer(2,  8, 12));
        layers.add(new ModelLayer(3,  4,  8));
    }

    // ---- Observer Callback ----

    @Override
    public void onEnergyUpdate(int nodeId, double oldEnergy, double newEnergy) {
        // We don't need per-update callbacks here — we adapt at the start of each round
        // (the energy ratio is queried directly before each inference)
    }

    @Override
    public void onNodeDead(int nodeId, int round) {
        // Nothing to prune on a dead node
    }

    // ---- Core Pruning Logic ----

    /**
     * Adapt the model to the node's current energy budget.
     * Called once per round before running inference.
     *
     * @param energyRatio remaining energy fraction [0.0, 1.0]
     */
    public void adaptToEnergyBudget(double energyRatio) {
        this.currentEnergyRatio = energyRatio;

        if (!pruningEnabled) {
            // Baseline mode: always use full model regardless of energy
            for (ModelLayer layer : layers) layer.restore();
            lastPruneRatio = 0.0;
            return;
        }

        // Determine pruning tier based on remaining energy
        double pruneRatio;
        if (energyRatio >= TIER_FULL_MIN) {
            pruneRatio = PRUNE_FULL;       // plenty of energy → full accuracy
        } else if (energyRatio >= TIER_MEDIUM_MIN) {
            // Interpolate within medium tier for smooth transition
            double t = (energyRatio - TIER_MEDIUM_MIN) / (TIER_FULL_MIN - TIER_MEDIUM_MIN);
            pruneRatio = PRUNE_MEDIUM + t * (PRUNE_FULL - PRUNE_MEDIUM);
            // t=1 (at 70%) → PRUNE_FULL=0, t=0 (at 35%) → PRUNE_MEDIUM=0.48
            pruneRatio = PRUNE_MEDIUM * (1.0 - t);
        } else {
            pruneRatio = PRUNE_MINIMAL;    // critical energy → minimum model
        }

        lastPruneRatio = pruneRatio;

        // Apply pruning to all layers
        for (ModelLayer layer : layers) {
            layer.prune(pruneRatio);
        }
    }

    /**
     * Run one inference pass and return the energy consumed (mJ).
     * Should be called AFTER adaptToEnergyBudget().
     */
    public double runInference() {
        double totalEnergy = 0.0;

        // Compute full model cost (for tracking savings)
        double fullModelCost = 0.0;
        for (ModelLayer layer : layers) {
            fullModelCost += layer.getTotalNeurons() * layer.inferenceEnergy()
                    / Math.max(1, layer.getActiveNeurons());
        }

        // Actual cost with pruning
        for (ModelLayer layer : layers) {
            totalEnergy += layer.inferenceEnergy();
        }

        totalEnergySavedByPruning += (fullModelCost - totalEnergy);
        return totalEnergy;
    }

    // ---- Getters ----

    public double getLastPruneRatio()             { return lastPruneRatio; }
    public double getTotalEnergySavedByPruning()  { return totalEnergySavedByPruning; }
    public List<ModelLayer> getLayers()           { return layers; }

    /** Full model energy (no pruning) for comparison */
    public double fullModelEnergy() {
        double total = 0;
        for (ModelLayer layer : layers) {
            total += layer.getTotalNeurons()
                    * (layer.inferenceEnergy() / Math.max(1, layer.getActiveNeurons()));
        }
        return total;
    }

    /** Current (possibly pruned) inference energy */
    public double currentInferenceEnergy() {
        double total = 0;
        for (ModelLayer layer : layers) total += layer.inferenceEnergy();
        return total;
    }

    public void printModelState() {
        System.out.printf("    [NeuralPruningEngine] Node %02d | energy=%.0f%% | pruneRatio=%.0f%%%n",
                nodeId, currentEnergyRatio * 100, lastPruneRatio * 100);
        for (ModelLayer l : layers) System.out.println(l);
    }
}
