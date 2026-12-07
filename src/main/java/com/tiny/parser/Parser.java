package com.tiny.parser;

import com.tiny.parser.Builders.ASTBuilder;
import com.tiny.parser.Nodes.*;
import com.tiny.scanner.model.Token;
import com.tiny.scanner.model.TokenType;

import java.util.List;

/**
 * Recursive-descent parser for the TINY language.
 * The parser is read-only over the token list: it never mutates tokens.
 */
public class Parser {

    private final List<Token> tokens;
    private final ASTBuilder builder;
    private int pos;

    public Parser(List<Token> tokens, ASTBuilder builder) {
        this.tokens = tokens;
        this.builder = builder;
        this.pos = 0;
    }

    // ------------------------------------------------------------------
    // Entry point
    // ------------------------------------------------------------------

    /** Parse the whole program and return the AST root. */
    public ProgramNode parseProgram() {
        SyntaxNode head = parseStmtSequence();
        // Fail loudly if tokens were left over (e.g. a missing ';' between statements).
        if (!isExhausted()) {
            Token leftover = tokens.get(pos);
            throw new ParseException(
                    "Unexpected extra tokens after statement: '" + leftover.value() + "'" +
                            "; a ';' separator may be missing", leftover.position());
        }
        return builder.buildProgram(head);
    }

    /** @return the current token index into the token list. */
    public int pos() {
        return pos;
    }

    /**
     * @return true if every token has been consumed (no leftover input).
     *         A complete parse must consume all tokens; leftover tokens mean
     *         the parser accepted an incomplete program (e.g. a missing ';').
     */
    public boolean isExhausted() {
        int p = pos;
        while (p < tokens.size() && tokens.get(p).type() == TokenType.COMMENT) {
            p++;
        }
        return p >= tokens.size();
    }

    // ------------------------------------------------------------------
    // Statement-level rules
    // ------------------------------------------------------------------

    /**
     * Statement router: pick the statement subtype by first token, then parse it.
     */
    private SyntaxNode parseStatement() {
        Token tok = peek();
        if (tok == null) {
            throw new ParseException("Unexpected end of input; expected a statement", -1);
        }
        switch (tok.type()) {
            case IF:          return parseIf();
            case REPEAT:      return parseRepeat();
            case READ:        return parseRead();
            case WRITE:       return parseWrite();
            case IDENTIFIER:  return parseAssign();
            default:
                throw new ParseException(
                        "Unexpected '" + tok.value() + "'; expected a statement", tok.position());
        }
    }

    /** stmt-sequence: statement { ; statement }. */
    private SyntaxNode parseStmtSequence() {
        SyntaxNode head = parseStatement();
        while (match(TokenType.SEMICOLON)) {
            head = builder.linkSiblings(head, parseStatement());
        }
        return head;
    }

    /** if exp then stmt-sequence [ else stmt-sequence ] end */
    private SyntaxNode parseIf() {
        expect(TokenType.IF);
        SyntaxNode condition = parseExp();
        expect(TokenType.THEN);
        SyntaxNode thenBranch = parseStmtSequence();
        SyntaxNode elseBranch = null;
        if (match(TokenType.ELSE)) {
            elseBranch = parseStmtSequence();
        }
        expect(TokenType.END);
        if (elseBranch != null) {
            return builder.buildIf(condition, thenBranch, elseBranch);
        }
        return builder.buildIf(condition, thenBranch);
    }

    /** repeat stmt-sequence until exp */
    private SyntaxNode parseRepeat() {
        expect(TokenType.REPEAT);
        SyntaxNode body = parseStmtSequence();
        expect(TokenType.UNTIL);
        SyntaxNode condition = parseExp();
        return builder.buildRepeat(body, condition);
    }

    /** identifier := exp */
    private SyntaxNode parseAssign() {
        Token id = expect(TokenType.IDENTIFIER);
        expect(TokenType.ASSIGN);
        SyntaxNode expression = parseExp();
        return builder.buildAssign(id.value(), expression);
    }

