package com.tiny.scanner;

import static org.assertj.core.api.Assertions.assertThat;

import com.tiny.scanner.model.Token;
import com.tiny.scanner.model.TokenType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Unit tests for the TINY scanner (Lexer) and the ScannerService.
 */
class ScannerTest {

    /** Helper: consume every token from a source into a list. */
    private static List<Token> scanAll(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = new ArrayList<>();
        Token t;
        while ((t = lexer.getToken()) != null) {
            tokens.add(t);
        }
        return tokens;
    }

    private static void assertTypes(List<Token> tokens, TokenType... expected) {
        assertThat(tokens).hasSize(expected.length);
        for (int i = 0; i < expected.length; i++) {
            assertThat(tokens.get(i).type()).isEqualTo(expected[i]);
        }
    }

    // ---- Keywords ----

    @Test
    @DisplayName("keywords map to their keyword types")
    void keywords() {
        assertTypes(scanAll("if then end repeat until read write"),
                TokenType.IF, TokenType.THEN, TokenType.END, TokenType.REPEAT,
                TokenType.UNTIL, TokenType.READ, TokenType.WRITE);
    }

    // ---- Identifiers ----

    @ParameterizedTest
    @DisplayName("identifiers are recognized by value")
    @MethodSource("identifiers")
    void identifier(String name) {
        Token t = scanAll(name).get(0);
        assertThat(t.type()).isEqualTo(TokenType.IDENTIFIER);
        assertThat(t.value()).isEqualTo(name);
    }

    static Stream<Arguments> identifiers() {
        return Stream.of(
                Arguments.of("x"),
                Arguments.of("abc"),
                Arguments.of("xyz"),
                Arguments.of("myVar")
        );
    }

    @Test
    @DisplayName("identifiers are letters only: a trailing digit starts a NUMBER")
    void identifierIsLettersOnly() {
        // "variable1" -> IDENTIFIER "variable", then NUMBER "1"
        assertTypes(scanAll("variable1"), TokenType.IDENTIFIER, TokenType.NUMBER);
    }

    @Test
    @DisplayName("a number ends where a letter begins")
    void numberStopsAtLetter() {
        // "123abc" -> NUMBER "123", then IDENTIFIER "abc"
        assertTypes(scanAll("123abc"), TokenType.NUMBER, TokenType.IDENTIFIER);
    }

    // ---- Numbers ----

    @ParameterizedTest
    @DisplayName("numbers are recognized by value")
    @MethodSource("numbers")
    void number(String digits) {
        Token t = scanAll(digits).get(0);
        assertThat(t.type()).isEqualTo(TokenType.NUMBER);
        assertThat(t.value()).isEqualTo(digits);
    }

    static Stream<Arguments> numbers() {
        return Stream.of(
                Arguments.of("12"),
                Arguments.of("289"),
                Arguments.of("0")
        );
    }

    // ---- Operators and punctuation ----

    @Test
    @DisplayName("single-char operators and punctuation")
    void operators() {
        assertTypes(scanAll("; < = + - * / ( )"),
                TokenType.SEMICOLON, TokenType.LESSTHAN, TokenType.EQUAL,
                TokenType.PLUS, TokenType.MINUS, TokenType.MULT, TokenType.DIV,
                TokenType.OPENBRACKET, TokenType.CLOSEDBRACKET);
    }

    @Test
    @DisplayName("assignment := is a single ASSIGN token")
    void assignment() {
        Token t = scanAll("a := b").get(1);
        assertThat(t.type()).isEqualTo(TokenType.ASSIGN);
        assertThat(t.value()).isEqualTo(":=");
    }

    // ---- Whitespace handling ----

    @Test
    @DisplayName("spaces, tabs and newlines are skipped")
    void whitespace() {
        assertTypes(scanAll("   x\n\t:=\t  10"),
                TokenType.IDENTIFIER, TokenType.ASSIGN, TokenType.NUMBER);
    }

    @Test
    @DisplayName("multi-line input is scanned across lines")
    void multiLine() {
        String src = "read x\nif x < 10 then\n  write 12\nend";
        assertTypes(scanAll(src),
                TokenType.READ, TokenType.IDENTIFIER, TokenType.IF, TokenType.IDENTIFIER,
                TokenType.LESSTHAN, TokenType.NUMBER, TokenType.THEN, TokenType.WRITE,
                TokenType.NUMBER, TokenType.END);
    }

    // ---- Identifier vs keyword ----

    @Test
    @DisplayName("identifier that looks like a keyword prefix keeps its letters")
    void identifierLikeKeyword() {
        // "then" is a keyword; "thenx" is an identifier
        Token t = scanAll("thenx").get(0);
        assertThat(t.type()).isEqualTo(TokenType.IDENTIFIER);
        assertThat(t.value()).isEqualTo("thenx");
    }

    // ---- EOF ----

    @Test
    @DisplayName("getToken returns null at end of input (clean stop)")
    void eof() {
        Lexer lexer = new Lexer("x");
        assertThat(lexer.getToken()).isNotNull();
        assertThat(lexer.getToken()).isNull();
    }

    @Test
    @DisplayName("empty input produces no tokens")
    void emptyInput() {
        assertThat(scanAll("")).isEmpty();
        assertThat(scanAll("   \n\t ")).isEmpty();
    }

    // ---- Error handling ----

