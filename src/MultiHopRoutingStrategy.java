import java.util.*;

/**
 * Energy-aware multi-hop routing using Dijkstra's shortest path algorithm.
 *
 * Key improvement over direct routing:
 *   1. Uses intermediate relay nodes to avoid long-distance transmissions
 *      (E_tx ∝ d^2, so splitting a 60m hop into two 30m hops saves energy)
 *   2. Weights edges by both transmission cost AND node energy ratio,
 *      so low-battery nodes are avoided as relays (load balancing)
 *
 * Data Structures:
 *   - PriorityQueue (min-heap) for greedy selection of lowest-cost next hop
 *   - HashMap for distances and parent pointers
 *   - HashSet for visited nodes
 *
 * Edge cost formula:
 *   cost(u → v) = [E_tx(dist) + E_rx] / max(0.01, energyRatio(v))
 *
 * The division by energyRatio penalizes routing through energy-starved nodes,
 * distributing traffic more evenly across the network.
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public class MultiHopRoutingStrategy implements RoutingStrategy {

    @Override
    public List<Node> findPath(Node source, WSNGraph graph) {
        Node base = graph.getBaseStation();

        // dist[id] = minimum weighted energy cost to reach base from that node
        Map<Integer, Double> dist   = new HashMap<>();
        Map<Integer, Node>   parent = new HashMap<>();
        Set<Integer>         visited = new HashSet<>();

        // Priority queue stores [cost, nodeId] pairs — sorted by cost (min-heap)
        PriorityQueue<double[]> pq = new PriorityQueue<>(
                Comparator.comparingDouble(entry -> entry[0])
        );

        // Initialize all distances to infinity
        dist.put(source.getId(), 0.0);
        pq.offer(new double[]{ 0.0, source.getId() });

        Map<Integer, Node> nodeMap = graph.getNodeMap();

        // ---- Dijkstra's main loop ----
        while (!pq.isEmpty()) {
            double[] curr = pq.poll();
            double currCost = curr[0];
            int    currId   = (int) curr[1];

            if (visited.contains(currId)) continue;
            visited.add(currId);

            // Early exit once we reach base station
            if (currId == base.getId()) break;

            Node currNode = nodeMap.get(currId);
            if (currNode == null) continue;

            // Explore all alive neighbors (relay candidates)
            for (Node neighbor : graph.getAliveNeighbors(currId)) {
                if (visited.contains(neighbor.getId())) continue;

                double distance = currNode.distanceTo(neighbor);
                double txCost   = Node.txEnergy(distance);

                // Relay node also pays receive cost (unless it's the base station)
                double rxCost = (neighbor.getId() != base.getId()) ? Node.rxEnergy() : 0.0;

                // Energy-aware weighting: penalise routing through low-battery nodes
                // Base station always has ratio = 1.0 (unlimited power assumed)
                double energyRatio = (neighbor.getId() == base.getId())
                        ? 1.0
                        : Math.max(0.05, neighbor.getEnergyRatio());

                double edgeCost = (txCost + rxCost) / energyRatio;
                double newDist  = currCost + edgeCost;

                double prevDist = dist.getOrDefault(neighbor.getId(), Double.MAX_VALUE);
                if (newDist < prevDist) {
                    dist.put(neighbor.getId(), newDist);
                    parent.put(neighbor.getId(), currNode);
                    pq.offer(new double[]{ newDist, neighbor.getId() });
                }
            }
        }

        // ---- Reconstruct path from source → base ----
        List<Node> path = new ArrayList<>();
        Node cursor = base;

        // Walk back via parent pointers
        while (cursor != null && cursor.getId() != source.getId()) {
            path.add(0, cursor);
            cursor = parent.get(cursor.getId());
        }
        path.add(0, source);

        // Sanity check — if path reconstruction failed, fall back to direct
        if (path.size() < 2 || path.get(path.size() - 1).getId() != base.getId()) {
            path.clear();
            path.add(source);
            path.add(base);
        }

        return path;
    }

    @Override
    public String getName() {
        return "Multi-Hop Dijkstra (Energy-Aware)";
    }
}
