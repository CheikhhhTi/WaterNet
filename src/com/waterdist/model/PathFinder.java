package com.waterdist.model;

import java.util.*;

/**
 * Dijkstra shortest-path finder on the WaterNetwork graph.
 * Used by the emergency scenario to find alternative supply routes
 * when one or more pipes are marked as failed.
 */
public class PathFinder {
    private final WaterNetwork network;

    public PathFinder(WaterNetwork network) {
        this.network = network;
    }

    /**
     * Shortest path (minimum total pipe length) from source to target,
     * skipping any pipe in {@code excluded}. Returns null if unreachable.
     */
    public List<Node> shortestPath(Node source, Node target, Set<Pipe> excluded) {
        Map<Node, Double> dist = new HashMap<>();
        Map<Node, Node>   prev = new HashMap<>();
        PriorityQueue<Node> pq = new PriorityQueue<>(
                Comparator.comparingDouble(n -> dist.getOrDefault(n, Double.MAX_VALUE)));

        for (Node n : network.getNodes()) dist.put(n, Double.MAX_VALUE);
        dist.put(source, 0.0);
        pq.add(source);

        while (!pq.isEmpty()) {
            Node u = pq.poll();
            if (u == target) break;
            double du = dist.get(u);
            if (du == Double.MAX_VALUE) break;

            for (Pipe pipe : network.getPipesForNode(u)) {
                if (excluded.contains(pipe) || !pipe.isActive()) continue;
                Node v = pipe.getSource() == u ? pipe.getTarget() : pipe.getSource();
                // Subtract a tiny priority bonus so that among equal-length paths
                // the algorithm prefers routing through higher-priority nodes.
                double nd = du + pipe.getLength() - v.getPriority() * 1e-6;
                if (nd < dist.getOrDefault(v, Double.MAX_VALUE)) {
                    dist.put(v, nd);
                    prev.put(v, u);
                    pq.add(v);
                }
            }
        }

        if (dist.getOrDefault(target, Double.MAX_VALUE) == Double.MAX_VALUE) return null;

        LinkedList<Node> path = new LinkedList<>();
        for (Node cur = target; cur != null; cur = prev.get(cur)) path.addFirst(cur);
        return path;
    }

    /**
     * Shortest path from the nearest reservoir to {@code target},
     * avoiding excluded pipes. Returns null if no reservoir can reach it.
     */
    public List<Node> shortestPathFromAnyReservoir(Node target, Set<Pipe> excluded) {
        List<Node> best    = null;
        double     bestLen = Double.MAX_VALUE;

        for (Node n : network.getNodes()) {
            if (!(n instanceof Reservoir)) continue;
            List<Node> path = shortestPath(n, target, excluded);
            if (path == null) continue;
            double len = pathLength(path, excluded);
            if (len < bestLen) { bestLen = len; best = path; }
        }
        return best;
    }

    /** Consumers that cannot reach any reservoir with the excluded pipes removed. */
    public List<Consumer> findAffectedConsumers(Set<Pipe> excluded) {
        List<Consumer> result = new ArrayList<>();
        for (Node n : network.getNodes()) {
            if (n instanceof Consumer c && shortestPathFromAnyReservoir(n, excluded) == null)
                result.add(c);
        }
        return result;
    }

    /**
     * For every consumer that CAN still reach a reservoir (via an alternative route),
     * returns the shortest such path.
     */
    public Map<Consumer, List<Node>> findAlternativePaths(Set<Pipe> excluded) {
        Map<Consumer, List<Node>> result = new LinkedHashMap<>();
        for (Node n : network.getNodes()) {
            if (n instanceof Consumer c) {
                List<Node> path = shortestPathFromAnyReservoir(n, excluded);
                if (path != null) result.put(c, path);
            }
        }
        return result;
    }

    private double pathLength(List<Node> path, Set<Pipe> excluded) {
        double total = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            Node a = path.get(i), b = path.get(i + 1);
            for (Pipe p : network.getPipesForNode(a)) {
                if (!excluded.contains(p) && p.connects(a, b)) {
                    total += p.getLength();
                    break;
                }
            }
        }
        return total;
    }
}
