package com.waterdist.model;

import java.awt.*;

public class Pipe {
    private static int counter = 0;

    private final String id;
    private final Node source;
    private final Node target;
    private double length;
    private double diameter;   // cm
    private double flowRate;   // L/s  (positive = source→target, negative = reverse)
    private boolean leaking;
    private boolean selected;
    private boolean active;

    public Pipe(Node source, Node target) {
        this.id       = "P" + (++counter);
        this.source   = source;
        this.target   = target;
        this.diameter = 20;
        this.active   = true;
        updateLength();
    }

    public void updateLength() {
        double dx = target.getX() - source.getX();
        double dy = target.getY() - source.getY();
        this.length = Math.max(1.0, Math.sqrt(dx * dx + dy * dy) * 0.5);
    }

    /** Conductance proportional to cross-section area / length (simplified Darcy). */
    public double getConductance() {
        return (diameter * diameter) / Math.max(1.0, length);
    }

    public boolean containsPoint(double px, double py) {
        double x1 = source.getX(), y1 = source.getY();
        double x2 = target.getX(), y2 = target.getY();
        double dx = x2 - x1, dy = y2 - y1;
        double len2 = dx * dx + dy * dy;
        if (len2 == 0) return false;
        double t = Math.max(0, Math.min(1, ((px - x1) * dx + (py - y1) * dy) / len2));
        double nx = x1 + t * dx - px;
        double ny = y1 + t * dy - py;
        return nx * nx + ny * ny <= 64; // 8 px tolerance
    }

    public void draw(Graphics2D g2d, boolean simulating) {
        int x1 = (int) source.getX(), y1 = (int) source.getY();
        int x2 = (int) target.getX(), y2 = (int) target.getY();
        float thickness = Math.max(2f, (float) (diameter / 8.0));

        Color pipeColor;
        if (!active) {
            pipeColor = new Color(200, 200, 200);
        } else if (leaking) {
            pipeColor = new Color(220, 50, 50);
        } else if (simulating && Math.abs(flowRate) > 0.1) {
            float intensity = (float) Math.min(1.0, Math.abs(flowRate) / 15.0);
            pipeColor = new Color(
                    (int) (50 + (1 - intensity) * 80),
                    (int) (120 + intensity * 80),
                    220);
        } else {
            pipeColor = new Color(90, 90, 90);
        }

        // Selection highlight
        if (selected) {
            g2d.setColor(new Color(255, 200, 0, 140));
            g2d.setStroke(new BasicStroke(thickness + 5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2d.drawLine(x1, y1, x2, y2);
        }

        g2d.setColor(pipeColor);
        g2d.setStroke(new BasicStroke(thickness, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2d.drawLine(x1, y1, x2, y2);
        g2d.setStroke(new BasicStroke(1));

        // Flow direction arrow at 60% along the pipe
        if (simulating && Math.abs(flowRate) > 0.3) {
            drawFlowArrow(g2d, x1, y1, x2, y2, pipeColor);
        }

        // Leak indicator dot
        if (leaking) {
            int mx = (x1 + x2) / 2, my = (y1 + y2) / 2;
            g2d.setColor(new Color(255, 80, 80));
            g2d.fillOval(mx - 6, my - 6, 12, 12);
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Arial", Font.BOLD, 9));
            g2d.drawString("!", mx - 3, my + 4);
        }

        // Flow rate label
        if (simulating && Math.abs(flowRate) > 0.1) {
            int mx = (x1 + x2) / 2 + 6;
            int my = (y1 + y2) / 2 - 6;
            g2d.setColor(new Color(20, 70, 160));
            g2d.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            g2d.drawString(String.format("%.1f L/s", Math.abs(flowRate)), mx, my);
        }
    }

    private void drawFlowArrow(Graphics2D g2d, int x1, int y1, int x2, int y2, Color color) {
        double dx = x2 - x1, dy = y2 - y1;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 30) return;

        double t = flowRate > 0 ? 0.6 : 0.4;
        double ax = x1 + t * dx;
        double ay = y1 + t * dy;

        double angle = Math.atan2(dy, dx);
        if (flowRate < 0) angle += Math.PI;

        int aLen = 9;
        double aOff = Math.PI / 5;
        int[] xp = {(int) ax,
                (int) (ax - aLen * Math.cos(angle - aOff)),
                (int) (ax - aLen * Math.cos(angle + aOff))};
        int[] yp = {(int) ay,
                (int) (ay - aLen * Math.sin(angle - aOff)),
                (int) (ay - aLen * Math.sin(angle + aOff))};

        g2d.setColor(color.darker());
        g2d.fillPolygon(xp, yp, 3);
    }

    public String getId()             { return id; }
    public Node getSource()           { return source; }
    public Node getTarget()           { return target; }
    public double getLength()         { return length; }
    public void setLength(double l)   { this.length = Math.max(1, l); }
    public double getDiameter()       { return diameter; }
    public void setDiameter(double d) { this.diameter = Math.max(1, d); }
    public double getFlowRate()       { return flowRate; }
    public void setFlowRate(double f) { this.flowRate = f; }
    public boolean isLeaking()        { return leaking; }
    public void setLeaking(boolean l) { this.leaking = l; }
    public boolean isSelected()       { return selected; }
    public void setSelected(boolean s){ this.selected = s; }
    public boolean isActive()         { return active; }
    public void setActive(boolean a)  { this.active = a; }

    public boolean connects(Node a, Node b) {
        return (source == a && target == b) || (source == b && target == a);
    }
}
