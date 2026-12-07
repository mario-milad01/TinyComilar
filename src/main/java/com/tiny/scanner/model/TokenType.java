package com.tiny.scanner.model;

public enum TokenType {
    SEMICOLON(";", "Semicolon"),
    IF("if", "Keyword IF"),
    THEN("then", "Keyword THEN"),
    ELSE("else", "Keyword ELSE"),
    END("end", "Keyword END"),
    REPEAT("repeat", "Keyword REPEAT"),
    UNTIL("until", "Keyword UNTIL"),
    IDENTIFIER("", "Identifier"),
    ASSIGN(":=", "Assignment"),
    READ("read", "Keyword READ"),
    WRITE("write", "Keyword WRITE"),
    LESSTHAN("<", "Less-than"),
    EQUAL("=", "Equal"),
    PLUS("+", "Plus"),
    MINUS("-", "Minus"),
    MULT("*", "Mult"),
    DIV("/", "Div"),
    OPENBRACKET("(", "Open bracket"),
    CLOSEDBRACKET(")", "Close bracket"),
    NUMBER("", "Number"),
    COMMENT("{", "Comment"),
    ERROR("", "Error");

    private final String lexeme;
    private final String description;

    TokenType(String lexeme, String description) {
        this.lexeme = lexeme;
        this.description = description;
    }

    public String lexeme() {
        return lexeme;
    }

    public String description() {
        return description;
    }
}
