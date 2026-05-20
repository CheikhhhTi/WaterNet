package com.waterdist.ui;

import com.waterdist.model.*;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.*;
import java.util.List;

public class ControlPanel extends JPanel {

    // ── Network stats labels ──────────────────────────────────────────────────
    private final JLabel lblNodes    = stat("0");
    private final JLabel lblPipes    = stat("0");
    private final JLabel lblSupply   = stat("0 L/s");
    private final JLabel lblDemand   = stat("0 L/s");
    private final JLabel lblDelivery = stat("—");

    // ── Properties fields ─────────────────────────────────────────────────────
    private final JPanel propContent  = new JPanel();
    private final JLabel propTitle    = new JLabel("Properties");

    // ── Editable fields (reused) ─────────────────────────────────────────────
    private JTextField fldName;
    private JTextField fldValue1;
    private JTextField fldValue2;
    private JTextField fldValue3;

    private Object currentItem; // Node or Pipe currently shown

    public ControlPanel() {
        setLayout(new BorderLayout(0, 6));
        setPreferredSize(new Dimension(210, 0));
        setBackground(new Color(248, 248, 250));
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(200, 200, 204)));

        add(buildStatsPanel(), BorderLayout.NORTH);
        add(buildPropertiesPanel(), BorderLayout.CENTER);
    }

    // ── Stats panel ───────────────────────────────────────────────────────────

    private JPanel buildStatsPanel() {
        JPanel p = new JPanel(new GridLayout(0, 2, 4, 4));
        p.setBackground(new Color(248, 248, 250));
        p.setBorder(new CompoundBorder(
                new TitledBorder(new LineBorder(new Color(200, 200, 204)), "Network",
                        TitledBorder.LEFT, TitledBorder.TOP,
                        new Font("Segoe UI", Font.BOLD, 12), new Color(50, 50, 60)),
                new EmptyBorder(4, 6, 8, 6)));

        addStatRow(p, "Nodes:",     lblNodes);
        addStatRow(p, "Pipes:",     lblPipes);
        addStatRow(p, "Supply:",    lblSupply);
        addStatRow(p, "Demand:",    lblDemand);
        addStatRow(p, "Delivered:", lblDelivery);
        return p;
    }

    private static void addStatRow(JPanel p, String key, JLabel val) {
        JLabel k = new JLabel(key);
        k.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        k.setForeground(new Color(80, 80, 90));
        val.setFont(new Font("Segoe UI", Font.BOLD, 12));
        val.setForeground(new Color(30, 80, 160));
        p.add(k); p.add(val);
    }

    private static JLabel stat(String txt) {
        JLabel l = new JLabel(txt);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return l;
    }

    // ── Properties panel ─────────────────────────────────────────────────────

    private JScrollPane buildPropertiesPanel() {
        propContent.setLayout(new BoxLayout(propContent, BoxLayout.Y_AXIS));
        propContent.setBackground(new Color(248, 248, 250));
        propContent.setBorder(new EmptyBorder(4, 8, 8, 8));

        propTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        propTitle.setBorder(new CompoundBorder(
                new MatteBorder(1, 0, 0, 0, new Color(200, 200, 204)),
                new EmptyBorder(6, 0, 6, 0)));
        propTitle.setAlignmentX(LEFT_ALIGNMENT);

        propContent.add(propTitle);
        setNoSelection();

        JScrollPane scroll = new JScrollPane(propContent,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(new Color(248, 248, 250));
        return scroll;
    }

    // ── Public update methods ─────────────────────────────────────────────────

    public void updateStats(WaterNetwork net) {
        lblNodes.setText(String.valueOf(net.getNodes().size()));
        lblPipes.setText(String.valueOf(net.getPipes().size()));
        lblSupply.setText(String.format("%.1f L/s", net.getTotalSupply()));
        lblDemand.setText(String.format("%.1f L/s", net.getTotalDemand()));
        double demand = net.getTotalDemand();
        if (demand > 0) {
            double pct = net.getTotalReceived() / demand * 100;
            lblDelivery.setText(String.format("%.0f%%", Math.min(100, pct)));
            lblDelivery.setForeground(pct >= 90 ? new Color(0, 140, 0)
                    : pct >= 50 ? new Color(200, 100, 0) : new Color(200, 30, 30));
        } else {
            lblDelivery.setText("—");
            lblDelivery.setForeground(new Color(30, 80, 160));
        }
    }

    public void showNode(Node node) {
        currentItem = node;
        rebuildProperties(node);
    }

    public void showPipe(Pipe pipe) {
        currentItem = pipe;
        rebuildProperties(pipe);
    }

    public void clearSelection() {
        currentItem = null;
        setNoSelection();
    }

    public void showEmergency(Set<Pipe> failed, List<Consumer> critical, Map<Consumer, List<Node>> paths) {
        currentItem = null;
        propTitle.setText("Emergency Report");
        clearPropContent();

        addReadOnly("Failed pipes:", String.valueOf(failed.size()));
        propContent.add(Box.createVerticalStrut(6));

        if (!critical.isEmpty()) {
            JLabel h = sectionHeader("⚠ No supply:", new Color(180, 0, 0));
            propContent.add(h);
            for (Consumer c : critical) {
                JLabel l = new JLabel("  • " + c.getName() + " (" + c.getType() + ")");
                l.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                l.setForeground(new Color(180, 0, 0));
                l.setAlignmentX(LEFT_ALIGNMENT);
                propContent.add(l);
            }
            propContent.add(Box.createVerticalStrut(6));
        }

        if (!paths.isEmpty()) {
            JLabel h = sectionHeader("✓ Alternative routes:", new Color(0, 110, 0));
            propContent.add(h);
            for (Map.Entry<Consumer, List<Node>> entry : paths.entrySet()) {
                Consumer   c    = entry.getKey();
                List<Node> path = entry.getValue();

                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < path.size(); i++) {
                    if (i > 0) sb.append(" → ");
                    sb.append(path.get(i).getName());
                }

                JLabel name = new JLabel("  • " + c.getName() + ":");
                name.setFont(new Font("Segoe UI", Font.BOLD, 11));
                name.setForeground(new Color(0, 100, 0));
                name.setAlignmentX(LEFT_ALIGNMENT);
                propContent.add(name);

                JLabel route = new JLabel("<html><font color='#005500'>&nbsp;&nbsp;&nbsp;&nbsp;" + sb + "</font></html>");
                route.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                route.setAlignmentX(LEFT_ALIGNMENT);
                propContent.add(route);
            }
            propContent.add(Box.createVerticalStrut(6));
        }

        if (failed.isEmpty()) {
            JLabel hint = new JLabel("<html><i>Click a pipe on the canvas<br>to mark it as failed.</i></html>");
            hint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            hint.setForeground(new Color(100, 100, 120));
            hint.setAlignmentX(LEFT_ALIGNMENT);
            propContent.add(hint);
        }

        propContent.revalidate();
        propContent.repaint();
    }

    private JLabel sectionHeader(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l.setForeground(color);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    // ── Property form builders ────────────────────────────────────────────────

    private void setNoSelection() {
        propTitle.setText("Properties");
        clearPropContent();
        JLabel hint = new JLabel("<html><i>Select a node or pipe<br>to view / edit its properties.</i></html>");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        hint.setForeground(new Color(120, 120, 130));
        hint.setAlignmentX(LEFT_ALIGNMENT);
        propContent.add(hint);
        propContent.revalidate();
        propContent.repaint();
    }

    private void rebuildProperties(Node node) {
        propTitle.setText(node.getType() + " — " + node.getName());
        clearPropContent();

        fldName = addField("Name:", node.getName());
        addPrioritySpinner(node);

        if (node instanceof Reservoir r) {
            fldValue1 = addField("Capacity (L):", String.format("%.0f", r.getCapacity()));
            fldValue2 = addField("Level (L):",    String.format("%.0f", r.getLevel()));
            fldValue3 = addField("Supply (L/s):", String.format("%.1f", r.getSupplyRate()));
        } else if (node instanceof Consumer c) {
            addReadOnly("Type:", c.getConsumerType().label);
            fldValue1 = addField("Demand (L/s):", String.format("%.1f", c.getDemand()));
            fldValue2 = null;
            fldValue3 = null;
            addReadOnly("Received (L/s):", String.format("%.2f", c.getReceived()));
        } else if (node instanceof Junction) {
            addReadOnly("Pressure (kPa):", String.format("%.1f", node.getPressure()));
            fldValue1 = fldValue2 = fldValue3 = null;
        }

        propContent.add(Box.createVerticalStrut(8));
        JButton applyBtn = styledButton("Apply Changes", new Color(30, 100, 200));
        applyBtn.addActionListener(e -> applyNodeChanges(node));
        propContent.add(applyBtn);

        propContent.revalidate();
        propContent.repaint();
    }

    private void rebuildProperties(Pipe pipe) {
        propTitle.setText("Pipe  " + pipe.getSource().getName() + " → " + pipe.getTarget().getName());
        clearPropContent();

        addReadOnly("Source:",    pipe.getSource().getName());
        addReadOnly("Target:",    pipe.getTarget().getName());
        addReadOnly("Length (m):", String.format("%.0f", pipe.getLength()));
        fldValue1 = addField("Diameter (cm):", String.format("%.0f", pipe.getDiameter()));
        addReadOnly("Flow (L/s):", String.format("%.2f", Math.abs(pipe.getFlowRate())));

        propContent.add(Box.createVerticalStrut(8));

        JCheckBox leakBox = new JCheckBox("Mark as leaking", pipe.isLeaking());
        leakBox.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        leakBox.setBackground(new Color(248, 248, 250));
        leakBox.setAlignmentX(LEFT_ALIGNMENT);
        leakBox.addActionListener(e -> pipe.setLeaking(leakBox.isSelected()));
        propContent.add(leakBox);

        propContent.add(Box.createVerticalStrut(6));
        JButton applyBtn = styledButton("Apply Changes", new Color(30, 100, 200));
        applyBtn.addActionListener(e -> applyPipeChanges(pipe));
        propContent.add(applyBtn);

        propContent.revalidate();
        propContent.repaint();
    }

    private static double parseDouble(String text) {
        return Double.parseDouble(text.trim().replace(',', '.'));
    }

    private void applyNodeChanges(Node node) {
        if (fldName != null && !fldName.getText().isBlank()) {
            node.setName(fldName.getText().trim());
            propTitle.setText(node.getType() + " — " + node.getName());
        }
        try {
            if (node instanceof Reservoir r) {
                if (fldValue1 != null) r.setCapacity(parseDouble(fldValue1.getText()));
                if (fldValue2 != null) r.setLevel(parseDouble(fldValue2.getText()));
                if (fldValue3 != null) r.setSupplyRate(parseDouble(fldValue3.getText()));
            } else if (node instanceof Consumer c) {
                if (fldValue1 != null) c.setDemand(parseDouble(fldValue1.getText()));
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid number format.", "Input Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void applyPipeChanges(Pipe pipe) {
        try {
            if (fldValue1 != null) pipe.setDiameter(parseDouble(fldValue1.getText()));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid number format.", "Input Error", JOptionPane.WARNING_MESSAGE);
        }
    }

    // ── Form helpers ──────────────────────────────────────────────────────────

    private JTextField addField(String label, String value) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        propContent.add(lbl);

        JTextField tf = new JTextField(value);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        tf.setAlignmentX(LEFT_ALIGNMENT);
        propContent.add(tf);
        propContent.add(Box.createVerticalStrut(4));
        return tf;
    }

    private void addPrioritySpinner(Node node) {
        JLabel lbl = new JLabel("Priority (1 = low, 10 = high):");
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        propContent.add(lbl);

        SpinnerNumberModel mdl = new SpinnerNumberModel(node.getPriority(), 1, 10, 1);
        JSpinner spinner = new JSpinner(mdl);
        spinner.setFont(new Font("Segoe UI", Font.BOLD, 13));
        spinner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        spinner.setAlignmentX(LEFT_ALIGNMENT);
        // Apply immediately on change — no need to press Apply
        spinner.addChangeListener(e -> node.setPriority((int) spinner.getValue()));
        propContent.add(spinner);
        propContent.add(Box.createVerticalStrut(6));
    }

    private void addReadOnly(String label, String value) {
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lbl.setForeground(new Color(80, 80, 90));
        lbl.setAlignmentX(LEFT_ALIGNMENT);

        JLabel val = new JLabel(value);
        val.setFont(new Font("Segoe UI", Font.BOLD, 12));
        val.setForeground(new Color(40, 40, 50));
        val.setAlignmentX(LEFT_ALIGNMENT);

        propContent.add(lbl);
        propContent.add(val);
        propContent.add(Box.createVerticalStrut(4));
    }

    private JButton styledButton(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setBackground(bg);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        return b;
    }

    private void clearPropContent() {
        // Keep propTitle (index 0), remove everything after it
        Component[] comps = propContent.getComponents();
        for (int i = comps.length - 1; i >= 1; i--) {
            propContent.remove(comps[i]);
        }
        fldName = fldValue1 = fldValue2 = fldValue3 = null;
    }
}
