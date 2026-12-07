package com.tiny.parser.Nodes;

public class ConstNode extends SyntaxNode{
    private final String value;

    public ConstNode(String value) {
        super("const", value);
        this.value = value;
    }
    public String getValue() {
        return value;
    }
}
