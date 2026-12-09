package com.tiny.scanner;

import com.tiny.parser.Nodes.ProgramNode;
import com.tiny.parser.Nodes.SyntaxNode;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** A scrollable node-and-connector rendering of the TINY abstract syntax tree. */
final class SyntaxDiagram extends JPanel {
    private static final int NODE_HEIGHT = 54;
    private static final int H_GAP = 30;
    private static final int V_GAP = 64;
    private static final int MARGIN = 38;
    private static final Color EDGE = new Color(111, 126, 148);
    private static final Color PARENT_EDGE = new Color(134, 148, 168);
    private static final Color BOX_FILL = new Color(239, 245, 255);
    private static final Color BOX_STROKE = new Color(77, 112, 164);
    private static final Color OVAL_FILL = new Color(255, 249, 235);
    private static final Color OVAL_STROKE = new Color(173, 139, 69);

    private final Map<SyntaxNode, Dimension> measurements = new IdentityHashMap<>();
    private final List<PlacedNode> placed = new ArrayList<>();
    private final List<List<PlacedNode>> siblingRows = new ArrayList<>();
    private final List<ParentEdge> parentEdges = new ArrayList<>();
    private final Map<SyntaxNode, PlacedNode> placedByNode = new IdentityHashMap<>();
    private SyntaxNode root;
    private double zoom = 1.0;
    private Dimension naturalSize = new Dimension(500, 250);

    SyntaxDiagram() {
        setOpaque(true);
        setBackground(new Color(250, 251, 253));
        setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        setRoot(null);
    }

    void setRoot(ProgramNode program) {
        root = program == null ? null : program.getFirstStatement();
        measurements.clear(); placed.clear(); siblingRows.clear(); parentEdges.clear(); placedByNode.clear();
        if (root == null) {
            naturalSize = new Dimension(520, 260);
        } else {
            List<SyntaxNode> roots = siblingChain(root);
            measureForest(roots);
            int width = forestWidth(roots);
            int height = roots.stream().mapToInt(this::subtreeHeight).max().orElse(NODE_HEIGHT);
            naturalSize = new Dimension(width + MARGIN * 2, height + MARGIN * 2);
            placeForest(roots, MARGIN, MARGIN);
        }
        updatePreferredSize();
        revalidate();
        repaint();
    }

    void zoomBy(double factor) {
        setZoom(zoom * factor);
    }

    void setZoom(double scale) {
        zoom = Math.max(.25, Math.min(2.0, scale));
        updatePreferredSize();
        revalidate();
        repaint();
    }

    double zoom() { return zoom; }

    double fitScale(int viewportWidth, int viewportHeight) {
        double widthScale = Math.max(1, viewportWidth - 24) / (double) naturalSize.width;
        double heightScale = Math.max(1, viewportHeight - 24) / (double) naturalSize.height;
        return Math.min(1.0, Math.min(widthScale, heightScale));
    }

    private void updatePreferredSize() {
        setPreferredSize(new Dimension((int) Math.ceil(naturalSize.width * zoom), (int) Math.ceil(naturalSize.height * zoom)));
    }

    private void measureForest(List<SyntaxNode> nodes) {
        for (SyntaxNode node : nodes) measure(node);
    }

    private Dimension measure(SyntaxNode node) {
        Dimension found = measurements.get(node);
        if (found != null) return found;
        List<SyntaxNode> children = childForest(node);
        measureForest(children);
        int ownWidth = nodeWidth(node);
        int childWidth = forestWidth(children);
        int width = Math.max(ownWidth, childWidth);
        int height = NODE_HEIGHT + (children.isEmpty() ? 0 : V_GAP + children.stream().mapToInt(this::subtreeHeight).max().orElse(0));
        Dimension size = new Dimension(width, height);
        measurements.put(node, size);
        return size;
    }

    private int subtreeHeight(SyntaxNode node) { return measure(node).height; }

    private int forestWidth(List<SyntaxNode> nodes) {
        if (nodes.isEmpty()) return 0;
        int width = nodes.stream().mapToInt(n -> measure(n).width).sum();
        return width + H_GAP * (nodes.size() - 1);
    }

    private int nodeWidth(SyntaxNode node) {
        String label = node.getLabel();
        String detail = node.getDetail();
        int chars = Math.max(label.length(), detail == null ? 0 : detail.length() + 2);
        return Math.max(76, Math.min(150, 28 + chars * 9));
    }

    private List<SyntaxNode> childForest(SyntaxNode node) {
        List<SyntaxNode> children = new ArrayList<>();
        Map<SyntaxNode, Boolean> seen = new IdentityHashMap<>();
        for (SyntaxNode child : node.getChildren()) {
            for (SyntaxNode sibling = child; sibling != null; sibling = sibling.getSibling()) {
                if (seen.put(sibling, Boolean.TRUE) == null) children.add(sibling);
            }
        }
        return children;
    }

    /** The AST stores each child-list head separately; sibling tails are laid out beside their heads. */
    private List<SyntaxNode> childRoots(SyntaxNode node) {
        List<SyntaxNode> roots = new ArrayList<>();
        for (SyntaxNode child : node.getChildren()) {
            if (child != null && !roots.contains(child)) roots.add(child);
        }
        return roots;
    }

