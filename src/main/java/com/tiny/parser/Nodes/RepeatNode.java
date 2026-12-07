package com.tiny.parser.Nodes;

public class RepeatNode extends SyntaxNode{
    private final SyntaxNode body;
    private final SyntaxNode condition;

    public RepeatNode(SyntaxNode body, SyntaxNode condition) {
        super("repeat", null);
        this.body = body;
        this.condition = condition;
        addChild(body);
        addChild(condition);
    }

    public SyntaxNode getBody() {
        return body;
    }

    public SyntaxNode getCondition() {
        return condition;
    }
}
