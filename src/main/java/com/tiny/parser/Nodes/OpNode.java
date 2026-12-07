package com.tiny.parser.Nodes;

public class OpNode extends SyntaxNode{
    private final String operator;
    private final SyntaxNode left;
    private final SyntaxNode right;

    public OpNode(String operator, SyntaxNode left, SyntaxNode right) {
        super("op", operator);
        this.operator = operator;
        this.left = left;
        this.right = right;
        addChild(left);
        addChild(right);
    }

    public String getOperator() {
        return operator;
    }

    public SyntaxNode getLeft() {
        return left;
    }

    public SyntaxNode getRight() {
        return right;
    }
}
