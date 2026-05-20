package com.waterdist.model;

import java.awt.*;

public class Consumer extends Node {

    public enum ConsumerType {
        RESIDENTIAL("Residential", new Color(46, 125, 50),  "H"),
        INDUSTRIAL ("Industrial",  new Color(230, 81, 0),   "F"),
        COMMERCIAL ("Commercial",  new Color(106, 27, 154), "C");

        public final String label;
        public final Color color;
        public final String symbol;

        ConsumerType(String label, Color color, String symbol) {
            this.label  = label;
            this.color  = color;
            this.symbol = symbol;
        }
    }

    private ConsumerType consumerType;
    private double demand;
    private double received;

    public Consumer(String name, double x, double y, ConsumerType type) {
        super(name, x, y);
        this.consumerType = type;
        this.demand = switch (type) {
            case RESIDENTIAL -> 5.0;
            case INDUSTRIAL  -> 20.0;
            case COMMERCIAL  -> 10.0;
        };
    }

    @Override public String getType()     { return consumerType.label; }
    @Override public Color getBaseColor() { return consumerType.color; }
    @Override public String getSymbol()   { return consumerType.symbol; }

    @Override
    protected void drawSimulationInfo(Graphics2D g2d, int cx, int cy, int r) {
        double satisfaction = demand > 0 ? Math.min(1.0, received / demand) : 1.0;
        Color c;
        if (satisfaction >= 0.9)      c = new Color(0, 160, 0);
        else if (satisfaction >= 0.5) c = new Color(200, 120, 0);
        else                          c = new Color(200, 30, 30);

        g2d.setColor(c);
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 9));
        String txt = String.format("%.0f%%", satisfaction * 100);
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(txt, cx - fm.stringWidth(txt) / 2, cy + r + 26);
    }

    public ConsumerType getConsumerType()    { return consumerType; }
    public double getDemand()                { return demand; }
    public void setDemand(double d)          { this.demand = Math.max(0, d); }
    public double getReceived()              { return received; }
    public void setReceived(double v)        { this.received = Math.max(0, v); }
    public boolean isSatisfied()             { return received >= demand * 0.9; }
    public double getSatisfaction()          { return demand > 0 ? Math.min(1.0, received / demand) : 1.0; }
}
