package com.waterdist.model;

import java.awt.*;

public class Junction extends Node {
    private double inflow;
    private double outflow;

    public Junction(String name, double x, double y) {
        super(name, x, y);
    }

    @Override public String getType()     { return "Junction"; }
    @Override public Color getBaseColor() { return new Color(97, 97, 97); }
    @Override public String getSymbol()   { return "+"; }

    public double getInflow()         { return inflow; }
    public void setInflow(double v)   { this.inflow = v; }
    public double getOutflow()        { return outflow; }
    public void setOutflow(double v)  { this.outflow = v; }
}
