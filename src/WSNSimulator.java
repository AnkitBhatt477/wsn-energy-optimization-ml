import java.util.*;

/**
 * Main simulation engine for the WSN-ML Framework.
 *
 * Orchestrates one full simulation run:
 *   1. Each alive node adapts its ML model (if ML mode) via NeuralPruningEngine
 *   2. Runs local inference → consumes computation energy
 *   3. Finds a route to the base station (via RoutingStrategy)
 *   4. Transmits data hop-by-hop → consumes radio energy at each node on the path
 *   5. The EnergyMonitor (Observer) passively records everything
 *
 * Two modes:
 *   - Baseline : DirectRouting + no ML pruning (full inference every round)
 *   - ML Mode  : MultiHopRouting + NeuralPruningEngine adaptive pruning
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public class WSNSimulator {

    private final WSNGraph         graph;
    private final RoutingStrategy  routing;
    private final EnergyMonitor    monitor;
    private final boolean          mlMode;      // true = ML pruning enabled
    private final String           simName;

    // Each node gets its own NeuralPruningEngine instance
    private final Map<Integer, NeuralPruningEngine> nodeEngines = new HashMap<>();

    // ---- Simulation State ----
    private int    currentRound     = 0;
    private int    networkLifetime  = 0;  // round of first node death
    private double totalRoutingEnergy    = 0.0;
    private double totalInferenceEnergy  = 0.0;

    public WSNSimulator(WSNGraph graph, RoutingStrategy routing,
                        EnergyMonitor monitor, boolean mlMode, String simName) {
        this.graph   = graph;
        this.routing = routing;
        this.monitor = monitor;
        this.mlMode  = mlMode;
        this.simName = simName;

        // Create a NeuralPruningEngine for each sensor node
        for (Node n : graph.getSensorNodes()) {
            NeuralPruningEngine engine = new NeuralPruningEngine(n.getId(), mlMode);
            nodeEngines.put(n.getId(), engine);
            n.addObserver(monitor); // wire node → monitor
        }
    }

    // ---- Main Simulation Loop ----

    /**
     * Run the simulation for up to maxRounds or until first node dies.
     * Prints periodic status updates to console.
     *
     * @param maxRounds safety cap to prevent infinite loops
     */
    public void run(int maxRounds) {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.printf ("║  Running: %-43s║%n", simName);
        System.out.printf ("║  Strategy: %-42s║%n", routing.getName());
        System.out.printf ("║  ML Pruning: %-40s║%n", mlMode ? "ENABLED" : "DISABLED");
        System.out.println("╚══════════════════════════════════════════════════════╝");
        System.out.println();

        for (currentRound = 1; currentRound <= maxRounds; currentRound++) {
            monitor.beginRound();

            boolean anyNodeDied = simulateRound();

            monitor.endRound();

            // Print status every 5 rounds
            if (currentRound % 5 == 0 || anyNodeDied) {
                printRoundStatus();
            }

            // Record first death and stop
            if (anyNodeDied && networkLifetime == 0) {
                networkLifetime = currentRound;
                System.out.printf("%n  [!] Network lifetime reached at round %d%n", currentRound);
                break;
            }
        }

        // If no node died within maxRounds
        if (networkLifetime == 0) networkLifetime = maxRounds;
    }

    /**
     * Simulate one round of the network.
     * Returns true if at least one node died this round.
     */
    private boolean simulateRound() {
        boolean nodeDeathOccurred = false;
        List<Node> nodes = new ArrayList<>(graph.getSensorNodes());

        // Shuffle to avoid systematic bias in relay ordering
        Collections.shuffle(nodes, new Random(currentRound * 31L));

        for (Node node : nodes) {
            if (!node.isAlive()) continue;

            // === Step 1: Adapt ML model to current energy budget ===
            NeuralPruningEngine engine = nodeEngines.get(node.getId());
            engine.adaptToEnergyBudget(node.getEnergyRatio());

            // === Step 2: Run local inference ===
            double inferEnergy = engine.runInference();
            totalInferenceEnergy += inferEnergy;
            boolean survived = node.consumeEnergy(inferEnergy, currentRound);
            if (!survived) { nodeDeathOccurred = true; continue; }

            // === Step 3: Find route to base station ===
            List<Node> path = routing.findPath(node, graph);
            if (path.size() < 2) continue; // unreachable, skip

            // === Step 4: Transmit data hop-by-hop along the path ===
            // Source node transmits to first hop
            for (int i = 0; i < path.size() - 1; i++) {
                Node sender   = path.get(i);
                Node receiver = path.get(i + 1);

                if (!sender.isAlive()) break;

                double dist    = sender.distanceTo(receiver);
                double txCost  = Node.txEnergy(dist);
                totalRoutingEnergy += txCost;

                survived = sender.consumeEnergy(txCost, currentRound);
                if (!survived) { nodeDeathOccurred = true; break; }

                // Relay node (not base station) also pays receive cost
                if (i + 1 < path.size() - 1 && receiver.isAlive()) {
                    double rxCost = Node.rxEnergy();
                    totalRoutingEnergy += rxCost;
                    if (!receiver.consumeEnergy(rxCost, currentRound)) {
                        nodeDeathOccurred = true;
                    }
                }
            }
        }

        return nodeDeathOccurred;
    }

    // ---- Output ----

    private void printRoundStatus() {
        int alive = graph.countAliveNodes();
        int total = graph.countSensorNodes();
        double avgEnergyPct = (graph.avgAliveEnergy() / graph.getSensorNodes().get(0).getMaxEnergy()) * 100;
        double fairness = graph.jainsFairnessIndex();
        double roundEnergy = monitor.getRoundEnergyConsumed();

        System.out.printf("  Round %3d | Alive: %2d/%2d | Avg Energy: %5.1f%% | "
                + "Round E: %6.1f mJ | Fairness: %.3f%n",
                currentRound, alive, total, avgEnergyPct, roundEnergy, fairness);
    }

    // ---- Results ----

    public void printResults() {
        System.out.println();
        System.out.println("  ---- Simulation Results ----");
        System.out.printf ("  Simulation         : %s%n", simName);
        System.out.printf ("  Routing            : %s%n", routing.getName());
        System.out.printf ("  ML Pruning         : %s%n", mlMode ? "Enabled" : "Disabled");
        System.out.printf ("  Network Lifetime   : %d rounds%n", networkLifetime);
        System.out.printf ("  Total Energy Used  : %.2f mJ%n", monitor.getTotalEnergyConsumed());
        System.out.printf ("  Avg Energy/Round   : %.2f mJ%n", monitor.getAvgEnergyPerRound());
        System.out.printf ("  Routing Energy     : %.2f mJ%n", totalRoutingEnergy);
        System.out.printf ("  Inference Energy   : %.2f mJ%n", totalInferenceEnergy);
        System.out.printf ("  Dead Nodes         : %d%n", monitor.getDeadNodeCount());

        if (!monitor.getDeathLog().isEmpty()) {
            System.out.print ("  First dead node    : ");
            int[] first = monitor.getDeathLog().get(0);
            System.out.printf("Node %02d at round %d%n", first[0], first[1]);
        }
    }

    // ---- Getters for comparison ----
    public int    getNetworkLifetime()         { return networkLifetime; }
    public double getTotalEnergyConsumed()     { return monitor.getTotalEnergyConsumed(); }
    public double getAvgEnergyPerRound()       { return monitor.getAvgEnergyPerRound(); }
    public double getTotalRoutingEnergy()      { return totalRoutingEnergy; }
    public double getTotalInferenceEnergy()    { return totalInferenceEnergy; }
}
