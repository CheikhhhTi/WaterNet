package com.waterdist.model;

import java.awt.*;

public class Reservoir extends Node {
    private double capacity;
    private double level;
    private double supplyRate;

    public Reservoir(String name, double x, double y) {
        super(name, x, y);
        this.capacity = 10000;
        this.level = 8000;
        this.supplyRate = 50;
        this.pressure = 100;
    }

    @Override public String getType()      { return "Reservoir"; }
    @Override public Color getBaseColor()  { return new Color(21, 101, 192); }
    @Override public String getSymbol()    { return "≈"; } // ≈

    @Override
    protected void drawSimulationInfo(Graphics2D g2d, int cx, int cy, int r) {
        // Water fill bar inside the node
        double ratio = getFillRatio();
        int barH = (int) (r * 1.4 * ratio);
        g2d.setColor(new Color(100, 180, 255, 80));
        g2d.fillRect(cx - r + 4, cy + r / 2 - barH + 4, r * 2 - 8, barH);

        super.drawSimulationInfo(g2d, cx, cy, r);

        String fill = String.format("%.0f%%", ratio * 100);
        g2d.setColor(new Color(0, 60, 140));
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 9));
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(fill, cx - fm.stringWidth(fill) / 2, cy + r + 36);
    }

    public double getCapacity()             { return capacity; }
    public void setCapacity(double c)       { this.capacity = Math.max(1, c); }
    public double getLevel()                { return level; }
    public void setLevel(double l)          { this.level = Math.max(0, Math.min(l, capacity)); }
    public double getSupplyRate()           { return supplyRate; }
    public void setSupplyRate(double r)     { this.supplyRate = Math.max(0, r); }
    public double getFillRatio()            { return level / capacity; }
}
