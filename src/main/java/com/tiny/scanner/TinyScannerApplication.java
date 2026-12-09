package com.tiny.scanner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

import com.tiny.scanner.model.Token;

public final class TinyScannerApplication {

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            TinyCompilerGUI.launch();
            return;
        }
        ScannerService service = new ScannerService();

        String source;
        if (args.length > 0 && !args[0].equals("-")) {
            source = Files.readString(Path.of(args[0]));
        } else {
            try (Scanner scanner = new Scanner(System.in).useDelimiter("\\A")) {
                source = scanner.next();
            }
        }

        ScannerService.Result result = service.scan(source);

        // Print the token list.
        for (Token t : result.tokens()) {
            System.out.println(t.value() + ", " + t.type().name());
        }

        // Persist the (tokenValue, tokenType) list (and error, if any) to a file.
        Path outFile = Path.of("tiny_tokens.txt");
        service.writeTokenFile(result, outFile);
        System.out.println("Token list written to " + outFile.toAbsolutePath());

        if (result.errored()) {
            System.out.println();
            System.out.println("ERROR: " + result.errorMessage());
            System.out.println("Execution stopped.");
            System.exit(1);
        }

        System.out.println();
        System.out.println("Scan completed with no errors. " + result.tokens().size() + " token(s).");
    }
}
