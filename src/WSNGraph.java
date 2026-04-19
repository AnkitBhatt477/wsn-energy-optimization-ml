import java.util.*;

/**
 * WSN Topology modeled as a weighted undirected graph.
 *
 * Data Structures:
 *   - Adjacency list using HashMap<Integer, List<Node>>
 *   - Node lookup using HashMap<Integer, Node>
 *
 * Two sensor nodes are connected if they are within COMM_RANGE of each other.
 * The base station has a 1.5x extended range (stronger antenna in practice).
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public class WSNGraph {

    // Communication range — nodes beyond this distance can't talk directly
    public static final double COMM_RANGE      = 50.0; // meters
    public static final double BASE_RANGE_MULT = 1.5;  // base station has extended range

    private final Node              baseStation;
    private final List<Node>        sensorNodes;   // only sensor nodes (no base)
    private final Map<Integer, Node> nodeMap;       // id -> Node for O(1) lookup

    // Adjacency list: nodeId -> list of directly reachable nodes
    private final Map<Integer, List<Node>> adjList;

    public WSNGraph(Node baseStation) {
        this.baseStation  = baseStation;
        this.sensorNodes  = new ArrayList<>();
        this.nodeMap      = new HashMap<>();
        this.adjList      = new HashMap<>();

        // Register base station in the graph
        nodeMap.put(baseStation.getId(), baseStation);
        adjList.put(baseStation.getId(), new ArrayList<>());
    }

    /**
     * Add a sensor node and auto-wire edges to all nodes within communication range.
     */
    public void addNode(Node node) {
        sensorNodes.add(node);
        nodeMap.put(node.getId(), node);
        adjList.put(node.getId(), new ArrayList<>());

        // Connect to base station if in extended range
        double distToBase = node.distanceTo(baseStation);
        if (distToBase <= COMM_RANGE * BASE_RANGE_MULT) {
            adjList.get(node.getId()).add(baseStation);
            adjList.get(baseStation.getId()).add(node);
        }

        // Connect to existing sensor nodes within standard range
        for (Node existing : sensorNodes) {
            if (existing.getId() == node.getId()) continue;
            double dist = node.distanceTo(existing);
            if (dist <= COMM_RANGE) {
                adjList.get(node.getId()).add(existing);
                adjList.get(existing.getId()).add(node);
            }
        }
    }

    /**
     * Returns all neighbors of a node (including dead ones).
     */
    public List<Node> getNeighbors(int nodeId) {
        return adjList.getOrDefault(nodeId, Collections.emptyList());
    }

    /**
     * Returns only ALIVE neighbors of a node.
     * Dead nodes cannot act as relays or receive data.
     */
    public List<Node> getAliveNeighbors(int nodeId) {
        List<Node> alive = new ArrayList<>();
        for (Node n : getNeighbors(nodeId)) {
            // Base station is always "alive"
            if (n.isAlive() || n.getId() == baseStation.getId()) {
                alive.add(n);
            }
        }
        return alive;
    }

    public Node lookupNode(int id) {
        return nodeMap.get(id);
    }

    // ---- Stats / Utility ----

    public int countAliveNodes() {
        int count = 0;
        for (Node n : sensorNodes) {
            if (n.isAlive()) count++;
        }
        return count;
    }

    public int countSensorNodes() {
        return sensorNodes.size();
    }

    /** Count total undirected edges in the graph */
    public int getTotalEdges() {
        int total = 0;
        for (List<Node> neighbors : adjList.values()) {
            total += neighbors.size();
        }
        return total / 2;
    }

    /** Average remaining energy across all alive sensor nodes */
    public double avgAliveEnergy() {
        double total = 0;
        int count = 0;
        for (Node n : sensorNodes) {
            if (n.isAlive()) {
                total += n.getEnergy();
                count++;
            }
        }
        return count > 0 ? total / count : 0;
    }

    /** Jain's Fairness Index — measures how balanced energy consumption is */
    public double jainsFairnessIndex() {
        double sumE = 0, sumE2 = 0;
        int n = 0;
        for (Node node : sensorNodes) {
            if (node.isAlive()) {
                double e = node.getEnergyRatio();
                sumE  += e;
                sumE2 += e * e;
                n++;
            }
        }
        if (n == 0 || sumE2 == 0) return 1.0;
        return (sumE * sumE) / (n * sumE2);
    }

    public Node       getBaseStation() { return baseStation; }
    public List<Node> getSensorNodes() { return sensorNodes; }
    public Map<Integer, Node> getNodeMap() { return nodeMap; }

    public void printTopologyInfo() {
        System.out.println("[INFO] Sensor nodes deployed : " + countSensorNodes());
        System.out.println("[INFO] Total edges           : " + getTotalEdges());
        System.out.printf ("[INFO] Communication range  : %.1f m%n", COMM_RANGE);
        System.out.printf ("[INFO] Base station position : (%.0f, %.0f)%n",
                baseStation.getX(), baseStation.getY());
    }
}
