package com.tiny.scanner;

import com.tiny.parser.Builders.ASTBuilder;
import com.tiny.parser.Nodes.ProgramNode;
import com.tiny.parser.ParseException;
import com.tiny.parser.Parser;
import com.tiny.scanner.model.Token;
import com.tiny.scanner.model.TokenType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Desktop workbench for scanning TINY source and exploring its syntax tree. */
public final class TinyCompilerGUI extends JFrame {
    private static final Color INK = new Color(34, 43, 58);
    private static final Color MUTED = new Color(104, 116, 135);
    private static final Color ACCENT = new Color(55, 108, 208);
    private static final Color CANVAS = new Color(246, 248, 251);

    private final JTextArea input = new JTextArea();
    private final JComboBox<String> inputMode = new JComboBox<>(new String[]{"TINY source", "Token list"});
    private final JTable tokenTable = new JTable();
    private final DefaultTableModel tokenModel = new DefaultTableModel(new Object[]{"#", "Value", "Token type", "Position"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final SyntaxDiagram syntaxDiagram = new SyntaxDiagram();
    private JScrollPane diagramScroll;
    private JLabel zoomLabel;
    private final JTabbedPane outputTabs = new JTabbedPane();
    private final JTextArea diagnostics = new JTextArea();
    private final JLabel status = new JLabel("Ready · TINY language workbench");
    private final JLabel inputLabel = new JLabel("TINY SOURCE");
    private final JLabel tokenCount = new JLabel("0 tokens");
    private Path currentPath;

    private TinyCompilerGUI() {
        super("TinyCompiler · TINY Language Workbench");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(950, 640));
        setSize(1180, 780);
        setLocationRelativeTo(null);
        setContentPane(buildContent());
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { dispose(); }
        });
        inputMode.addActionListener(e -> inputLabel.setText(inputMode.getSelectedIndex() == 0 ? "TINY SOURCE" : "TOKEN LIST"));
        input.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { markDirty(); }
            public void removeUpdate(DocumentEvent e) { markDirty(); }
            public void changedUpdate(DocumentEvent e) { markDirty(); }
        });
        setJMenuBar(buildMenu());
        installShortcuts();
        loadExample();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(CANVAS);
        root.add(buildHeader(), BorderLayout.NORTH);
        JSplitPane work = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildInputPanel(), buildOutputPanel());
        work.setResizeWeight(.43);
        work.setBorder(new EmptyBorder(12, 18, 10, 18));
        work.setContinuousLayout(true);
        root.add(work, BorderLayout.CENTER);
        status.setBorder(new EmptyBorder(7, 20, 9, 20));
        status.setForeground(MUTED);
        status.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        root.add(status, BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(18, 22, 14, 22));
        JPanel titles = new JPanel(); titles.setOpaque(false); titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("TinyCompiler"); title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 23)); title.setForeground(INK);
        JLabel subtitle = new JLabel("Scan, parse, and inspect TINY programs"); subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13)); subtitle.setForeground(MUTED);
        titles.add(title); titles.add(Box.createVerticalStrut(3)); titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 3)); actions.setOpaque(false);
        JButton open = button("Open file", false); open.addActionListener(e -> openFile());
        JButton scan = button("Scan", false); scan.addActionListener(e -> scanInput());
        JButton parse = button("▶  Parse program", true); parse.addActionListener(e -> analyze());
        actions.add(inputMode); actions.add(open); actions.add(scan); actions.add(parse);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildInputPanel() {
        JPanel panel = card(); panel.setLayout(new BorderLayout(0, 8));
        JPanel bar = new JPanel(new BorderLayout()); bar.setOpaque(false);
        inputLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11)); inputLabel.setForeground(MUTED);
        JButton example = textButton("Load example"); example.addActionListener(e -> loadExample());
        bar.add(inputLabel, BorderLayout.WEST); bar.add(example, BorderLayout.EAST);
        input.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14)); input.setForeground(INK); input.setCaretColor(ACCENT);
        input.setTabSize(4); input.setMargin(new Insets(12, 12, 12, 12)); input.setLineWrap(false);
        JScrollPane editor = new JScrollPane(input); editor.setBorder(BorderFactory.createLineBorder(new Color(226, 231, 239)));
        JPanel hint = new JPanel(new BorderLayout()); hint.setOpaque(false);
        JLabel grammar = new JLabel("read · write · if/then/else/end · repeat/until · :=  +  -  *  /");
        grammar.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11)); grammar.setForeground(MUTED);
        hint.add(grammar, BorderLayout.WEST);
        panel.add(bar, BorderLayout.NORTH); panel.add(editor, BorderLayout.CENTER); panel.add(hint, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildOutputPanel() {
        JPanel panel = card(); panel.setLayout(new BorderLayout(0, 8));
        JPanel heading = new JPanel(new BorderLayout()); heading.setOpaque(false);
        JLabel label = new JLabel("COMPILER OUTPUT"); label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11)); label.setForeground(MUTED);
        tokenCount.setForeground(MUTED); tokenCount.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        heading.add(label, BorderLayout.WEST); heading.add(tokenCount, BorderLayout.EAST);
        tokenTable.setModel(tokenModel); tokenTable.setRowHeight(27); tokenTable.setFillsViewportHeight(true);
        tokenTable.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12)); tokenTable.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        tokenTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tokenTable.getColumnModel().getColumn(0).setMaxWidth(42);
        tokenTable.getColumnModel().getColumn(3).setMaxWidth(90);
        diagnostics.setEditable(false); diagnostics.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        diagnostics.setMargin(new Insets(12, 12, 12, 12)); diagnostics.setLineWrap(true); diagnostics.setWrapStyleWord(true);
        outputTabs.addTab("Tokens", new JScrollPane(tokenTable));
        outputTabs.addTab("Syntax tree", buildDiagramPanel());
        outputTabs.addTab("Diagnostics", new JScrollPane(diagnostics));
        panel.add(heading, BorderLayout.NORTH); panel.add(outputTabs, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildDiagramPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBackground(Color.WHITE);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        controls.setOpaque(false);
        JButton zoomOut = textButton("−"); zoomOut.setToolTipText("Zoom out");
        JButton zoomIn = textButton("+"); zoomIn.setToolTipText("Zoom in");
        JButton fit = textButton("Fit diagram");
        zoomLabel = new JLabel("100%"); zoomLabel.setForeground(MUTED);
        zoomOut.addActionListener(e -> { syntaxDiagram.zoomBy(.85); updateZoomLabel(); });
        zoomIn.addActionListener(e -> { syntaxDiagram.zoomBy(1.18); updateZoomLabel(); });
        fit.addActionListener(e -> {
            double scale = syntaxDiagram.fitScale(diagramScroll.getViewport().getWidth(), diagramScroll.getViewport().getHeight());
            syntaxDiagram.setZoom(scale);
            updateZoomLabel();
            diagramScroll.getViewport().setViewPosition(new Point(0, 0));
        });
        controls.add(zoomOut); controls.add(zoomLabel); controls.add(zoomIn); controls.add(fit);
        diagramScroll = new JScrollPane(syntaxDiagram);
        diagramScroll.getViewport().setBackground(new Color(250, 251, 253));
        diagramScroll.setBorder(BorderFactory.createLineBorder(new Color(226, 231, 239)));
        panel.add(controls, BorderLayout.NORTH); panel.add(diagramScroll, BorderLayout.CENTER);
        return panel;
    }

    private void updateZoomLabel() { if (zoomLabel != null) zoomLabel.setText(Math.round(syntaxDiagram.zoom() * 100) + "%"); }

    private JMenuBar buildMenu() {
        JMenuBar bar = new JMenuBar(); JMenu file = new JMenu("File");
        item(file, "Open…", KeyStroke.getKeyStroke("control O"), this::openFile);
        item(file, "Save input…", KeyStroke.getKeyStroke("control S"), this::saveInput);
        item(file, "Export tokens…", null, this::exportTokens);
        file.addSeparator(); item(file, "Exit", null, this::dispose);
        JMenu run = new JMenu("Run"); item(run, "Scan", KeyStroke.getKeyStroke("control T"), this::scanInput);
        item(run, "Parse program", KeyStroke.getKeyStroke("F5"), this::analyze);
        bar.add(file); bar.add(run); return bar;
    }

    private void installShortcuts() {
        input.getInputMap().put(KeyStroke.getKeyStroke("F5"), "parse");
        input.getActionMap().put("parse", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { analyze(); } });
    }

    private JPanel card() {
        JPanel panel = new JPanel(); panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(229, 233, 240)), new EmptyBorder(13, 13, 13, 13)));
        return panel;
    }

    private JButton button(String text, boolean primary) {
        JButton b = new JButton(text); b.setFocusPainted(false); b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        b.setBorder(new EmptyBorder(9, 14, 9, 14));
        if (primary) { b.setBackground(ACCENT); b.setForeground(Color.WHITE); b.setOpaque(true); b.setBorderPainted(false); }
        return b;
    }

    private JButton textButton(String text) { JButton b = new JButton(text); b.setBorderPainted(false); b.setContentAreaFilled(false); b.setForeground(ACCENT); return b; }
    private void item(JMenu menu, String label, KeyStroke key, Runnable action) {
        JMenuItem item = new JMenuItem(label); if (key != null) item.setAccelerator(key); item.addActionListener(e -> action.run()); menu.add(item);
    }

    private void markDirty() { if (currentPath != null) setTitle("TinyCompiler · " + currentPath.getFileName() + " *"); }

    private void openFile() {
        JFileChooser chooser = new JFileChooser(); chooser.setFileFilter(new FileNameExtensionFilter("TINY source and token files (*.tiny, *.txt)", "tiny", "txt"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path path = chooser.getSelectedFile().toPath();
        try {
            input.setText(Files.readString(path, StandardCharsets.UTF_8)); currentPath = path;
            setTitle("TinyCompiler · " + path.getFileName());
            String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
            if (name.contains("token")) inputMode.setSelectedIndex(1);
            else inputMode.setSelectedIndex(0);
            status.setText("Opened " + path.toAbsolutePath());
        } catch (IOException ex) { showError("Could not open file", ex.getMessage()); }
    }

    private void saveInput() {
        JFileChooser chooser = new JFileChooser(); if (currentPath != null) chooser.setSelectedFile(currentPath.toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path path = chooser.getSelectedFile().toPath();
        try { Files.writeString(path, input.getText(), StandardCharsets.UTF_8); currentPath = path; setTitle("TinyCompiler · " + path.getFileName()); status.setText("Saved " + path.toAbsolutePath()); }
        catch (IOException ex) { showError("Could not save file", ex.getMessage()); }
    }

    private void exportTokens() {
        if (tokenModel.getRowCount() == 0) { showError("No tokens to export", "Scan or parse an input first."); return; }
        JFileChooser chooser = new JFileChooser(); chooser.setSelectedFile(Path.of("tiny_tokens.txt").toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < tokenModel.getRowCount(); i++) out.append(tokenModel.getValueAt(i, 1)).append(", ").append(tokenModel.getValueAt(i, 2)).append(System.lineSeparator());
            Files.writeString(chooser.getSelectedFile().toPath(), out, StandardCharsets.UTF_8);
            status.setText("Token list exported to " + chooser.getSelectedFile().toPath().toAbsolutePath());
        } catch (IOException ex) { showError("Could not export tokens", ex.getMessage()); }
    }

    private void loadExample() {
        inputMode.setSelectedIndex(0);
        input.setText("{ Factorial example }\nread x;\nif 0 < x then\n    fact := 1;\n    repeat\n        fact := fact * x;\n        x := x - 1\n    until x = 0;\n    write fact\nend");
        currentPath = null; setTitle("TinyCompiler · TINY Language Workbench");
        diagnostics.setText("Example loaded. Choose Parse program to scan, parse, and draw its syntax tree.");
        status.setText("Example ready · press F5 to parse");
    }

    private void scanInput() {
        try {
            List<Token> tokens = inputMode.getSelectedIndex() == 0 ? scanSource() : parseTokenList();
            showTokens(tokens); diagnostics.setText("Scan successful. Found " + tokens.size() + " token(s).");
            outputTabs.setSelectedIndex(0);
            status.setText("Scan successful · " + tokens.size() + " token(s)");
        } catch (IllegalArgumentException ex) { showFailure(ex.getMessage()); }
    }

    private void analyze() {
        try {
            List<Token> tokens = inputMode.getSelectedIndex() == 0 ? scanSource() : parseTokenList();
            showTokens(tokens);
            Parser parser = new Parser(tokens, new ASTBuilder());
            ProgramNode root = parser.parseProgram();
            syntaxDiagram.setRoot(root);
            updateZoomLabel();
            outputTabs.setSelectedIndex(1);
            diagnostics.setText("ACCEPTED\n\nThe complete input follows the TINY grammar.\n" + tokens.size() + " token(s) · syntax tree contains the parsed program.");
            status.setText("Program accepted · " + tokens.size() + " token(s)");
        } catch (ParseException ex) {
            diagnostics.setText("REJECTED · PARSING ERROR\n\n" + ex.getMessage() + (ex.position() > 0 ? "\nCharacter position: " + ex.position() : "\nAt end of input"));
            syntaxDiagram.setRoot(null);
            outputTabs.setSelectedIndex(2);
            status.setText("Program rejected · see Diagnostics");
        } catch (IllegalArgumentException ex) { showFailure(ex.getMessage()); }
    }

    private List<Token> scanSource() {
        ScannerService.Result result = new ScannerService().scan(input.getText());
        showTokens(result.tokens());
        if (result.errored()) {
            throw new IllegalArgumentException("SCANNER ERROR\n\n" + result.errorMessage() + "\nCharacter position: " + result.errorPosition());
        }
        return result.tokens();
    }

    private List<Token> parseTokenList() {
        List<Token> tokens = new ArrayList<>(); int position = 1, lineNumber = 0;
        String[] lines = input.getText().split("\\R");
        for (String raw : lines) {
            lineNumber++; String line = raw.trim();
            if (line.isEmpty()) continue;
            int comma = line.lastIndexOf(',');
            if (comma < 0) throw new IllegalArgumentException("Invalid token list at line " + lineNumber + ": expected value, TOKEN_TYPE");
            String value = line.substring(0, comma).trim(); String typeName = line.substring(comma + 1).trim();
            TokenType type;
            try { type = TokenType.valueOf(typeName); }
            catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Unknown token type '" + typeName + "' at line " + lineNumber + ". Use the exact uppercase TINY token names, such as IDENTIFIER or SEMICOLON."); }
            if (value.isEmpty() || type == TokenType.ERROR) throw new IllegalArgumentException("Invalid token at line " + lineNumber + ".");
            tokens.add(new Token(value, type, position)); position += value.length() + 1;
        }
        if (tokens.isEmpty()) throw new IllegalArgumentException("The token list is empty. Enter one value, TOKEN_TYPE pair per line.");
        return tokens;
    }

    private void showTokens(List<Token> tokens) {
        tokenModel.setRowCount(0);
        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i); tokenModel.addRow(new Object[]{i + 1, token.value(), token.type().name(), token.position()});
        }
        tokenCount.setText(tokens.size() + (tokens.size() == 1 ? " token" : " tokens"));
    }

    private void showFailure(String message) {
        diagnostics.setText(message); status.setText("Input error · see Diagnostics");
        syntaxDiagram.setRoot(null);
        outputTabs.setSelectedIndex(2);
    }

    private void showError(String title, String detail) { JOptionPane.showMessageDialog(this, detail, title, JOptionPane.ERROR_MESSAGE); }

    public static void launch() { SwingUtilities.invokeLater(() -> { try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) { } new TinyCompilerGUI().setVisible(true); }); }
}
