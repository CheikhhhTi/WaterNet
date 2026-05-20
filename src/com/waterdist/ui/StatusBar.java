package com.waterdist.ui;

import javax.swing.*;
import java.awt.*;

public class StatusBar extends JPanel {
    private final JLabel statusLabel;
    private final JLabel statsLabel;
    private final JLabel simLabel;

    public StatusBar() {
        setLayout(new BorderLayout(0, 0));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(190, 190, 190)),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        setBackground(new Color(242, 242, 242));

        statusLabel = new JLabel("Ready  —  select a tool from the toolbar to begin");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        statsLabel = new JLabel("Nodes: 0  |  Pipes: 0");
        statsLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statsLabel.setForeground(new Color(80, 80, 80));
        statsLabel.setHorizontalAlignment(SwingConstants.CENTER);

        simLabel = new JLabel("  Simulation: OFF  ");
        simLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        simLabel.setForeground(new Color(160, 30, 30));

        add(statusLabel, BorderLayout.WEST);
        add(statsLabel,  BorderLayout.CENTER);
        add(simLabel,    BorderLayout.EAST);
    }

    public void setStatus(String msg)  { statusLabel.setText(msg); }
    public void setStats(String msg)   { statsLabel.setText(msg); }

    public void setSimulating(boolean on) {
        simLabel.setText(on ? "  Simulation: RUNNING  " : "  Simulation: OFF  ");
        simLabel.setForeground(on ? new Color(0, 130, 0) : new Color(160, 30, 30));
    }
}
