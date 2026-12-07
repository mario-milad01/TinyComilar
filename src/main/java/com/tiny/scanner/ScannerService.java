package com.tiny.scanner;

import com.tiny.scanner.model.Token;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ScannerService {

    /** Result of running the scanner over a piece of input. */
    public record Result(List<Token> tokens, boolean errored, String errorMessage, int errorPosition) {
    }

    public Result scan(String source) {
        List<Token> tokens = new ArrayList<>();
        Lexer lexer = new Lexer(source);
        boolean errored = false;
        String errorMessage = null;
        int errorPosition = -1;

        Token t;
        while ((t = lexer.getToken()) != null) {
            tokens.add(t);
            if (t.isError()) {
                errored = true;
                errorPosition = t.position();
                errorMessage = String.format(
                        "Invalid token '%s' at character position %d. "
                                + "It is not a recognized TINY token (identifier, number, "
                                + "keyword, or operator).",
                        t.value(), t.position());
                break; // stop execution on the wrong token
            }
        }

        return new Result(tokens, errored, errorMessage, errorPosition);
    }

    public void writeTokenFile(Result result, Path outFile) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (Token t : result.tokens()) {
            sb.append(t.value()).append(", ").append(t.type().name()).append('\n');
        }
        if (result.errored()) {
            sb.append('\n');
            sb.append("ERROR: ").append(result.errorMessage()).append('\n');
            sb.append("Execution stopped at character position ").append(result.errorPosition()).append('\n');
        }
        Files.writeString(outFile, sb.toString(), StandardCharsets.UTF_8);
    }
}
