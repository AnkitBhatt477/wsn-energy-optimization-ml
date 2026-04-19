import java.util.List;

/**
 * Strategy interface for WSN routing protocols.
 *
 * Design Pattern: Strategy (GoF)
 * Decouples the routing algorithm from WSNSimulator — you can plug in
 * any routing implementation without touching simulation logic.
 *
 * Current implementations:
 *   - DirectRoutingStrategy  : simple direct-to-base routing (baseline)
 *   - MultiHopRoutingStrategy : energy-aware Dijkstra multi-hop routing (ML-enhanced)
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public interface RoutingStrategy {

    /**
     * Compute the path from a sensor node to the base station.
     *
     * @param source The node wanting to send data
     * @param graph  Current WSN topology (with alive/dead node info)
     * @return Ordered list of nodes from source -> ... -> base, or a direct
     *         path if no multi-hop route exists.
     */
    List<Node> findPath(Node source, WSNGraph graph);

    /** Human-readable name for logging */
    String getName();
}
