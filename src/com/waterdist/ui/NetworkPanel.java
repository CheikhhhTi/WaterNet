package com.waterdist.ui;

import com.waterdist.model.*;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

public class NetworkPanel extends JPanel {
    private final WaterNetwork  network;
    private final FlowSimulator simulator;
    private final PathFinder    pathFinder;

    private ToolMode mode = ToolMode.SELECT;
    private Node selectedNode;
    private Pipe selectedPipe;
    private Node pipeStart;
    private Point mousePos;
    private Point dragOrigin;

    private boolean simulating = false;
    private Timer   simTimer;

    // ── emergency state ───────────────────────────────────────────────────────
    private final Set<Pipe>                   failedPipes      = new HashSet<>();
    private       List<Consumer>              criticalConsumers = Collections.emptyList();
    private       Map<Consumer, List<Node>>   altPaths          = Collections.emptyMap();

    // ── callbacks ─────────────────────────────────────────────────────────────
    private Runnable onNetworkChanged;
    private Runnable onSelectionChanged;
    private Runnable onEmergencyChanged;

    public NetworkPanel(WaterNetwork network) {
        this.network    = network;
        this.simulator  = new FlowSimulator(network);
        this.pathFinder = new PathFinder(network);
        setBackground(Color.WHITE);
        setFocusable(true);

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { handlePressed(e); }
            @Override public void mouseReleased(MouseEvent e) { dragOrigin = null; }
            @Override public void mouseDragged(MouseEvent e)  { handleDragged(e); }
            @Override public void mouseMoved(MouseEvent e) {
                mousePos = e.getPoint();
                if (mode == ToolMode.ADD_PIPE && pipeStart != null) repaint();
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE || e.getKeyCode() == KeyEvent.VK_BACK_SPACE)
                    deleteSelected();
            }
        });
    }

    // ── painting ─────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,      RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING,         RenderingHints.VALUE_RENDER_QUALITY);

        drawGrid(g2d);
        for (Pipe p : network.getPipes()) p.draw(g2d, simulating);
        for (Node n : network.getNodes()) n.draw(g2d, simulating);
        drawPreview(g2d);
        if (!failedPipes.isEmpty()) drawEmergencyOverlay(g2d);
        drawLegend(g2d);
        g2d.dispose();
    }

    private void drawGrid(Graphics2D g2d) {
        g2d.setColor(new Color(235, 235, 240));
        int step = 30;
        for (int x = 0; x < getWidth();  x += step) g2d.drawLine(x, 0, x, getHeight());
        for (int y = 0; y < getHeight(); y += step) g2d.drawLine(0, y, getWidth(), y);
        g2d.setColor(new Color(210, 210, 218));
        for (int x = 0; x < getWidth();  x += step * 6) g2d.drawLine(x, 0, x, getHeight());
        for (int y = 0; y < getHeight(); y += step * 6) g2d.drawLine(0, y, getWidth(), y);
    }

    private void drawPreview(Graphics2D g2d) {
        if (mode == ToolMode.ADD_PIPE && pipeStart != null && mousePos != null) {
            g2d.setColor(new Color(0, 120, 255, 160));
            g2d.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    0, new float[]{8, 5}, 0));
            g2d.drawLine((int) pipeStart.getX(), (int) pipeStart.getY(),
                    mousePos.x, mousePos.y);
            g2d.setStroke(new BasicStroke(1));
        }
    }

    // ── emergency overlay ─────────────────────────────────────────────────────

    private void drawEmergencyOverlay(Graphics2D g2d) {
        // 1. Draw alternative paths first (under the failure markers)
        for (List<Node> path : altPaths.values()) {
            drawAlternativePath(g2d, path);
        }
        // 2. Draw failed pipes on top
        for (Pipe pipe : failedPipes) {
            drawFailedPipe(g2d, pipe);
        }
        // 3. Draw warning rings around critical consumers
        for (Consumer c : criticalConsumers) {
            drawCriticalWarning(g2d, c);
        }
    }

    private void drawFailedPipe(Graphics2D g2d, Pipe pipe) {
        int x1 = (int) pipe.getSource().getX(), y1 = (int) pipe.getSource().getY();
        int x2 = (int) pipe.getTarget().getX(), y2 = (int) pipe.getTarget().getY();

        // Red thick stroke
        g2d.setColor(new Color(210, 0, 0, 200));
        g2d.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2d.drawLine(x1, y1, x2, y2);
        g2d.setStroke(new BasicStroke(1));

        // Draw X marks along the pipe
        double dx = x2 - x1, dy = y2 - y1;
        double len = Math.sqrt(dx * dx + dy * dy);
        int marks = Math.max(1, (int) (len / 45));
        g2d.setFont(new Font("Segoe UI Symbol", Font.BOLD, 12));
        g2d.setColor(Color.WHITE);
        FontMetrics fm = g2d.getFontMetrics();
        String x = "✕";
        int sw = fm.stringWidth(x);
        for (int i = 1; i <= marks; i++) {
            double t = (double) i / (marks + 1);
            int mx = (int) (x1 + t * dx);
            int my = (int) (y1 + t * dy);
            g2d.drawString(x, mx - sw / 2, my + fm.getAscent() / 2 - 1);
        }

        // "FAILED" label at midpoint
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 9));
        g2d.setColor(new Color(180, 0, 0));
        String lbl = "FAILED";
        fm = g2d.getFontMetrics();
        int mx = (x1 + x2) / 2, my = (y1 + y2) / 2;
        // offset perpendicular to pipe
        double ang = Math.atan2(dy, dx);
        int ox = (int) (-Math.sin(ang) * 12);
        int oy = (int) ( Math.cos(ang) * 12);
        g2d.drawString(lbl, mx + ox - fm.stringWidth(lbl) / 2, my + oy + fm.getAscent() / 2);
    }

    private void drawAlternativePath(Graphics2D g2d, List<Node> path) {
        if (path.size() < 2) return;
        g2d.setColor(new Color(0, 200, 60, 170));
        g2d.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                0, new float[]{14, 6}, 0));
        for (int i = 0; i < path.size() - 1; i++) {
            Node a = path.get(i), b = path.get(i + 1);
            g2d.drawLine((int) a.getX(), (int) a.getY(), (int) b.getX(), (int) b.getY());
        }
        g2d.setStroke(new BasicStroke(1));

        // Arrow at each segment midpoint
        g2d.setColor(new Color(0, 160, 40));
        for (int i = 0; i < path.size() - 1; i++) {
            Node a = path.get(i), b = path.get(i + 1);
            drawPathArrow(g2d, a.getX(), a.getY(), b.getX(), b.getY());
        }
    }

    private void drawPathArrow(Graphics2D g2d, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1, dy = y2 - y1;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len < 30) return;
        double ax = x1 + 0.55 * dx, ay = y1 + 0.55 * dy;
        double angle = Math.atan2(dy, dx);
        double off = Math.PI / 5;
        int aLen = 10;
        int[] xp = {(int) ax,
                (int) (ax - aLen * Math.cos(angle - off)),
                (int) (ax - aLen * Math.cos(angle + off))};
        int[] yp = {(int) ay,
                (int) (ay - aLen * Math.sin(angle - off)),
                (int) (ay - aLen * Math.sin(angle + off))};
        g2d.fillPolygon(xp, yp, 3);
    }

    private void drawCriticalWarning(Graphics2D g2d, Consumer c) {
        int cx = (int) c.getX(), cy = (int) c.getY(), r = Node.RADIUS + 6;
        g2d.setColor(new Color(210, 0, 0, 200));
        g2d.setStroke(new BasicStroke(3));
        g2d.drawOval(cx - r, cy - r, r * 2, r * 2);
        g2d.setStroke(new BasicStroke(1));

        g2d.setColor(new Color(190, 0, 0));
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 9));
        String txt = "NO SUPPLY";
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(txt, cx - fm.stringWidth(txt) / 2, cy + Node.RADIUS + 38);
    }

    private void drawLegend(Graphics2D g2d) {
        int lx = 10, ly = 10;
        boolean emergency = !failedPipes.isEmpty();
        int rh = emergency ? 175 : 135;
        int rw = 150;

        g2d.setColor(new Color(255, 255, 255, 210));
        g2d.fillRoundRect(lx, ly, rw, rh, 10, 10);
        g2d.setColor(new Color(180, 180, 180));
        g2d.setStroke(new BasicStroke(1));
        g2d.drawRoundRect(lx, ly, rw, rh, 10, 10);

        g2d.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g2d.setColor(new Color(50, 50, 50));
        g2d.drawString("Legend", lx + 8, ly + 16);

        Object[][] items = {
            {new Color(21, 101, 192),  "Reservoir"},
            {new Color(97, 97, 97),    "Junction"},
            {new Color(46, 125, 50),   "Residential"},
            {new Color(230, 81, 0),    "Industrial"},
            {new Color(106, 27, 154),  "Commercial"},
        };
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        for (int i = 0; i < items.length; i++) {
            int y = ly + 30 + i * 19;
            g2d.setColor((Color) items[i][0]);
            g2d.fillOval(lx + 8, y - 8, 12, 12);
            g2d.setColor(new Color(50, 50, 50));
            g2d.drawString((String) items[i][1], lx + 26, y + 1);
        }

        if (emergency) {
            int ey = ly + 30 + items.length * 19 + 4;
            g2d.setColor(new Color(200, 200, 200));
            g2d.drawLine(lx + 6, ey, lx + rw - 6, ey);
            ey += 12;
            g2d.setColor(new Color(210, 0, 0));
            g2d.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2d.drawLine(lx + 8, ey, lx + 20, ey);
            g2d.setStroke(new BasicStroke(1));
            g2d.setColor(new Color(80, 0, 0));
            g2d.drawString("Failed pipe", lx + 26, ey + 4);
            ey += 16;
            g2d.setColor(new Color(0, 200, 60, 200));
            g2d.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    0, new float[]{8, 4}, 0));
            g2d.drawLine(lx + 8, ey, lx + 20, ey);
            g2d.setStroke(new BasicStroke(1));
            g2d.setColor(new Color(0, 80, 0));
            g2d.drawString("Alt. route", lx + 26, ey + 4);
        }
    }

    // ── mouse handling ────────────────────────────────────────────────────────

    private void handlePressed(MouseEvent e) {
        requestFocusInWindow();
        double x = e.getX(), y = e.getY();
        clearSelection();

        switch (mode) {
            case SELECT -> {
                Node n = network.findNodeAt(x, y);
                if (n != null) {
                    selectedNode = n;
                    n.setSelected(true);
                    dragOrigin = e.getPoint();
                } else {
                    Pipe p = network.findPipeAt(x, y);
                    if (p != null) { selectedPipe = p; p.setSelected(true); }
                }
                fireSelectionChanged();
            }
            case ADD_RESERVOIR -> {
                network.addNode(new Reservoir("Res" + (network.countByType(Reservoir.class) + 1), x, y));
                fireNetworkChanged();
            }
            case ADD_JUNCTION -> {
                network.addNode(new Junction("J" + (network.countByType(Junction.class) + 1), x, y));
                fireNetworkChanged();
            }
            case ADD_CONSUMER_RESIDENTIAL -> {
                network.addNode(new Consumer("H" + (network.countByType(Consumer.class) + 1), x, y, Consumer.ConsumerType.RESIDENTIAL));
                fireNetworkChanged();
            }
            case ADD_CONSUMER_INDUSTRIAL -> {
                network.addNode(new Consumer("I" + (network.countByType(Consumer.class) + 1), x, y, Consumer.ConsumerType.INDUSTRIAL));
                fireNetworkChanged();
            }
            case ADD_CONSUMER_COMMERCIAL -> {
                network.addNode(new Consumer("C" + (network.countByType(Consumer.class) + 1), x, y, Consumer.ConsumerType.COMMERCIAL));
                fireNetworkChanged();
            }
            case ADD_PIPE -> {
                Node hit = network.findNodeAt(x, y);
                if (hit != null) {
                    if (pipeStart == null) {
                        pipeStart = hit;
                        hit.setSelected(true);
                    } else if (pipeStart != hit) {
                        boolean added = network.addPipe(pipeStart, hit);
                        pipeStart.setSelected(false);
                        pipeStart = null;
                        if (added) fireNetworkChanged();
                    }
                }
            }
            case DELETE -> {
                Node n = network.findNodeAt(x, y);
                if (n != null) { network.removeNode(n); }
                else { Pipe p = network.findPipeAt(x, y); if (p != null) network.removePipe(p); }
                fireNetworkChanged();
            }
            case EMERGENCY -> {
                Pipe hit = network.findPipeAt(x, y);
                if (hit != null) {
                    if (failedPipes.contains(hit)) failedPipes.remove(hit);
                    else                            failedPipes.add(hit);
                    recomputeEmergency();
                    fireEmergencyChanged();
                }
            }
        }
        repaint();
    }

    private void handleDragged(MouseEvent e) {
        mousePos = e.getPoint();
        if (mode == ToolMode.SELECT && selectedNode != null && dragOrigin != null) {
            double dx = e.getX() - dragOrigin.getX();
            double dy = e.getY() - dragOrigin.getY();
            selectedNode.setPosition(selectedNode.getX() + dx, selectedNode.getY() + dy);
            dragOrigin = e.getPoint();
            network.getPipesForNode(selectedNode).forEach(Pipe::updateLength);
            repaint();
        }
        if (mode == ToolMode.ADD_PIPE && pipeStart != null) repaint();
    }

    private void deleteSelected() {
        if (selectedNode != null) {
            failedPipes.removeIf(p -> p.getSource() == selectedNode || p.getTarget() == selectedNode);
            network.removeNode(selectedNode);
            selectedNode = null;
            recomputeEmergency();
            fireNetworkChanged();
            fireEmergencyChanged();
        } else if (selectedPipe != null) {
            failedPipes.remove(selectedPipe);
            network.removePipe(selectedPipe);
            selectedPipe = null;
            recomputeEmergency();
            fireNetworkChanged();
            fireEmergencyChanged();
        }
        repaint();
    }

    // ── emergency logic ───────────────────────────────────────────────────────

    private void recomputeEmergency() {
        if (failedPipes.isEmpty()) {
            criticalConsumers = Collections.emptyList();
            altPaths          = Collections.emptyMap();
        } else {
            criticalConsumers = pathFinder.findAffectedConsumers(failedPipes);
            altPaths          = pathFinder.findAlternativePaths(failedPipes);
        }
    }

    public void clearEmergency() {
        failedPipes.clear();
        criticalConsumers = Collections.emptyList();
        altPaths          = Collections.emptyMap();
        fireEmergencyChanged();
        repaint();
    }

    public Set<Pipe>                 getFailedPipes()       { return Collections.unmodifiableSet(failedPipes); }
    public List<Consumer>            getCriticalConsumers() { return criticalConsumers; }
    public Map<Consumer, List<Node>> getAltPaths()          { return altPaths; }

    // ── simulation ────────────────────────────────────────────────────────────

    public void startSimulation() {
        if (simulating) return;
        simulating = true;
        simTimer = new Timer(250, e -> { simulator.simulate(); repaint(); });
        simTimer.start();
    }

    public void stopSimulation() {
        if (simTimer != null) simTimer.stop();
        simulating = false;
        simulator.reset();
        cancelPipeStart();
        repaint();
    }

    public boolean isSimulating() { return simulating; }

    // ── public API ────────────────────────────────────────────────────────────

    public void setMode(ToolMode mode) {
        ToolMode prev = this.mode;
        clearSelection();
        cancelPipeStart();
        this.mode = mode;
        if (mode == ToolMode.EMERGENCY || prev == ToolMode.EMERGENCY) fireEmergencyChanged();
        repaint();
    }

    public ToolMode getMode() { return mode; }

    public Node getSelectedNode() { return selectedNode; }
    public Pipe getSelectedPipe() { return selectedPipe; }

    public void setOnNetworkChanged(Runnable r)   { this.onNetworkChanged   = r; }
    public void setOnSelectionChanged(Runnable r) { this.onSelectionChanged = r; }
    public void setOnEmergencyChanged(Runnable r) { this.onEmergencyChanged = r; }

    private void clearSelection() {
        if (selectedNode != null) { selectedNode.setSelected(false); selectedNode = null; }
        if (selectedPipe != null) { selectedPipe.setSelected(false); selectedPipe = null; }
    }

    private void cancelPipeStart() {
        if (pipeStart != null) { pipeStart.setSelected(false); pipeStart = null; }
    }

    private void fireNetworkChanged()   { if (onNetworkChanged   != null) onNetworkChanged.run();   repaint(); }
    private void fireSelectionChanged() { if (onSelectionChanged != null) onSelectionChanged.run(); }
    private void fireEmergencyChanged() { if (onEmergencyChanged != null) onEmergencyChanged.run(); repaint(); }
}
