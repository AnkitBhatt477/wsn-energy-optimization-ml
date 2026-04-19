import java.util.*;

/**
 * Baseline routing strategy — every node transmits data DIRECTLY to the base station.
 *
 * This is the simplest possible approach but energy-inefficient:
 * nodes far from the base drain quickly because E_tx ∝ d^2.
 *
 * Used as baseline to measure improvement from ML-enhanced multi-hop routing.
 *
 * @author Ankit Bhatt | MCA, Galgotias University
 */
public class DirectRoutingStrategy implements RoutingStrategy {

    @Override
    public List<Node> findPath(Node source, WSNGraph graph) {
        // No intelligence here — just go straight to base
        List<Node> path = new ArrayList<>();
        path.add(source);
        path.add(graph.getBaseStation());
        return path;
    }

    @Override
    public String getName() {
        return "Direct Routing (Baseline)";
    }
}
