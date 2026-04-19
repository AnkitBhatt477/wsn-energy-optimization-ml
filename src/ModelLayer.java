/**
 * Represents a single layer in the on-sensor lightweight neural network.
 *
 * Each sensor node runs a small ML model for data classification/anomaly detection
 * before transmitting. Running the full model is energy-expensive; the NeuralPruningEngine
 * can prune (deactivate) neurons in each layer when the node's battery is low.
 *
 * Energy cost per forward pass through this layer:
 *   E = activeNeurons * inputConnections * ENERGY_PER_MAC
 *
 * Where MAC = Multiply-Accumulate operation (the fundamental op in a neural net).
 * Pruning reduces activeNeurons → fewer ops → less energy per round.
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public class ModelLayer {

    private final int layerIndex;
    private final int totalNeurons;   // neurons when model is fully loaded
    private       int activeNeurons;  // neurons currently active (after pruning)
    private final int inputSize;      // connections coming into each neuron

    // Minimum 25% of neurons must stay active (preserve accuracy floor)
    private final int minNeurons;

    // Energy per multiply-accumulate op in mJ
    // Realistic value for a sensor MCU running inference (scaled for simulation)
    private static final double ENERGY_PER_MAC = 0.025;  // mJ

    public ModelLayer(int layerIndex, int neurons, int inputSize) {
        this.layerIndex    = layerIndex;
        this.totalNeurons  = neurons;
        this.activeNeurons = neurons;
        this.inputSize     = inputSize;
        this.minNeurons    = Math.max(1, neurons / 4);
    }

    // ---- Pruning Controls ----

    /**
     * Prune neurons based on available energy.
     *
     * @param pruneRatio 0.0 = no pruning (full model), 1.0 = maximum pruning
     */
    public void prune(double pruneRatio) {
        pruneRatio = Math.max(0.0, Math.min(1.0, pruneRatio));
        int target = (int) Math.round(totalNeurons * (1.0 - pruneRatio));
        this.activeNeurons = Math.max(minNeurons, target);
    }

    /** Restore all neurons (called at start of each round for full-model runs) */
    public void restore() {
        this.activeNeurons = totalNeurons;
    }

    // ---- Energy Calculation ----

    /**
     * Energy cost for one inference pass through this layer (mJ).
     * Proportional to number of active neurons × input connections.
     */
    public double inferenceEnergy() {
        return activeNeurons * inputSize * ENERGY_PER_MAC;
    }

    // ---- Getters ----

    public int getLayerIndex()    { return layerIndex; }
    public int getTotalNeurons()  { return totalNeurons; }
    public int getActiveNeurons() { return activeNeurons; }

    public double getPrunePercent() {
        return (1.0 - (double) activeNeurons / totalNeurons) * 100.0;
    }

    @Override
    public String toString() {
        return String.format("  Layer[%d]: %d/%d neurons (%.0f%% pruned) → E=%.4f mJ",
                layerIndex, activeNeurons, totalNeurons,
                getPrunePercent(), inferenceEnergy());
    }
}
