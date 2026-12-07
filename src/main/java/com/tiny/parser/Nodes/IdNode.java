package com.tiny.parser.Nodes;

public class IdNode extends SyntaxNode{
    private final String name;

    public IdNode(String name) {
        super("id", name);
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
