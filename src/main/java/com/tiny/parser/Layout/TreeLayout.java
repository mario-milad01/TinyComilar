package com.tiny.parser.Layout;

import com.tiny.parser.Nodes.SyntaxNode;

import java.awt.Point;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Calculates screen positions for the nodes of a TINY abstract syntax tree.
 *
 * <p>Children are treated as the next level of the tree, while a node's
 * sibling is kept at the same level. The x-coordinate is assigned using an
 * inorder traversal and the y-coordinate is based on the node's depth.</p>
 */
public class TreeLayout {

    /** Horizontal distance between two consecutive nodes. */
    public static final int HORIZONTAL_SPACING = 110;

    /** Vertical distance between two consecutive tree levels. */
    public static final int VERTICAL_SPACING = 90;

    /** Empty space before the first node and above the root. */
    public static final int MARGIN = 40;

    /**
     * Calculates the position of every node reachable from {@code root}.
     *
     * @param root the root of the AST; may be {@code null}
     * @return a map from each AST node to its (x, y) screen position
     */
    public Map<SyntaxNode, Point> calculateLayout(SyntaxNode root) {
        Map<SyntaxNode, Integer> depths = new IdentityHashMap<>();
        Map<SyntaxNode, Point> positions = new LinkedHashMap<>();

        if (root == null) {
            return positions;
        }

        // First pass: calculate depths using post-order traversal.
        Set<SyntaxNode> visited = java.util.Collections.newSetFromMap(
                new IdentityHashMap<>());
        calculateDepthPostOrder(root, 0, depths, visited);

        // Second pass: assign x-coordinates using inorder traversal.
        Counter counter = new Counter();
        visited.clear();
        assignInorder(root, depths, positions, counter, visited);

        return positions;
    }

    /**
     * Visits all children before storing the current node's depth.
     * Siblings are visited at the same depth as the current node.
     */
    private void calculateDepthPostOrder(
            SyntaxNode node,
            int depth,
            Map<SyntaxNode, Integer> depths,
            Set<SyntaxNode> visited) {

        SyntaxNode current = node;
        while (current != null) {
            if (!visited.add(current)) {
                throw new IllegalArgumentException("The AST contains a cycle or a repeated node.");
            }

            for (SyntaxNode child : current.getChildren()) {
                calculateDepthPostOrder(child, depth + 1, depths, visited);
            }

            // Post-order: store the current node after processing its children.
            depths.put(current, depth);
            current = current.getSibling();
        }
    }

    /**
     * Inorder for each node: first child subtree, node, remaining child
     * subtrees. The sibling chain is then processed at the same level.
     */
    private void assignInorder(
            SyntaxNode node,
            Map<SyntaxNode, Integer> depths,
            Map<SyntaxNode, Point> positions,
            Counter counter,
            Set<SyntaxNode> visited) {

        SyntaxNode current = node;
        while (current != null) {
            if (!visited.add(current)) {
                throw new IllegalArgumentException("The AST contains a cycle or a repeated node.");
            }

            List<SyntaxNode> children = current.getChildren();

            if (!children.isEmpty()) {
                // Inorder begins with the first child's subtree.
                assignInorder(children.get(0), depths, positions, counter, visited);
            }

            int depth = depths.get(current);
            positions.put(current, new Point(
                    MARGIN + counter.value * HORIZONTAL_SPACING,
                    MARGIN + depth * VERTICAL_SPACING));
            counter.value++;

            // Visit the remaining child subtrees after the current node.
            for (int i = 1; i < children.size(); i++) {
                assignInorder(children.get(i), depths, positions, counter, visited);
            }

            // A sibling is on the same level, not one level below.
            current = current.getSibling();
        }
    }

    private static class Counter {
        private int value;
    }
}
