package com.tiny.scanner;

import com.tiny.scanner.model.Token;
import com.tiny.scanner.model.TokenType;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class Lexer {

    /** Keywords that share the identifier rule but map to a specific token type. */
    private static final Set<String> KEYWORDS = new HashSet<>(Arrays.asList(
            "if", "then", "else", "end", "repeat", "until", "read", "write"));

    private final String src;
    private int pos;

    public Lexer(String source) {
        this.src = source == null ? "" : source;
        this.pos = 0;
    }

    public Token getToken() {
        if (pos >= src.length()) {
            return null; // clean end of input
        }

        char c = src.charAt(pos);

        // Skip whitespace and pull the next real token.
        if (isWhitespace(c)) {
            while (pos < src.length() && isWhitespace(src.charAt(pos))) {
                pos++;
            }
            return getToken();
        }

        // Identifier or keyword: a run of letters.
        if (isAlpha(c)) {
            int start = pos;
            while (pos < src.length() && isAlpha(src.charAt(pos))) {
                pos++;
            }
            String word = src.substring(start, pos);
            TokenType type = KEYWORDS.contains(word.toLowerCase())
                    ? TokenType.valueOf(word.toUpperCase())
                    : TokenType.IDENTIFIER;
            return new Token(word, type, start + 1);
        }

        // Number: a run of digits.
        if (isDigit(c)) {
            int start = pos;
            while (pos < src.length() && isDigit(src.charAt(pos))) {
                pos++;
            }
            return new Token(src.substring(start, pos), TokenType.NUMBER, start + 1);
        }

        // Comment: { ... } — emit the full comment (braces included) as one token.
        if (c == '{') {
            int start = pos;
            pos++; // consume '{'
            while (pos < src.length() && src.charAt(pos) != '}') {
                pos++;
            }
            if (pos < src.length()) {
                pos++; // consume '}'
            } else {
                // Unterminated comment: no closing '}' before end of input.
                return new Token(src.substring(start), TokenType.ERROR, start + 1);
            }
            return new Token(src.substring(start, pos), TokenType.COMMENT, start + 1);
        }

        // Multi-character ASSIGN (:=).
        if (c == ':' && pos + 1 < src.length() && src.charAt(pos + 1) == '=') {
            pos += 2;
            return new Token(":=", TokenType.ASSIGN, pos - 1);
        }

        // Single-character tokens.
        switch (c) {
            case ';' -> {
                pos++;
                return new Token(";", TokenType.SEMICOLON, pos);
            }
            case '<' -> {
                pos++;
                return new Token("<", TokenType.LESSTHAN, pos - 1);
            }
            case '=' -> {
                pos++;
                return new Token("=", TokenType.EQUAL, pos - 1);
            }
            case '+' -> {
                pos++;
                return new Token("+", TokenType.PLUS, pos - 1);
            }
            case '-' -> {
                pos++;
                return new Token("-", TokenType.MINUS, pos - 1);
            }
            case '*' -> {
                pos++;
                return new Token("*", TokenType.MULT, pos - 1);
            }
            case '/' -> {
                pos++;
                return new Token("/", TokenType.DIV, pos - 1);
            }
            case '(' -> {
                pos++;
                return new Token("(", TokenType.OPENBRACKET, pos - 1);
            }
            case ')' -> {
                pos++;
                return new Token(")", TokenType.CLOSEDBRACKET, pos - 1);
            }
            default -> {
                String bad = String.valueOf(c);
                pos++;
                return new Token(bad, TokenType.ERROR, pos);
            }
        }
    }

    private static boolean isWhitespace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r';
    }

    private static boolean isAlpha(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    private static boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }
}
