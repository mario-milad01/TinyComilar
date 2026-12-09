# TinyCompiler

A scanner and recursive-descent parser for the **TINY** language, with a Java
Swing desktop workbench for editing, scanning, parsing, and viewing syntax trees.

## Requirements

- JDK 21+
- Maven 3.10+ (optional; you can also compile with plain `javac`)

## Build

Using Maven:

```bash
mvn -B clean package
```

This produces `target/tiny-scanner-1.0.0.jar` (with a `Main-Class` manifest).

Or compile directly with `javac`:

```bash
mkdir -p build
javac -d build $(find src/main/java -name '*.java')
```

## Run

Launch the desktop application (no arguments):

```bash
java -jar target/tiny-scanner-1.0.0.jar
```

The workbench starts with a factorial example. Choose **TINY source** to edit or
open a `.tiny`/`.txt` program, then choose **Parse program** (or press `F5`). The
output tabs show the token list, a graphical syntax tree, and acceptance or
diagnostics. The diagram uses rectangular statement nodes, oval expression
nodes, solid sibling links, and dashed parent-to-child links; zoom controls and
scrollbars help with larger programs. Choose **Token list** to parse a text file or pasted lines in the
`value, TOKEN_TYPE` format, such as `x, IDENTIFIER`. **Scan** runs only the
scanner; **Export tokens…** writes the current token list to a file.

Run the command-line scanner by supplying a source file:

```bash
java -jar target/tiny-scanner-1.0.0.jar input.txt
```

Pass `-` to read source from stdin:

```bash
echo 'read x\nif x < 10 then write 12 end' | java -cp build com.tiny.scanner.TinyScannerApplication -
```

The scanner CLI continues to write `tiny_tokens.txt` in its working directory.

## Tests

Run the scanner test suite (JUnit 5 + AssertJ):

```bash
mvn -B test
```

Covers keywords, identifiers, numbers, operators, punctuation, `:=`, whitespace,
multiline input, identifier-vs-keyword boundaries, EOF, invalid-character error
handling, and the `ScannerService` success/error paths.

## Input

A multi-line TINY snippet. Supported tokens:

| Token            | Surface        |
|------------------|----------------|
| `IF` / `THEN` / `ELSE` / `END` / `REPEAT` / `UNTIL` / `READ` / `WRITE` | keywords |
| `IDENTIFIER`     | letters, e.g. `x`, `abc` |
| `NUMBER`         | digits, e.g. `12`, `289` |
| `COMMENT`        | `{ ... }` — the whole comment, braces included, is one token |
| `ASSIGN`         | `:=` |
| `SEMICOLON`      | `;` |
| `LESSTHAN`       | `<` |
| `EQUAL`          | `=` |
| `PLUS` / `MINUS` / `MULT` / `DIV` | `+` `-` `*` `/` |
| `OPENBRACKET` / `CLOSEDBRACKET` | `(` `)` |

## Output

The token list is printed and also written to `tiny_tokens.txt` in the format
from the project PDF (`value, tokentype`):

```
x , Identifier
:=, assign
4, number
```

## Error handling

If the input contains a character that is not the start of any known token, the
scanner emits a single `ERROR` token, prints the reason (which token and where),
and stops. The process exits with status `1`. The token list **and** the error
message are both written to `tiny_tokens.txt`.

An unterminated comment (`{` with no closing `}`) is also reported as an
`ERROR` token, since it cannot be closed.

Example — input `y # z`:

```
y, IDENTIFIER
#, ERROR

ERROR: Invalid token '#' at character position 5. It is not a recognized TINY token (identifier, number, keyword, or operator).
Execution stopped at character position 5
```

## Building a Windows `.exe`

The scanner is a plain Java program. Two ways to wrap it as a Windows executable.

### Option A — `jpackage` (recommended, no third-party tools)

`jpackage` ships with the JDK (JDK 17+). It bundles a JRE and produces a native
Windows installer or a single-file exe.

```bash
# 1. Build the jar
mvn -B clean package

# 2a. Single-file executable
jpackage --input-dir target \
         --name TinyScanner \
         --main-jar tiny-scanner-1.0.0.jar \
         --main-class com.tiny.scanner.TinyScannerApplication \
         --exe-file TinyScanner.exe

# 2b. Or an installer
jpackage --input-dir target \
         --name TinyScanner \
         --main-jar tiny-scanner-1.0.0.jar \
         --main-class com.tiny.scanner.TinyScannerApplication \
         --installer-type exe
```

Copy `tiny_tokens.txt` next to the exe; the program writes the token list there.

### Option B — launch4j (GUI / CLI wrapper)

1. Install launch4j (https://launch4j.github.io/).
2. Point it at `target/tiny-scanner-1.0.0.jar`, set the main class
   `com.tiny.scanner.TinyScannerApplication`, choose an output `.exe` name.
3. Generate — it wraps the jar in a launcher.

## Files

- `src/main/java/com/tiny/scanner/model/TokenType.java` — token types
- `src/main/java/com/tiny/scanner/model/Token.java` — token record
- `src/main/java/com/tiny/scanner/Lexer.java` — the `getToken()` scanner
- `src/main/java/com/tiny/scanner/ScannerService.java` — drives the lexer, writes output, handles errors
- `src/main/java/com/tiny/scanner/TinyScannerApplication.java` — CLI entry point
