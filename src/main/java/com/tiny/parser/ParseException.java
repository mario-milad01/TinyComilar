package com.tiny.parser;

/**
 * Thrown when the token stream does not match the TINY grammar.
 *
 * @param message  reason for the failure
 * @param position 1-based character position of the offending token, or -1 for
 *                 EOF
 */
public class ParseException extends RuntimeException {

    private final int position;

    public ParseException(String message, int position) {
        super("Check the position column in the tokens tab \n\n" + message);
        this.position = position;
    }

    public int position() {
        return position;
    }
}
