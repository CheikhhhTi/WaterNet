package com.waterdist.model;

import java.util.*;

public class WaterNetwork {
    private final List<Node> nodes = new ArrayList<>();
    private final List<Pipe> pipes = new ArrayList<>();

    public void addNode(Node n) {
        nodes.add(n);
    }

    public void removeNode(Node n) {
        nodes.remove(n);
        pipes.removeIf(p -> p.getSource() == n || p.getTarget() == n);
    }

    /** Returns false if the two nodes are already connected. */
    public boolean addPipe(Node src, Node tgt) {
        if (src == tgt) return false;
        for (Pipe p : pipes) {
            if (p.connects(src, tgt)) return false;
        }
        pipes.add(new Pipe(src, tgt));
        return true;
    }

    public void removePipe(Pipe p) {
        pipes.remove(p);
    }

    public List<Node> getNodes() { return Collections.unmodifiableList(nodes); }
    public List<Pipe> getPipes() { return Collections.unmodifiableList(pipes); }

    public List<Pipe> getPipesForNode(Node n) {
        List<Pipe> result = new ArrayList<>();
        for (Pipe p : pipes) {
            if (p.getSource() == n || p.getTarget() == n) result.add(p);
        }
        return result;
    }

    public Node findNodeAt(double x, double y) {
        for (int i = nodes.size() - 1; i >= 0; i--) {
            if (nodes.get(i).contains(x, y)) return nodes.get(i);
        }
        return null;
    }

    public Pipe findPipeAt(double x, double y) {
        for (Pipe p : pipes) {
            if (p.containsPoint(x, y)) return p;
        }
        return null;
    }

    public void clearAll() {
        nodes.clear();
        pipes.clear();
    }

    // --- Statistics ---

    public double getTotalSupply() {
        return nodes.stream()
                .filter(n -> n instanceof Reservoir)
                .mapToDouble(n -> ((Reservoir) n).getSupplyRate())
                .sum();
    }

    public double getTotalDemand() {
        return nodes.stream()
                .filter(n -> n instanceof Consumer)
                .mapToDouble(n -> ((Consumer) n).getDemand())
                .sum();
    }

    public double getTotalReceived() {
        return nodes.stream()
                .filter(n -> n instanceof Consumer)
                .mapToDouble(n -> ((Consumer) n).getReceived())
                .sum();
    }

    public long countByType(Class<?> type) {
        return nodes.stream().filter(type::isInstance).count();
    }
}
