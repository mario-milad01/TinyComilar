package com.tiny.parser.Builders;

import com.tiny.parser.Nodes.*;

import java.util.List;

public class ASTBuilder {
    public ProgramNode buildProgram(SyntaxNode firstStatement) {
        return new ProgramNode(firstStatement);
    }

    public IfNode buildIf(SyntaxNode condition, SyntaxNode thenBranch) {
        return new IfNode(condition, thenBranch, null);
    }

    public IfNode buildIf(SyntaxNode condition, SyntaxNode thenBranch, SyntaxNode elseBranch) {
        return new IfNode(condition, thenBranch, elseBranch);
    }

    public RepeatNode buildRepeat(SyntaxNode body, SyntaxNode condition) {
        return new RepeatNode(body, condition);
    }

    public AssignNode buildAssign(String identifier, SyntaxNode expression) {
        return new AssignNode(identifier, expression);
    }

    public ReadNode buildRead(String identifier) {
        return new ReadNode(identifier);
    }

    public WriteNode buildWrite(SyntaxNode expression) {
        return new WriteNode(expression);
    }

    public OpNode buildOp(String operator, SyntaxNode left, SyntaxNode right) {
        return new OpNode(operator, left, right);
    }

    public IdNode buildId(String name) {
        return new IdNode(name);
    }

    public ConstNode buildConst(String value) {
        return new ConstNode(value);
    }

    public SyntaxNode linkSiblings(SyntaxNode first, SyntaxNode second) {
        if (first == null) {
            return second;
        }
        return first.appendSibling(second);
    }

    public SyntaxNode linkStatements(List<SyntaxNode> statements) {
        if (statements == null || statements.isEmpty()) {
            return null;
        }
        SyntaxNode head = null;
        for (SyntaxNode stmt : statements) {
            head = linkSiblings(head, stmt);
        }
        return head;
    }
}
