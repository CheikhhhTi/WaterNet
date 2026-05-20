package com.waterdist.model;

import java.awt.*;

public abstract class Node {
    private static int counter = 0;

    protected final String id;
    protected String name;
    protected double x, y;
    protected double pressure;
    protected int priority = 5;   // 1 (lowest) – 10 (highest)
    protected boolean selected;

    public static final int RADIUS = 24;

    public Node(String name, double x, double y) {
        this.id = "N" + (++counter);
        this.name = name;
        this.x = x;
        this.y = y;
        this.pressure = 0;
    }

    public abstract String getType();
    public abstract Color getBaseColor();
    public abstract String getSymbol();

    public boolean contains(double px, double py) {
        double dx = px - x, dy = py - y;
        return dx * dx + dy * dy <= (double) RADIUS * RADIUS;
    }

    public void draw(Graphics2D g2d, boolean simulating) {
        int cx = (int) x, cy = (int) y, r = RADIUS;

        // Drop shadow
        g2d.setColor(new Color(0, 0, 0, 40));
        g2d.fillOval(cx - r + 3, cy - r + 3, r * 2, r * 2);

        // Base fill with gradient
        Color base = getBaseColor();
        GradientPaint gp = new GradientPaint(
                cx - r / 2f, cy - r / 2f, base.brighter(),
                cx + r / 2f, cy + r / 2f, base.darker());
        g2d.setPaint(gp);
        g2d.fillOval(cx - r, cy - r, r * 2, r * 2);

        // Selection ring or border
        if (selected) {
            g2d.setColor(new Color(255, 200, 0));
            g2d.setStroke(new BasicStroke(3.5f));
            g2d.drawOval(cx - r - 3, cy - r - 3, (r + 3) * 2, (r + 3) * 2);
        } else {
            g2d.setColor(base.darker().darker());
            g2d.setStroke(new BasicStroke(1.5f));
            g2d.drawOval(cx - r, cy - r, r * 2, r * 2);
        }
        g2d.setStroke(new BasicStroke(1));

        // Symbol
        g2d.setColor(new Color(255, 255, 255, 220));
        g2d.setFont(new Font("Segoe UI Symbol", Font.BOLD, 15));
        FontMetrics fm = g2d.getFontMetrics();
        String sym = getSymbol();
        g2d.drawString(sym, cx - fm.stringWidth(sym) / 2, cy + fm.getAscent() / 2 - 1);

        // Name label
        g2d.setPaint(null);
        g2d.setColor(new Color(40, 40, 40));
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        fm = g2d.getFontMetrics();
        g2d.drawString(name, cx - fm.stringWidth(name) / 2, cy + r + 14);

        if (simulating) {
            drawSimulationInfo(g2d, cx, cy, r);
        }
    }

    protected void drawSimulationInfo(Graphics2D g2d, int cx, int cy, int r) {
        String txt = String.format("%.0f kPa", pressure);
        g2d.setColor(new Color(0, 80, 180));
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 9));
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(txt, cx - fm.stringWidth(txt) / 2, cy + r + 26);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String n) { this.name = n; }
    public double getX() { return x; }
    public double getY() { return y; }
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public void setPosition(double x, double y) { this.x = x; this.y = y; }
    public double getPressure() { return pressure; }
    public void setPressure(double p) { this.pressure = Math.max(0, p); }
    public int getPriority()          { return priority; }
    public void setPriority(int p)    { this.priority = Math.max(1, Math.min(10, p)); }
    public boolean isSelected()       { return selected; }
    public void setSelected(boolean s){ this.selected = s; }
}