    @Test
    @DisplayName("invalid character yields an ERROR token and stops")
    void invalidCharacter() {
        Lexer lexer = new Lexer("a @ b");
        List<Token> tokens = new ArrayList<>();
        Token t;
        while ((t = lexer.getToken()) != null) {
            tokens.add(t);
            if (t.isError()) break; // scanner stops after the error
        }
        assertTypes(tokens, TokenType.IDENTIFIER, TokenType.ERROR);
        assertThat(tokens.get(1).value()).isEqualTo("@");
    }

    @Test
    @DisplayName("a number followed by a letter splits into NUMBER then IDENTIFIER")
    void numberThenLetter() {
        // "12x" -> NUMBER "12", then IDENTIFIER "x"
        assertTypes(scanAll("12x"), TokenType.NUMBER, TokenType.IDENTIFIER);
    }

    // ---- ScannerService ----

    @Test
    @DisplayName("ScannerService scans a full program and reports no error")
    void serviceSuccess() {
        ScannerService service = new ScannerService();
        ScannerService.Result r = service.scan("read x\nif x < 10 then write 12 end");
        assertThat(r.errored()).isFalse();
        assertThat(r.tokens()).hasSize(10);
        assertThat(r.errorMessage()).isNull();
    }

    // ---- ELSE keyword ----

    @Test
    @DisplayName("else maps to the ELSE keyword type")
    void elseKeyword() {
        assertTypes(scanAll("if x < 5 then y := 1 else y := 2 end"),
                TokenType.IF, TokenType.IDENTIFIER, TokenType.LESSTHAN, TokenType.NUMBER,
                TokenType.THEN, TokenType.IDENTIFIER, TokenType.ASSIGN, TokenType.NUMBER,
                TokenType.ELSE, TokenType.IDENTIFIER, TokenType.ASSIGN, TokenType.NUMBER,
                TokenType.END);
    }

    @Test
    @DisplayName("else is keyword, but 'elsewhere' is an identifier")
    void elseIsKeywordNotIdentifier() {
        Token t = scanAll("elsewhere").get(0);
        assertThat(t.type()).isEqualTo(TokenType.IDENTIFIER);
        assertThat(t.value()).isEqualTo("elsewhere");
    }

    // ---- COMMENT tokens ----

    @Test
    @DisplayName("a { ... } comment is a single COMMENT token with its braces")
    void commentToken() {
        List<Token> tokens = scanAll("x {hello world} y");
        assertThat(tokens).hasSize(3);
        assertThat(tokens.get(1).type()).isEqualTo(TokenType.COMMENT);
        assertThat(tokens.get(1).value()).isEqualTo("{hello world}");
        assertThat(tokens.get(1).position()).isPositive();
    }

    @Test
    @DisplayName("comments are captured between real tokens")
    void commentBetweenTokens() {
        assertTypes(scanAll("a := 1 {note} b := 2"),
                TokenType.IDENTIFIER, TokenType.ASSIGN, TokenType.NUMBER,
                TokenType.COMMENT, TokenType.IDENTIFIER, TokenType.ASSIGN,
                TokenType.NUMBER);
    }

    @Test
    @DisplayName("a comment spanning multiple lines is one COMMENT token")
    void multiLineComment() {
        List<Token> tokens = scanAll("x := 1 {line one\nline two} y := 2");
        assertThat(tokens).hasSize(7);
        assertThat(tokens.get(3).type()).isEqualTo(TokenType.COMMENT);
        assertThat(tokens.get(3).value()).contains("\n");
    }

    @Test
    @DisplayName("an unterminated comment yields an ERROR token")
    void unterminatedComment() {
        Lexer lexer = new Lexer("x {no closing brace");
        List<Token> tokens = new ArrayList<>();
        Token t;
        while ((t = lexer.getToken()) != null) {
            tokens.add(t);
            if (t.isError()) break;
        }
        assertThat(tokens).hasSize(2);
        assertThat(tokens.get(1).type()).isEqualTo(TokenType.ERROR);
        assertThat(tokens.get(1).value()).startsWith("{");
    }

    @Test
    @DisplayName("ScannerService scans a program with comments and else, no error")
    void serviceWithCommentAndElse() {
        ScannerService service = new ScannerService();
        ScannerService.Result r = service.scan("if x < 5 then y := 1 else y := 2 end {ok}");
        assertThat(r.errored()).isFalse();
        List<TokenType> types = r.tokens().stream().map(Token::type)
                .collect(Collectors.toList());
        assertThat(types).containsExactly(
                TokenType.IF, TokenType.IDENTIFIER, TokenType.LESSTHAN, TokenType.NUMBER,
                TokenType.THEN, TokenType.IDENTIFIER, TokenType.ASSIGN, TokenType.NUMBER,
                TokenType.ELSE, TokenType.IDENTIFIER, TokenType.ASSIGN, TokenType.NUMBER,
                TokenType.END, TokenType.COMMENT);
    }

    @Test
    @DisplayName("ScannerService reports an unterminated comment as an error")
    void serviceUnterminatedComment() {
        ScannerService service = new ScannerService();
        ScannerService.Result r = service.scan("x {unterminated");
        assertThat(r.errored()).isTrue();
        assertThat(r.tokens().get(1).type()).isEqualTo(TokenType.ERROR);
        assertThat(r.errorMessage()).contains("{");
    }

    @Test
    @DisplayName("ScannerService reports the error reason and stops")
    void serviceError() {
        ScannerService service = new ScannerService();
        ScannerService.Result r = service.scan("a @ b");
        assertThat(r.errored()).isTrue();
        assertThat(r.tokens()).hasSize(2);
        assertThat(r.tokens().get(1).type()).isEqualTo(TokenType.ERROR);
        assertThat(r.errorMessage()).contains("@");
        assertThat(r.errorPosition()).isPositive();
    }
}
