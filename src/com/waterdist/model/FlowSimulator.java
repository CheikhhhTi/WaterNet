package com.waterdist.model;

import java.util.*;

/**
 * Simplified hydraulic solver using Gauss-Seidel pressure relaxation.
 * Reservoirs act as fixed-pressure boundary conditions.
 * Junctions and consumers reach equilibrium through iterative relaxation.
 */
public class FlowSimulator {
    private static final int ITERATIONS = 180;
    private static final double DAMPING   = 0.35;

    private final WaterNetwork network;

    public FlowSimulator(WaterNetwork network) {
        this.network = network;
    }

    public void simulate() {
        List<Node> nodes = new ArrayList<>(network.getNodes());
        List<Pipe> pipes = new ArrayList<>(network.getPipes());
        int N = nodes.size();
        if (N == 0) return;

        // --- Initialize pressures ---
        double[] P = new double[N];
        for (int i = 0; i < N; i++) {
            Node n = nodes.get(i);
            if (n instanceof Reservoir r) {
                P[i] = r.getFillRatio() * 100.0;
            } else {
                P[i] = 50.0; // initial guess
            }
        }

        // --- Build conductance adjacency ---
        // adj[i] = list of { neighbor_index, conductance }
        @SuppressWarnings("unchecked")
        List<double[]>[] adj = new ArrayList[N];
        for (int i = 0; i < N; i++) adj[i] = new ArrayList<>();

        for (Pipe pipe : pipes) {
            if (!pipe.isActive()) continue;
            int a = nodes.indexOf(pipe.getSource());
            int b = nodes.indexOf(pipe.getTarget());
            if (a < 0 || b < 0) continue;
            double cond = pipe.getConductance();
            adj[a].add(new double[]{b, cond});
            adj[b].add(new double[]{a, cond});
        }

        // --- Gauss-Seidel iterations ---
        for (int iter = 0; iter < ITERATIONS; iter++) {
            for (int i = 0; i < N; i++) {
                Node n = nodes.get(i);
                if (n instanceof Reservoir) continue; // fixed pressure

                if (adj[i].isEmpty()) continue;

                double sumCond = 0, sumCP = 0;
                for (double[] entry : adj[i]) {
                    int j = (int) entry[0];
                    double cond = entry[1];
                    sumCond += cond;
                    sumCP  += cond * P[j];
                }

                // Consumer demand creates a pressure sink; priority amplifies the pull
                // so higher-priority consumers attract more flow when supply is limited.
                double injection = 0;
                if (n instanceof Consumer c) {
                    double priorityWeight = 1.0 + (c.getPriority() - 1) * 0.15; // 1.0 – 2.35
                    injection = -c.getDemand() * 0.6 * priorityWeight;
                }

                if (sumCond > 0) {
                    double target = (sumCP + injection) / sumCond;
                    P[i] = P[i] * (1.0 - DAMPING) + target * DAMPING;
                    P[i] = Math.max(0, Math.min(105, P[i]));
                }
            }
        }

        // --- Apply computed pressures ---
        for (int i = 0; i < N; i++) {
            nodes.get(i).setPressure(P[i]);
        }

        // --- Calculate pipe flow rates ---
        for (Pipe pipe : pipes) {
            Node src = pipe.getSource();
            Node tgt = pipe.getTarget();
            double cond = pipe.getConductance();
            double flow = cond * (src.getPressure() - tgt.getPressure());
            pipe.setFlowRate(flow);
        }

        // --- Update consumer satisfaction ---
        for (Node n : nodes) {
            if (n instanceof Consumer consumer) {
                double inflow = 0;
                for (Pipe pipe : network.getPipesForNode(n)) {
                    double flow = pipe.getFlowRate();
                    if (pipe.getTarget() == n && flow > 0) inflow += flow;
                    else if (pipe.getSource() == n && flow < 0) inflow += -flow;
                }
                consumer.setReceived(inflow);
            }
        }
    }

    public void reset() {
        for (Node n : network.getNodes()) {
            n.setPressure(0);
            if (n instanceof Consumer c) c.setReceived(0);
        }
        for (Pipe p : network.getPipes()) {
            p.setFlowRate(0);
        }
    }
}