    /** read identifier */
    private SyntaxNode parseRead() {
        expect(TokenType.READ);
        Token id = expect(TokenType.IDENTIFIER);
        return builder.buildRead(id.value());
    }

    /** write exp */
    private SyntaxNode parseWrite() {
        expect(TokenType.WRITE);
        SyntaxNode expression = parseExp();
        return builder.buildWrite(expression);
    }

    // ------------------------------------------------------------------
    // Expression-level rules
    // ------------------------------------------------------------------

    /** simple-exp [ comparison-op simple-exp ] */
    private SyntaxNode parseExp() {
        SyntaxNode left = parseSimpleExp();
        Token tok = peek();
        if (tok != null
                && (tok.type() == TokenType.LESSTHAN || tok.type() == TokenType.EQUAL)) {
            next();
            SyntaxNode right = parseSimpleExp();
            return builder.buildOp(tok.value(), left, right);
        }
        return left;
    }

    /** term { addop term } */
    private SyntaxNode parseSimpleExp() {
        SyntaxNode left = parseTerm();
        while (true) {
            Token tok = peek();
            if (tok != null
                    && (tok.type() == TokenType.PLUS || tok.type() == TokenType.MINUS)) {
                next();
                left = builder.buildOp(tok.value(), left, parseTerm());
            } else {
                break;
            }
        }
        return left;
    }

    /** factor { mulop factor } */
    private SyntaxNode parseTerm() {
        SyntaxNode left = parseFactor();
        while (true) {
            Token tok = peek();
            if (tok != null
                    && (tok.type() == TokenType.MULT || tok.type() == TokenType.DIV)) {
                next();
                left = builder.buildOp(tok.value(), left, parseFactor());
            } else {
                break;
            }
        }
        return left;
    }

    /** ( exp ) | number | identifier */
    private SyntaxNode parseFactor() {
        Token tok = peek();
        if (tok == null) {
            throw new ParseException("Unexpected end of input; expected a factor", -1);
        }
        switch (tok.type()) {
            case OPENBRACKET:
                next();
                SyntaxNode exp = parseExp();
                expect(TokenType.CLOSEDBRACKET);
                return exp;
            case NUMBER:
                next();
                return builder.buildConst(tok.value());
            case IDENTIFIER:
                next();
                return builder.buildId(tok.value());
            default:
                throw new ParseException(
                        "Unexpected '" + tok.value() + "'; expected a factor", tok.position());
        }
    }

    // ------------------------------------------------------------------
    // Lookahead / token-stream helpers
    // ------------------------------------------------------------------

    /** Peek at the current token, skipping COMMENT tokens transparently. */
    private Token peek() {
        skipComments();
        return pos < tokens.size() ? tokens.get(pos) : null;
    }

    /** Advance past the current token, skipping COMMENT tokens transparently. */
    private Token next() {
        skipComments();
        Token tok = pos < tokens.size() ? tokens.get(pos++) : null;
        skipComments();
        return tok;
    }

    /** Consume the current token if it matches t; otherwise leave it in place. */
    private boolean match(TokenType t) {
        Token tok = peek();
        if (tok != null && tok.type() == t) {
            next();
            return true;
        }
        return false;
    }

    /** Consume the current token or fail with a ParseException. */
    private Token expect(TokenType t) {
        Token tok = peek();
        if (tok == null || tok.type() != t) {
            throw new ParseException(
                    "Expected " + t + " but found " + (tok == null ? "end of input" : "'" + tok.value() + "'"),
                    tok == null ? -1 : tok.position());
        }
        return next();
    }

    /** Skip over COMMENT tokens; the parser sees a comment-free token stream. */
    private void skipComments() {
        while (pos < tokens.size() && tokens.get(pos).type() == TokenType.COMMENT) {
            pos++;
        }
    }
}
