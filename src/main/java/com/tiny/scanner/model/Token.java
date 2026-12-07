package com.tiny.scanner.model;

/**
 * A single lexical token.
 *
 * @param value      the string value (lexeme) of the token, e.g. "abc" or "12"
 * @param type       the token type
 * @param position   the 1-based character position where the token starts (for diagnostics)
 */
public record Token(String value, TokenType type, int position) {

    public boolean isError() {
        return type == TokenType.ERROR;
    }

    @Override
    public String toString() {
        return value + ", " + type.name();
    }
}
