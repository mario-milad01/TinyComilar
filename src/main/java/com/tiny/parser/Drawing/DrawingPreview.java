package com.tiny.parser.Drawing;

import com.tiny.parser.Builders.ASTBuilder;
import com.tiny.parser.Layout.TreeLayout;
import com.tiny.parser.Nodes.ProgramNode;
import com.tiny.parser.Nodes.SyntaxNode;
import com.tiny.parser.Parser;
import com.tiny.scanner.ScannerService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Point;
import java.util.LinkedHashMap;
import java.util.Map;

public class DrawingPreview {

    private static final Map<String, String> SAMPLES = new LinkedHashMap<>();

    static {
        SAMPLES.put("PDF Factorial Example (Figure 3.9)",
                "read x;\n"
                + "if 0 < x then\n"
                + "  fact := 1;\n"
                + "  repeat\n"
                + "    fact := fact * x;\n"
                + "    x := x - 1\n"
                + "  until x = 0;\n"
                + "  write fact\n"
                + "end");
        SAMPLES.put("If-Else + Arithmetic",
                "read x; if x < 10 then y := x + 3 else y := 0 end; z := y * 2");
        SAMPLES.put("Nested Repeat",
                "repeat a := a + 1; repeat b := b * 2 until b = 100 until a = 5");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(DrawingPreview::createAndShow);
    }

    private static void createAndShow() {
        JFrame frame = new JFrame("TINY Syntax Tree - Drawing Preview");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1050, 700);
        frame.setLocationRelativeTo(null);

        TreeDrawingPanel drawingPanel = new TreeDrawingPanel();
        JScrollPane scrollPane = new JScrollPane(drawingPanel);

        JComboBox<String> sampleSelector =
                new JComboBox<>(SAMPLES.keySet().toArray(new String[0]));
        JButton zoomInBtn = new JButton("Zoom +");
        JButton zoomOutBtn = new JButton("Zoom -");
        JButton fitBtn = new JButton("Fit");
        JButton resetBtn = new JButton("Reset");
        JLabel statusLabel = new JLabel("Drag to pan | Scroll to zoom | Double-click to reset");

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        toolbar.add(new JLabel("Sample:"));
        toolbar.add(sampleSelector);
        toolbar.add(zoomInBtn);
        toolbar.add(zoomOutBtn);
        toolbar.add(fitBtn);
        toolbar.add(resetBtn);
        toolbar.add(statusLabel);

        Runnable loadSelectedSample = () -> {
            String key = (String) sampleSelector.getSelectedItem();
            String source = SAMPLES.get(key);
            renderSource(source, drawingPanel, statusLabel);
        };

        sampleSelector.addActionListener(e -> loadSelectedSample.run());
        zoomInBtn.addActionListener(e -> drawingPanel.zoomIn());
        zoomOutBtn.addActionListener(e -> drawingPanel.zoomOut());
        fitBtn.addActionListener(e -> drawingPanel.fitToWindow());
        resetBtn.addActionListener(e -> drawingPanel.resetView());

        frame.setLayout(new BorderLayout());
        frame.add(toolbar, BorderLayout.NORTH);
        frame.add(scrollPane, BorderLayout.CENTER);

        frame.setVisible(true);
        loadSelectedSample.run();
    }

    private static void renderSource(
            String source,
            TreeDrawingPanel drawingPanel,
            JLabel statusLabel) {

        ScannerService.Result scan = new ScannerService().scan(source);
        if (scan.errored()) {
            drawingPanel.clear();
            statusLabel.setText("Scan error: " + scan.errorMessage());
            return;
        }

        try {
            Parser parser = new Parser(scan.tokens(), new ASTBuilder());
            ProgramNode root = parser.parseProgram();
            Map<SyntaxNode, Point> positions = new TreeLayout().calculateLayout(root);
            drawingPanel.setTree(root, positions);
            statusLabel.setText("Nodes: " + positions.size()
                    + " | Drag to pan | Scroll to zoom");
        } catch (RuntimeException ex) {
            drawingPanel.clear();
            statusLabel.setText("Parse error: " + ex.getMessage());
        }
    }
}
