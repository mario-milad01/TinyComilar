package com.tiny.parser.Nodes;

public class IfNode extends SyntaxNode{
    private final SyntaxNode condition;
    private final SyntaxNode thenBranch;
    private final SyntaxNode elseBranch;

    public IfNode(SyntaxNode condition, SyntaxNode thenBranch, SyntaxNode elseBranch) {
        super("if", null);
        this.condition = condition;
        this.thenBranch = thenBranch;
        this.elseBranch = elseBranch;
        addChild(condition);
        addChild(thenBranch);
        addChild(elseBranch);
    }

    public SyntaxNode getCondition() {
        return condition;
    }

    public SyntaxNode getThenBranch() {
        return thenBranch;
    }

    public SyntaxNode getElseBranch() {
        return elseBranch;
    }
}
