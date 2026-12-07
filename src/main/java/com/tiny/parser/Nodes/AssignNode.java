package com.tiny.parser.Nodes;

public class AssignNode extends SyntaxNode{
    private final String identifier;
    private final SyntaxNode expression;

    public AssignNode(String identifier, SyntaxNode expression) {
        super("assign", identifier);
        this.identifier = identifier;
        this.expression = expression;
        addChild(expression);
    }

    public String getIdentifier() {
        return identifier;
    }

    public SyntaxNode getExpression() {
        return expression;
    }
}
