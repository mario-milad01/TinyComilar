import com.tiny.parser.ParseException;
import com.tiny.parser.Parser;
import com.tiny.parser.Builders.ASTBuilder;
import com.tiny.parser.Nodes.ProgramNode;
import com.tiny.parser.Nodes.SyntaxNode;
import com.tiny.scanner.ScannerService;
import com.tiny.scanner.model.Token;

import java.util.List;

/**
 * Reference driver: shows how to use the {@link Parser} end-to-end.
 *
 * Run:
 *   javac -cp <scanner-classes> -d out Driver.java && java -cp out:. Driver
 */
public class Driver {

    public static void main(String[] args) {
        // Each sample is run independently so you can see each parse result.
        runSample("valid program", "read x; if x < 10 then y := x + 3 else y := 0 end; z := y * 2");
        runSample("with comment",  "read x; {read more} write x");
        runSample("nested repeat", "repeat a := a + 1; repeat b := b * 2 until b = 100 until a = 5");
        runSample("missing semicolon (error)", "read x write y");
    }

    /**
     * Scan a source, parse it, and print the resulting AST.
     *
     * @param label   a short name shown before the output
     * @param source  TINY source code to scan and parse
     */
    static void runSample(String label, String source) {
        System.out.println("=== " + label + " ===");
        System.out.println("input: " + source);

        // Step 1: scan into tokens.
        ScannerService scanner = new ScannerService();
        ScannerService.Result scan = scanner.scan(source);
        if (scan.errored()) {
            System.out.println("SCAN ERROR: " + scan.errorMessage());
            System.out.println();
            return;
        }

        List<Token> tokens = scan.tokens();
        System.out.println("tokens=" + tokens.size());

        // Steps 2 & 3: parse the tokens into an AST.
        try {
            Parser parser = new Parser(tokens, new ASTBuilder());
            ProgramNode root = parser.parseProgram();

            if (!parser.isExhausted()) {
                System.out.println("WARNING: " + tokens.get(parser.pos()).value()
                        + " was not consumed");
            }

            System.out.println("parsed OK");
            printTree(root, 0);
        } catch (ParseException ex) {
            System.out.println("PARSING ERROR: " + ex.getMessage());
        }

        System.out.println();
    }

    /**
     * Print an AST as an indented tree.
     *
     * @param node   the node to print
     * @param depth  current indentation depth (0 = root level)
     */
    static void printTree(SyntaxNode node, int depth) {
        String pad = "  ".repeat(depth);
        String detail = (node.getDetail() != null && !node.getDetail().isBlank())
                ? " (" + node.getDetail() + ")" : "";
        System.out.println(pad + node.getLabel() + detail);

        // Children are nested one level deeper.
        for (SyntaxNode child : node.getChildren()) {
            printTree(child, depth + 1);
        }

        // Statement siblings sit at the same depth as this node.
        SyntaxNode sibling = node.getSibling();
        while (sibling != null) {
            String sDetail = (sibling.getDetail() != null && !sibling.getDetail().isBlank())
                    ? " (" + sibling.getDetail() + ")" : "";
            System.out.println(pad + sibling.getLabel() + sDetail);
            for (SyntaxNode child : sibling.getChildren()) {
                printTree(child, depth + 1);
            }
            sibling = sibling.getSibling();
        }
    }
}