    private List<SyntaxNode> siblingChain(SyntaxNode first) {
        List<SyntaxNode> nodes = new ArrayList<>();
        for (SyntaxNode node = first; node != null; node = node.getSibling()) nodes.add(node);
        return nodes;
    }

    private void placeForest(List<SyntaxNode> nodes, int x, int y) {
        int cursor = x;
        List<PlacedNode> row = new ArrayList<>();
        for (SyntaxNode node : nodes) {
            int width = measure(node).width;
            int center = cursor + width / 2;
            row.add(place(node, center, y));
            cursor += width + H_GAP;
        }
        if (!row.isEmpty()) siblingRows.add(row);
    }

    private PlacedNode place(SyntaxNode node, int centerX, int y) {
        int width = nodeWidth(node);
        PlacedNode current = new PlacedNode(node, centerX, y, width);
        placed.add(current);
        placedByNode.put(node, current);
        List<SyntaxNode> children = childForest(node);
        if (!children.isEmpty()) {
            int groupWidth = forestWidth(children);
            int childX = centerX - groupWidth / 2;
            int childY = y + NODE_HEIGHT + V_GAP;
            for (SyntaxNode child : children) {
                int childWidth = measure(child).width;
                int childCenter = childX + childWidth / 2;
                place(child, childCenter, childY);
                childX += childWidth + H_GAP;
            }
            for (SyntaxNode childRoot : childRoots(node)) {
                PlacedNode childPlaced = placedByNode.get(childRoot);
                if (childPlaced != null) parentEdges.add(new ParentEdge(current, childPlaced));
                List<PlacedNode> siblingRow = new ArrayList<>();
                for (SyntaxNode sibling : siblingChain(childRoot)) {
                    PlacedNode siblingPlaced = placedByNode.get(sibling);
                    if (siblingPlaced != null) siblingRow.add(siblingPlaced);
                }
                if (siblingRow.size() > 1) siblingRows.add(siblingRow);
            }
        }
        return current;
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(zoom, zoom);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (root == null) {
            g.setColor(new Color(111, 126, 148));
            g.setFont(getFont().deriveFont(Font.PLAIN, 14f));
            g.drawString("Parse a TINY program to draw its syntax tree.", MARGIN, MARGIN + 12);
            g.dispose();
            return;
        }

        g.setStroke(new BasicStroke(1.4f));
        g.setColor(EDGE);
        for (List<PlacedNode> row : siblingRows) {
            for (int i = 0; i + 1 < row.size(); i++) {
                PlacedNode left = row.get(i), right = row.get(i + 1);
                g.draw(new Line2D.Double(left.right(), left.midY(), right.left(), right.midY()));
            }
        }

        g.setColor(PARENT_EDGE);
        g.setStroke(new BasicStroke(1.35f));
        for (ParentEdge edge : parentEdges) {
            g.draw(new Line2D.Double(edge.parent.centerX, edge.parent.bottom(), edge.child.centerX, edge.child.top()));
        }

        g.setStroke(new BasicStroke(1.5f));
        for (PlacedNode item : placed) paintNode(g, item);
        g.dispose();
    }

    private void paintNode(Graphics2D g, PlacedNode item) {
        boolean oval = item.node.getLabel().equals("op") || item.node.getLabel().equals("id") || item.node.getLabel().equals("const");
        Shape shape = oval
                ? new Ellipse2D.Double(item.left(), item.top(), item.width, NODE_HEIGHT)
                : new Rectangle2D.Double(item.left(), item.top(), item.width, NODE_HEIGHT);
        g.setColor(oval ? OVAL_FILL : BOX_FILL); g.fill(shape);
        g.setColor(oval ? OVAL_STROKE : BOX_STROKE); g.draw(shape);

        String label = item.node.getLabel();
        String detail = item.node.getDetail();
        String second = detail == null || detail.isBlank() ? null : "(" + detail + ")";
        g.setColor(new Color(42, 51, 66));
        Font font = getFont().deriveFont(Font.PLAIN, 13f);
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        int baseline = second == null ? item.y + (NODE_HEIGHT + fm.getAscent() - fm.getDescent()) / 2 : item.y + NODE_HEIGHT / 2 - 2;
        g.drawString(label, item.centerX - fm.stringWidth(label) / 2, baseline);
        if (second != null) g.drawString(second, item.centerX - fm.stringWidth(second) / 2, baseline + fm.getHeight());
    }

    private record ParentEdge(PlacedNode parent, PlacedNode child) { }

    private static final class PlacedNode {
        private final SyntaxNode node;
        private final int centerX, y, width;
        private PlacedNode(SyntaxNode node, int centerX, int y, int width) {
            this.node = node; this.centerX = centerX; this.y = y; this.width = width;
        }
        private double left() { return centerX - width / 2.0; }
        private double right() { return centerX + width / 2.0; }
        private double top() { return y; }
        private double bottom() { return y + NODE_HEIGHT; }
        private double midY() { return y + NODE_HEIGHT / 2.0; }
    }
}
