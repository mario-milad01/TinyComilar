package com.tiny.parser.Nodes;

public class WriteNode extends SyntaxNode{
    private final SyntaxNode expression;

    public WriteNode(SyntaxNode expression) {
        super("write", null);
        this.expression = expression;
        addChild(expression);
    }

    public SyntaxNode getExpression() {
        return expression;
    }
}
