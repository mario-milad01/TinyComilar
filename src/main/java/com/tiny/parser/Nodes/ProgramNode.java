package com.tiny.parser.Nodes;

public class ProgramNode extends SyntaxNode {
    private final SyntaxNode firstStatement;

    public ProgramNode(SyntaxNode firstStatement) {
        super("program", null);
        this.firstStatement = firstStatement;
        addChild(firstStatement);
    }

    public SyntaxNode getFirstStatement() {
        return firstStatement;
    }
}
