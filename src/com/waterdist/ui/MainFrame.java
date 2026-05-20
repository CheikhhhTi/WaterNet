package com.waterdist.ui;

import com.waterdist.model.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainFrame extends JFrame {

    private final WaterNetwork  network      = new WaterNetwork();
    private final NetworkPanel  networkPanel = new NetworkPanel(network);
    private final ControlPanel  controlPanel = new ControlPanel();
    private final StatusBar     statusBar    = new StatusBar();

    // Toolbar buttons
    private final Map<ToolMode, JToggleButton> toolButtons    = new LinkedHashMap<>();
    private final JButton btnSimulate     = new JButton("▶  Simulate");
    private final JButton btnStop         = new JButton("■  Stop");
    private final JButton btnClearFailures = new JButton("✕  Clear Failures");

    public MainFrame() {
        setTitle("Water Distribution System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);

        wireCallbacks();

        setJMenuBar(buildMenuBar());
        setLayout(new BorderLayout());
        add(buildToolBar(),  BorderLayout.NORTH);
        add(networkPanel,    BorderLayout.CENTER);
        add(controlPanel,    BorderLayout.EAST);
        add(statusBar,       BorderLayout.SOUTH);

        // Start with SELECT active
        toolButtons.get(ToolMode.SELECT).setSelected(true);
        statusBar.setStatus(ToolMode.SELECT.hint);
    }

    // ── Callbacks between panels ──────────────────────────────────────────────

    private void wireCallbacks() {
        networkPanel.setOnNetworkChanged(() -> {
            controlPanel.updateStats(network);
            statusBar.setStats(String.format(
                    "Nodes: %d  |  Pipes: %d",
                    network.getNodes().size(),
                    network.getPipes().size()));
        });

        networkPanel.setOnSelectionChanged(() -> {
            Node n = networkPanel.getSelectedNode();
            Pipe p = networkPanel.getSelectedPipe();
            if (n != null) {
                controlPanel.showNode(n);
            } else if (p != null) {
                controlPanel.showPipe(p);
            } else {
                controlPanel.clearSelection();
            }
        });

        networkPanel.setOnEmergencyChanged(() -> {
            boolean inEmergency = networkPanel.getMode() == ToolMode.EMERGENCY
                                  || !networkPanel.getFailedPipes().isEmpty();
            if (inEmergency) {
                controlPanel.showEmergency(
                        networkPanel.getFailedPipes(),
                        networkPanel.getCriticalConsumers(),
                        networkPanel.getAltPaths());
            } else {
                controlPanel.clearSelection();
            }
            btnClearFailures.setEnabled(!networkPanel.getFailedPipes().isEmpty());
            statusBar.setStatus(networkPanel.getMode() == ToolMode.EMERGENCY
                    ? "Emergency mode — click a pipe to toggle failure"
                    : ToolMode.SELECT.hint);
        });
    }

    // ── Menu bar ─────────────────────────────────────────────────────────────

    private JMenuBar buildMenuBar() {
        JMenuBar mb = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        fileMenu.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JMenuItem clearItem = new JMenuItem("Clear Network");
        clearItem.addActionListener(e -> {
            int r = JOptionPane.showConfirmDialog(this,
                    "Clear the entire network?", "Confirm Clear",
                    JOptionPane.YES_NO_OPTION);
            if (r == JOptionPane.YES_OPTION) {
                network.clearAll();
                networkPanel.clearEmergency();
                controlPanel.updateStats(network);
                controlPanel.clearSelection();
                networkPanel.stopSimulation();
                btnClearFailures.setEnabled(false);
                statusBar.setSimulating(false);
                statusBar.setStatus("Network cleared");
                statusBar.setStats("Nodes: 0  |  Pipes: 0");
                networkPanel.repaint();
            }
        });
        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));
        fileMenu.add(clearItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);

        JMenu helpMenu = new JMenu("Help");
        helpMenu.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JMenuItem aboutItem = new JMenuItem("About");
        aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "<html><b>Water Distribution System</b><br>" +
                "A network editor and hydraulic flow simulator.<br><br>" +
                "<b>How to use:</b><br>" +
                "1. Select a node type from the toolbar and click the canvas.<br>" +
                "2. Use <b>Add Pipe</b> to connect two nodes.<br>" +
                "3. Click <b>▶ Simulate</b> to run the flow simulation.<br>" +
                "4. Select any element to edit its properties on the right.<br><br>" +
                "<i>Delete key removes the selected item.</i></html>",
                "About", JOptionPane.INFORMATION_MESSAGE));
        helpMenu.add(aboutItem);

        mb.add(fileMenu);
        mb.add(helpMenu);
        return mb;
    }

    // ── Toolbar ───────────────────────────────────────────────────────────────

    private JToolBar buildToolBar() {
        JToolBar tb = new JToolBar();
        tb.setFloatable(false);
        tb.setBackground(new Color(44, 62, 80));
        tb.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));

        ButtonGroup bg = new ButtonGroup();

        // Tool definitions: mode → (icon text, background color)
        Object[][] tools = {
            {ToolMode.SELECT,                   "⬡  Select",       new Color(70, 90, 110)},
            {null,                              null,              null}, // separator
            {ToolMode.ADD_RESERVOIR,            "≈  Reservoir",    new Color(21, 101, 192)},
            {ToolMode.ADD_JUNCTION,             "+  Junction",     new Color(80, 80, 80)},
            {ToolMode.ADD_CONSUMER_RESIDENTIAL, "H  House",        new Color(46, 125, 50)},
            {ToolMode.ADD_CONSUMER_INDUSTRIAL,  "F  Factory",      new Color(200, 70, 0)},
            {ToolMode.ADD_CONSUMER_COMMERCIAL,  "C  Commercial",   new Color(106, 27, 154)},
            {null,                              null,              null}, // separator
            {ToolMode.ADD_PIPE,                 "—  Add Pipe",     new Color(60, 110, 140)},
            {ToolMode.DELETE,                   "✕  Delete",       new Color(160, 40, 40)},
            {null,                              null,              null},
            {ToolMode.EMERGENCY,                "⚠  Emergency",    new Color(160, 80, 0)},
        };

        for (Object[] row : tools) {
            if (row[0] == null) { tb.addSeparator(new Dimension(12, 0)); continue; }

            ToolMode toolMode  = (ToolMode) row[0];
            String   label     = (String)   row[1];
            Color    baseColor = (Color)    row[2];

            JToggleButton btn = styledToggle(label, baseColor);
            btn.setToolTipText(toolMode.hint);
            bg.add(btn);
            btn.addActionListener(e -> {
                networkPanel.setMode(toolMode);
                statusBar.setStatus(toolMode.hint);
            });
            toolButtons.put(toolMode, btn);
            tb.add(btn);
        }

        tb.addSeparator(new Dimension(20, 0));

        // Simulation controls
        styleSimButton(btnSimulate, new Color(0, 140, 0));
        btnSimulate.addActionListener(e -> {
            if (!networkPanel.isSimulating()) {
                networkPanel.startSimulation();
                statusBar.setSimulating(true);
                statusBar.setStatus("Simulation running…");
                btnSimulate.setEnabled(false);
                btnStop.setEnabled(true);
            }
        });

        styleSimButton(btnStop, new Color(160, 40, 40));
        btnStop.setEnabled(false);
        btnStop.addActionListener(e -> {
            networkPanel.stopSimulation();
            controlPanel.updateStats(network);
            statusBar.setSimulating(false);
            statusBar.setStatus("Simulation stopped");
            btnSimulate.setEnabled(true);
            btnStop.setEnabled(false);
        });

        tb.add(btnSimulate);
        tb.add(Box.createHorizontalStrut(6));
        tb.add(btnStop);

        tb.addSeparator(new Dimension(16, 0));

        styleSimButton(btnClearFailures, new Color(140, 70, 0));
        btnClearFailures.setEnabled(false);
        btnClearFailures.addActionListener(e -> {
            networkPanel.clearEmergency();
            btnClearFailures.setEnabled(false);
            statusBar.setStatus("Emergency cleared");
        });
        tb.add(btnClearFailures);

        return tb;
    }

    private static JToggleButton styledToggle(String text, Color bg) {
        JToggleButton b = new JToggleButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setForeground(Color.WHITE);
        b.setBackground(bg);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(110, 30));

        // Highlight when selected
        b.addChangeListener(e -> {
            if (b.isSelected()) {
                b.setBackground(bg.brighter());
                b.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
                b.setBorderPainted(true);
            } else {
                b.setBackground(bg);
                b.setBorderPainted(false);
            }
        });
        return b;
    }

    private static void styleSimButton(JButton b, Color bg) {
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(bg);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(130, 30));
    }
}
