/**
 * Observer interface for monitoring energy changes across sensor nodes.
 *
 * Design Pattern: Observer (part of GoF)
 * - Subject (Node) fires events when energy changes or node dies
 * - Concrete observers (EnergyMonitor) react accordingly
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public interface EnergyObserver {

    /**
     * Called whenever a node consumes energy.
     *
     * @param nodeId    ID of the node
     * @param oldEnergy energy before consumption (mJ)
     * @param newEnergy energy after consumption (mJ)
     */
    void onEnergyUpdate(int nodeId, double oldEnergy, double newEnergy);

    /**
     * Called when a node's energy drops to zero.
     *
     * @param nodeId ID of the dead node
     * @param round  Round number at which the node died
     */
    void onNodeDead(int nodeId, int round);
}
