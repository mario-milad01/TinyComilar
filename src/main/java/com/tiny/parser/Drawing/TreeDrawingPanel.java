package com.tiny.parser.Drawing;

import com.tiny.parser.Nodes.ConstNode;
import com.tiny.parser.Nodes.IdNode;
import com.tiny.parser.Nodes.OpNode;
import com.tiny.parser.Nodes.ProgramNode;
import com.tiny.parser.Nodes.SyntaxNode;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

public class TreeDrawingPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public static final int NODE_WIDTH = 92;
    public static final int NODE_HEIGHT = 46;
    public static final int VIEW_PADDING = 40;

    private static final double MIN_ZOOM = 0.25;
    private static final double MAX_ZOOM = 3.0;
    private static final double ZOOM_STEP = 1.15;

    private static final Color BACKGROUND_COLOR = new Color(248, 250, 252);
    private static final Color CONNECTOR_COLOR = new Color(100, 116, 139);
    private static final Color TEXT_COLOR = new Color(15, 23, 42);
    private static final Color MUTED_TEXT_COLOR = new Color(100, 116, 139);

    private static final Color PROGRAM_FILL = new Color(224, 231, 255);
    private static final Color PROGRAM_BORDER = new Color(79, 70, 229);

    private static final Color STMT_FILL = new Color(239, 246, 255);
    private static final Color STMT_BORDER = new Color(37, 99, 235);

    private static final Color OP_FILL = new Color(236, 253, 245);
    private static final Color OP_BORDER = new Color(5, 150, 105);

    private static final Color LEAF_EXPR_FILL = new Color(254, 252, 232);
    private static final Color LEAF_EXPR_BORDER = new Color(202, 138, 4);

    private static final Font LABEL_FONT = new Font("SansSerif", Font.BOLD, 12);
    private static final Font DETAIL_FONT = new Font("SansSerif", Font.PLAIN, 11);
    private static final Font EMPTY_FONT = new Font("SansSerif", Font.PLAIN, 14);

    private static final Stroke CONNECTOR_STROKE =
            new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke NODE_BORDER_STROKE = new BasicStroke(1.8f);

    private transient SyntaxNode root;
    private transient Map<SyntaxNode, Point> positions = Collections.emptyMap();
    private boolean showProgramNode = false;

    private double zoom = 1.0;
    private double panX = 0.0;
    private double panY = 0.0;
    private Point lastDragPoint;

    public TreeDrawingPanel() {
        setBackground(BACKGROUND_COLOR);
        setOpaque(true);
        ToolTipManager.sharedInstance().registerComponent(this);
        installMouseHandlers();
    }

    public void setTree(SyntaxNode root, Map<SyntaxNode, Point> positions) {
        this.root = root;
        this.positions = (positions != null) ? positions : Collections.emptyMap();
        resetView();
    }

    public void clear() {
        setTree(null, Collections.emptyMap());
    }

    public void setShowProgramNode(boolean showProgramNode) {
        this.showProgramNode = showProgramNode;
        resetView();
    }

    public boolean isShowProgramNode() {
        return showProgramNode;
    }

    public double getZoom() {
        return zoom;
    }

    public void zoomIn() {
        setZoomAroundPoint(zoom * ZOOM_STEP, getWidth() / 2.0, getHeight() / 2.0);
    }

    public void zoomOut() {
        setZoomAroundPoint(zoom / ZOOM_STEP, getWidth() / 2.0, getHeight() / 2.0);
    }

    public void resetView() {
        this.zoom = 1.0;
        if (hasDrawableTree()) {
            Rectangle2D bounds = computeWorldBounds();
            this.panX = VIEW_PADDING - bounds.getX();
            this.panY = VIEW_PADDING - bounds.getY();
        } else {
            this.panX = 0.0;
            this.panY = 0.0;
        }
        revalidate();
        repaint();
    }

    public void fitToWindow() {
        if (!hasDrawableTree() || getWidth() <= 0 || getHeight() <= 0) {
            resetView();
            return;
        }

        Rectangle2D bounds = computeWorldBounds();
        if (bounds.getWidth() <= 0 || bounds.getHeight() <= 0) {
            resetView();
            return;
        }

        double availW = Math.max(1.0, getWidth() - 2.0 * VIEW_PADDING);
        double availH = Math.max(1.0, getHeight() - 2.0 * VIEW_PADDING);
        double fitScale = Math.min(availW / bounds.getWidth(), availH / bounds.getHeight());
        this.zoom = clampZoom(Math.min(1.25, fitScale));

        double scaledW = bounds.getWidth() * this.zoom;
        double scaledH = bounds.getHeight() * this.zoom;
        this.panX = (getWidth() - scaledW) / 2.0 - bounds.getX() * this.zoom;
        this.panY = (getHeight() - scaledH) / 2.0 - bounds.getY() * this.zoom;

        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        if (!hasDrawableTree()) {
            return new Dimension(720, 480);
        }
        Rectangle2D bounds = computeWorldBounds();
        int width = (int) Math.ceil((bounds.getWidth() + 2.0 * VIEW_PADDING) * zoom);
        int height = (int) Math.ceil((bounds.getHeight() + 2.0 * VIEW_PADDING) * zoom);
        return new Dimension(Math.max(720, width), Math.max(480, height));
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        SyntaxNode drawRoot = resolveDrawRoot();
        if (drawRoot == null) {
            return null;
        }
        double worldX = (event.getX() - panX) / zoom;
        double worldY = (event.getY() - panY) / zoom;

        Set<SyntaxNode> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        return findNodeAt(drawRoot, worldX, worldY, visited);
    }

    private String findNodeAt(SyntaxNode node, double worldX, double worldY, Set<SyntaxNode> visited) {
        SyntaxNode current = node;
        while (current != null) {
            if (!visited.add(current)) {
                break;
            }
            Point p = positions.get(current);
            if (p != null
                    && worldX >= p.x && worldX <= p.x + NODE_WIDTH
                    && worldY >= p.y && worldY <= p.y + NODE_HEIGHT) {
                return current.getDisplayText();
            }
            for (SyntaxNode child : current.getChildren()) {
                String hit = findNodeAt(child, worldX, worldY, visited);
                if (hit != null) {
                    return hit;
                }
            }
            current = current.getSibling();
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            SyntaxNode drawRoot = resolveDrawRoot();
            if (drawRoot == null) {
                drawEmptyMessage(g2);
                return;
            }

            g2.translate(panX, panY);
            g2.scale(zoom, zoom);

            Set<SyntaxNode> visitedConnectors = Collections.newSetFromMap(new IdentityHashMap<>());
            drawConnectors(g2, drawRoot, visitedConnectors);

            Set<SyntaxNode> visitedNodes = Collections.newSetFromMap(new IdentityHashMap<>());
            drawNodes(g2, drawRoot, visitedNodes);
        } finally {
            g2.dispose();
        }
    }

    private void drawEmptyMessage(Graphics2D g2) {
        String msg = "No syntax tree to display";
        g2.setFont(EMPTY_FONT);
        g2.setColor(MUTED_TEXT_COLOR);
        FontMetrics fm = g2.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(msg)) / 2;
        int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(msg, x, y);
    }

    private void drawConnectors(Graphics2D g2, SyntaxNode node, Set<SyntaxNode> visited) {
        g2.setStroke(CONNECTOR_STROKE);
        g2.setColor(CONNECTOR_COLOR);

        SyntaxNode current = node;
        while (current != null) {
            if (!visited.add(current)) {
                break;
            }

            Point parentPos = positions.get(current);

            for (SyntaxNode child : current.getChildren()) {
                Point childPos = positions.get(child);
                if (parentPos != null && childPos != null) {
                    double x1 = parentPos.x + NODE_WIDTH / 2.0;
                    double y1 = parentPos.y + NODE_HEIGHT;
                    double x2 = childPos.x + NODE_WIDTH / 2.0;
                    double y2 = childPos.y;
                    g2.draw(new Line2D.Double(x1, y1, x2, y2));
                }
                drawConnectors(g2, child, visited);
            }

            SyntaxNode sibling = current.getSibling();
            if (sibling != null) {
                Point sibPos = positions.get(sibling);
                if (parentPos != null && sibPos != null) {
                    double x1 = parentPos.x + NODE_WIDTH;
                    double y1 = parentPos.y + NODE_HEIGHT / 2.0;
                    double x2 = sibPos.x;
                    double y2 = sibPos.y + NODE_HEIGHT / 2.0;
                    g2.draw(new Line2D.Double(x1, y1, x2, y2));
                }
            }
            current = sibling;
        }
    }

    private void drawNodes(Graphics2D g2, SyntaxNode node, Set<SyntaxNode> visited) {
        SyntaxNode current = node;
        while (current != null) {
            if (!visited.add(current)) {
                break;
            }

            Point pos = positions.get(current);
            if (pos != null) {
                drawSingleNode(g2, current, pos);
            }

            for (SyntaxNode child : current.getChildren()) {
                drawNodes(g2, child, visited);
            }

            current = current.getSibling();
        }
    }

    private void drawSingleNode(Graphics2D g2, SyntaxNode node, Point pos) {
        boolean isExpression = isExpressionNode(node);

        Shape shape = isExpression
                ? new Ellipse2D.Double(pos.x, pos.y, NODE_WIDTH, NODE_HEIGHT)
                : new RoundRectangle2D.Double(pos.x, pos.y, NODE_WIDTH, NODE_HEIGHT, 10, 10);

        g2.setColor(getFillColor(node));
        g2.fill(shape);

        g2.setStroke(NODE_BORDER_STROKE);
        g2.setColor(getBorderColor(node));
        g2.draw(shape);

        drawNodeText(g2, node, pos);
    }

    private void drawNodeText(Graphics2D g2, SyntaxNode node, Point pos) {
        String label = node.getLabel();
        String detail = node.getDetail();
        boolean hasDetail = detail != null && !detail.trim().isEmpty();

        g2.setColor(TEXT_COLOR);

        if (!hasDetail) {
            g2.setFont(fitFont(g2, LABEL_FONT, label, NODE_WIDTH - 14));
            FontMetrics fm = g2.getFontMetrics();
            int textX = pos.x + (NODE_WIDTH - fm.stringWidth(label)) / 2;
            int textY = pos.y + (NODE_HEIGHT - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(label, textX, textY);
            return;
        }

        String detailText = "(" + detail + ")";
        Font fittedLabelFont = fitFont(g2, LABEL_FONT, label, NODE_WIDTH - 14);
        Font fittedDetailFont = fitFont(g2, DETAIL_FONT, detailText, NODE_WIDTH - 16);

        FontMetrics labelFm = g2.getFontMetrics(fittedLabelFont);
        FontMetrics detailFm = g2.getFontMetrics(fittedDetailFont);

        int lineGap = 2;
        int totalHeight = labelFm.getHeight() + lineGap + detailFm.getHeight();
        int startY = pos.y + (NODE_HEIGHT - totalHeight) / 2;

        g2.setFont(fittedLabelFont);
        int labelX = pos.x + (NODE_WIDTH - labelFm.stringWidth(label)) / 2;
        int labelY = startY + labelFm.getAscent();
        g2.drawString(label, labelX, labelY);

        g2.setFont(fittedDetailFont);
        int detailX = pos.x + (NODE_WIDTH - detailFm.stringWidth(detailText)) / 2;
        int detailY = startY + labelFm.getHeight() + lineGap + detailFm.getAscent();
        g2.drawString(detailText, detailX, detailY);
    }

    private Font fitFont(Graphics2D g2, Font baseFont, String text, int maxWidth) {
        Font current = baseFont;
        FontMetrics fm = g2.getFontMetrics(current);
        while (fm.stringWidth(text) > maxWidth && current.getSize() > 8) {
            current = current.deriveFont((float) (current.getSize() - 1));
            fm = g2.getFontMetrics(current);
        }
        return current;
    }

    private boolean isExpressionNode(SyntaxNode node) {
        return node instanceof OpNode
                || node instanceof IdNode
                || node instanceof ConstNode;
    }

    private Color getFillColor(SyntaxNode node) {
        if (node instanceof ProgramNode) {
            return PROGRAM_FILL;
        }
        if (node instanceof OpNode) {
            return OP_FILL;
        }
        if (node instanceof IdNode || node instanceof ConstNode) {
            return LEAF_EXPR_FILL;
        }
        return STMT_FILL;
    }

    private Color getBorderColor(SyntaxNode node) {
        if (node instanceof ProgramNode) {
            return PROGRAM_BORDER;
        }
        if (node instanceof OpNode) {
            return OP_BORDER;
        }
        if (node instanceof IdNode || node instanceof ConstNode) {
            return LEAF_EXPR_BORDER;
        }
        return STMT_BORDER;
    }

    private boolean hasDrawableTree() {
        return resolveDrawRoot() != null;
    }

    private SyntaxNode resolveDrawRoot() {
        if (root == null || positions == null || positions.isEmpty()) {
            return null;
        }
        if (root instanceof ProgramNode && !showProgramNode) {
            SyntaxNode first = ((ProgramNode) root).getFirstStatement();
            if (first != null && positions.containsKey(first)) {
                return first;
            }
        }
        if (positions.containsKey(root)) {
            return root;
        }
        if (root instanceof ProgramNode) {
            SyntaxNode first = ((ProgramNode) root).getFirstStatement();
            if (first != null && positions.containsKey(first)) {
                return first;
            }
        }
        return null;
    }

    private Rectangle2D computeWorldBounds() {
        SyntaxNode drawRoot = resolveDrawRoot();
        if (drawRoot == null) {
            return new Rectangle2D.Double(0, 0, 0, 0);
        }
        int[] minMax = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        Set<SyntaxNode> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        collectBounds(drawRoot, minMax, visited);

        if (minMax[0] == Integer.MAX_VALUE) {
            return new Rectangle2D.Double(0, 0, 0, 0);
        }
        return new Rectangle2D.Double(
                minMax[0],
                minMax[1],
                minMax[2] - minMax[0],
                minMax[3] - minMax[1]);
    }

    private void collectBounds(SyntaxNode node, int[] minMax, Set<SyntaxNode> visited) {
        SyntaxNode current = node;
        while (current != null) {
            if (!visited.add(current)) {
                break;
            }
            Point p = positions.get(current);
            if (p != null) {
                minMax[0] = Math.min(minMax[0], p.x);
                minMax[1] = Math.min(minMax[1], p.y);
                minMax[2] = Math.max(minMax[2], p.x + NODE_WIDTH);
                minMax[3] = Math.max(minMax[3], p.y + NODE_HEIGHT);
            }
            for (SyntaxNode child : current.getChildren()) {
                collectBounds(child, minMax, visited);
            }
            current = current.getSibling();
        }
    }

    private void installMouseHandlers() {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                lastDragPoint = e.getPoint();
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                lastDragPoint = null;
                setCursor(Cursor.getDefaultCursor());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (lastDragPoint != null) {
                    int dx = e.getX() - lastDragPoint.x;
                    int dy = e.getY() - lastDragPoint.y;
                    panX += dx;
                    panY += dy;
                    lastDragPoint = e.getPoint();
                    repaint();
                }
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    resetView();
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = (e.getWheelRotation() < 0) ? ZOOM_STEP : (1.0 / ZOOM_STEP);
                setZoomAroundPoint(zoom * factor, e.getX(), e.getY());
            }
        };

        addMouseListener(adapter);
        addMouseMotionListener(adapter);
        addMouseWheelListener(adapter);
    }

    private void setZoomAroundPoint(double targetZoom, double anchorX, double anchorY) {
        double newZoom = clampZoom(targetZoom);
        if (Math.abs(newZoom - zoom) < 1e-6) {
            return;
        }
        double worldX = (anchorX - panX) / zoom;
        double worldY = (anchorY - panY) / zoom;

        zoom = newZoom;
        panX = anchorX - worldX * zoom;
        panY = anchorY - worldY * zoom;

        revalidate();
        repaint();
    }

    private double clampZoom(double value) {
        return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, value));
    }
}
