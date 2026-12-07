package com.tiny.parser.Nodes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public abstract class SyntaxNode {
    private final String label;
    private final String detail;
    private final List<SyntaxNode> children = new ArrayList<>();
    private SyntaxNode sibling;

    protected SyntaxNode(String label, String detail) {
        this.label = Objects.requireNonNull(label, "label must not be null");
        this.detail = detail;
    }

    public String getLabel() {
        return label;
    }

    public String getDetail() {
        return detail;
    }

    public String getDisplayText() {
        if (detail == null || detail.isBlank()) {
            return label;
        }
        return label + " (" + detail + ")";
    }

    public List<SyntaxNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    protected void addChild(SyntaxNode child) {
        if (child != null) {
            children.add(child);
        }
    }

    public SyntaxNode getSibling() {
        return sibling;
    }

    public void setSibling(SyntaxNode sibling) {
        this.sibling = sibling;
    }

    public SyntaxNode appendSibling(SyntaxNode nextSibling) {
        if (nextSibling == null) {
            return this;
        }
        SyntaxNode current = this;
        while (current.sibling != null) {
            current = current.sibling;
        }
        current.sibling = nextSibling;
        return this;
    }

    @Override
    public String toString() {
        return getDisplayText();
    }
}
