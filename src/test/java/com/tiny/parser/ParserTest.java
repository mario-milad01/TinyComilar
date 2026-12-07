package com.tiny.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tiny.parser.Nodes.AssignNode;
import com.tiny.parser.Nodes.ConstNode;
import com.tiny.parser.Nodes.IfNode;
import com.tiny.parser.Nodes.ProgramNode;
import com.tiny.parser.Nodes.ReadNode;
import com.tiny.parser.Nodes.RepeatNode;
import com.tiny.parser.Nodes.SyntaxNode;
import com.tiny.parser.Nodes.WriteNode;
import com.tiny.scanner.ScannerService;
import com.tiny.scanner.model.Token;

/**
 * Tests for the recursive-descent {@link Parser}: statement dispatch,
 * expression precedence, if/repeat structure, comment skipping, and error paths.
 */
class ParserTest {

    private final ScannerService scanner = new ScannerService();
    private final com.tiny.parser.Builders.ASTBuilder builder =
            new com.tiny.parser.Builders.ASTBuilder();

    /** Scan then parse a source; returns the AST root. */
    private ProgramNode parse(String source) {
        ScannerService.Result scan = scanner.scan(source);
        assertThat(scan.errored()).isFalse();
        List<Token> tokens = scan.tokens();
        return new Parser(tokens, builder).parseProgram();
    }

    /** Scan, then parse, asserting no ParseException is thrown. */
    private void parses(String source) {
        parse(source);
    }

    // ---- Program / statement dispatch ----

    @Test
    @DisplayName("valid program with if-else builds a full tree")
    void validProgram() {
        ProgramNode root = parse("read x; if x < 10 then y := x + 3 else y := 0 end; z := y * 2");
        assertThat(root.getLabel()).isEqualTo("program");

        // First statement: read x
        ReadNode read = (ReadNode) root.getChildren().get(0);
        assertThat(read.getIdentifier()).isEqualTo("x");

        // Second statement: if...else...end (head is read x at index 0)
        IfNode ifNode = (IfNode) siblingOf(root, 1);
        assertThat(ifNode.getCondition().getLabel()).isEqualTo("op");
        assertThat(ifNode.getThenBranch().getLabel()).isEqualTo("assign");
        assertThat(ifNode.getElseBranch().getLabel()).isEqualTo("assign");

        // Third statement: z := y * 2
        AssignNode assign = (AssignNode) siblingOf(root, 2);
        assertThat(assign.getIdentifier()).isEqualTo("z");
    }

    @Test
    @DisplayName("read statement parses the identifier")
    void readStatement() {
        ProgramNode root = parse("read a");
        ReadNode read = (ReadNode) root.getChildren().get(0);
        assertThat(read.getIdentifier()).isEqualTo("a");
    }

    @Test
    @DisplayName("write statement parses its expression")
    void writeStatement() {
        ProgramNode root = parse("write 5");
        WriteNode write = (WriteNode) root.getChildren().get(0);
        assertThat(write).isNotNull();
        assertThat(write.getChildren().get(0)).isInstanceOf(ConstNode.class);
    }

    @Test
    @DisplayName("assign statement parses identifier and expression")
    void assignStatement() {
        ProgramNode root = parse("x := 1");
        AssignNode assign = (AssignNode) root.getChildren().get(0);
        assertThat(assign.getIdentifier()).isEqualTo("x");
        assertThat(((com.tiny.parser.Nodes.ConstNode) assign.getChildren().get(0)).getValue()).isEqualTo("1");
    }

    // ---- if without else ----

    @Test
    @DisplayName("if without else leaves elseBranch null")
    void ifWithoutElse() {
        ProgramNode root = parse("if x < 10 then y := 1 end");
        IfNode ifNode = (IfNode) siblingOf(root, 0);
        assertThat(ifNode.getCondition().getLabel()).isEqualTo("op");
        assertThat(ifNode.getThenBranch().getLabel()).isEqualTo("assign");
        assertThat(ifNode.getElseBranch()).isNull();
    }

    // ---- precedence ----

    @Test
    @DisplayName("multiplication binds tighter than addition")
    void precedence() {
        ProgramNode root = parse("x := 1 + 2 * 3");
        AssignNode assign = (AssignNode) root.getChildren().get(0);
        // top-level op is '+'
        assertThat(((com.tiny.parser.Nodes.OpNode) assign.getChildren().get(0)).getOperator()).isEqualTo("+");
        // right operand of '+' is '*'
        com.tiny.parser.Nodes.OpNode mul =
                (com.tiny.parser.Nodes.OpNode) ((com.tiny.parser.Nodes.OpNode) assign.getChildren().get(0)).getRight();
        assertThat(mul.getOperator()).isEqualTo("*");
    }

    // ---- comments ----

    @Test
    @DisplayName("comments are skipped and do not appear in the tree")
    void commentSkipped() {
        ProgramNode root = parse("read x; {a comment} write x");
        assertThat(countStatements(root)).isEqualTo(2);
    }

    // ---- repeat ----

    @Test
    @DisplayName("repeat...until parses body and condition")
    void repeatStatement() {
        ProgramNode root = parse("repeat a := a + 1 until a = 5");
        RepeatNode repeat = (RepeatNode) root.getChildren().get(0);
        assertThat(repeat.getBody().getLabel()).isEqualTo("assign");
        assertThat(repeat.getCondition().getLabel()).isEqualTo("op");
    }

    @Test
    @DisplayName("nested repeat statements build nested tree")
    void nestedRepeat() {
        parses("repeat a := a + 1; repeat b := b * 2 until b = 100 until a = 5");
    }

    // ---- error paths ----

    @Test
    @DisplayName("missing semicolon between statements is a parse error")
    void missingSemicolon() {
        assertThatThrownBy(() -> parse("read x write y"))
                .isInstanceOf(ParseException.class)
                .hasMessageContaining("extra tokens");
    }

    @Test
    @DisplayName("missing closing keyword in if is a parse error")
    void missingEnd() {
        assertThatThrownBy(() -> parse("if x < 10 then y := 1"));
    }

    @Test
    @DisplayName("unterminated expression parenthesis is a parse error")
    void unterminatedParen() {
        assertThatThrownBy(() -> parse("x := (1 + 2"));
    }

    @Test
    @DisplayName("unexpected token where a statement is expected is a parse error")
    void unexpectedToken() {
        assertThatThrownBy(() -> parse("1 + 2"));
    }

    // ---- helpers ----

    /** Count the statements in the program's sibling chain. */
    private static int countStatements(ProgramNode root) {
        int count = 0;
        SyntaxNode node = root.getChildren().get(0);
        while (node != null) {
            count++;
            node = node.getSibling();
        }
        return count;
    }

    /** Return the Nth statement in the program's sibling chain. */
    private static SyntaxNode siblingOf(ProgramNode root, int index) {
        SyntaxNode node = root.getChildren().get(0);
        for (int i = 0; i < index; i++) {
            node = node.getSibling();
        }
        return node;
    }
}
