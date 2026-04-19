import java.util.ArrayList;
import java.util.List;

/**
 * Represents a single sensor node in the Wireless Sensor Network (WSN).
 *
 * Each node has:
 *  - A position (x, y) on a 2D grid
 *  - An energy budget that gets drained by transmitting, receiving, and computing
 *  - A list of EnergyObservers notified on every energy change (Observer pattern)
 *
 * Radio Energy Model: Based on the first-order model by Heinzelman et al. (2000)
 *   E_tx(k, d) = E_elec * k + E_amp * k * d^2  (transmit k bits over distance d)
 *   E_rx(k)    = E_elec * k                     (receive k bits)
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public class Node {

    private final int    id;
    private final double x;
    private final double y;

    private double  energy;
    private final double maxEnergy;
    private boolean alive;

    // Observer list - notified on energy changes
    private final List<EnergyObserver> observers = new ArrayList<>();

    // ---- Radio Energy Model Constants ----
    // E_elec : electronics energy per bit (mJ/bit)
    public static final double E_ELEC   = 0.05;
    // E_amp  : amplifier energy per bit per m^2 (mJ/bit/m^2)
    public static final double E_AMP    = 0.0001;
    // k      : message size in bits (each sensor packet)
    public static final int    MSG_BITS = 100;

    // Pre-computed constants to avoid repeated multiplication
    static final double TX_BASE  = E_ELEC * MSG_BITS;   // 5.0  mJ (fixed tx overhead)
    static final double AMP_COEF = E_AMP  * MSG_BITS;   // 0.01 mJ/m^2

    // ---- Constructor ----

    public Node(int id, double x, double y, double initialEnergy) {
        this.id        = id;
        this.x         = x;
        this.y         = y;
        this.energy    = initialEnergy;
        this.maxEnergy = initialEnergy;
        this.alive     = true;
    }

    // ---- Energy Calculations ----

    /** Euclidean distance to another node (meters) */
    public double distanceTo(Node other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    /**
     * Energy cost to TRANSMIT a message to a node at given distance.
     *   E_tx = E_elec * k + E_amp * k * d^2
     */
    public static double txEnergy(double distance) {
        return TX_BASE + (AMP_COEF * distance * distance);
    }

    /**
     * Energy cost to RECEIVE a message.
     *   E_rx = E_elec * k
     */
    public static double rxEnergy() {
        return TX_BASE;
    }

    // ---- Energy Management ----

    /**
     * Deduct 'amount' mJ from this node's energy and notify all observers.
     * Marks the node as dead if energy reaches zero.
     *
     * @param amount mJ to consume
     * @param round  current simulation round (used for death notification)
     * @return true if node is still alive after consumption
     */
    public boolean consumeEnergy(double amount, int round) {
        if (!alive || amount <= 0) return alive;

        double oldEnergy = this.energy;
        this.energy = Math.max(0.0, this.energy - amount);

        // Notify observers of the update
        for (EnergyObserver obs : observers) {
            obs.onEnergyUpdate(this.id, oldEnergy, this.energy);
        }

        // Check death condition
        if (this.energy <= 0.0 && alive) {
            alive = false;
            for (EnergyObserver obs : observers) {
                obs.onNodeDead(this.id, round);
            }
        }

        return alive;
    }

    public void addObserver(EnergyObserver observer) {
        observers.add(observer);
    }

    /** Returns remaining energy as a fraction [0.0, 1.0] */
    public double getEnergyRatio() {
        return energy / maxEnergy;
    }

    /** Reset to full energy — used when re-running simulations */
    public void reset() {
        this.energy = maxEnergy;
        this.alive  = true;
    }

    // ---- Getters ----
    public int     getId()        { return id; }
    public double  getX()         { return x; }
    public double  getY()         { return y; }
    public double  getEnergy()    { return energy; }
    public double  getMaxEnergy() { return maxEnergy; }
    public boolean isAlive()      { return alive; }

    @Override
    public String toString() {
        return String.format("Node[%02d](%.0f,%.0f) E=%.1fmJ(%.0f%%)",
                id, x, y, energy, getEnergyRatio() * 100);
    }
}
