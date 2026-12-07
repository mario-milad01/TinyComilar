package com.tiny.parser.Nodes;

public class ReadNode extends SyntaxNode{
    private final String identifier;

    public ReadNode(String identifier) {
        super("read", identifier);
        this.identifier = identifier;
    }

    public String getIdentifier() {
        return identifier;
    }
}
