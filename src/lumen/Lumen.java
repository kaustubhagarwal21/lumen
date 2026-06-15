package lumen;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Program entry point and error-reporting hub.
 *
 * Run a file:   java lumen.Lumen path/to/script.lum
 * Start a REPL: java lumen.Lumen   (no arguments)
 *
 * The pipeline is: source text -> Scanner -> Parser -> Resolver -> Interpreter.
 */
public class Lumen {
  private static final Interpreter interpreter = new Interpreter();

  static boolean hadError = false;        // a compile-time (scan/parse/resolve) error
  static boolean hadRuntimeError = false; // an error while running

  // The source split into lines, so error messages can show the offending line.
  private static String[] sourceLines = new String[0];

  public static void main(String[] args) throws IOException {
    if (args.length > 1) {
      System.out.println("Usage: lumen [script.lum]");
      System.exit(64); // EX_USAGE
    } else if (args.length == 1) {
      runFile(args[0]);
    } else {
      runPrompt();
    }
  }

  private static void runFile(String path) throws IOException {
    byte[] bytes = Files.readAllBytes(Paths.get(path));
    run(new String(bytes, StandardCharsets.UTF_8), false);

    // Use the exit code to signal failure (handy for scripts/tests).
    if (hadError) System.exit(65);        // EX_DATAERR
    if (hadRuntimeError) System.exit(70); // EX_SOFTWARE
  }

  private static void runPrompt() throws IOException {
    BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
    interpreter.replMode = true;
    System.out.println("Lumen REPL — type statements, or expressions like  2 + 3");
    System.out.println("Press Ctrl+Z then Enter (Windows) or Ctrl+D (Unix) to exit.");
    for (;;) {
      System.out.print("> ");
      String line = reader.readLine();
      if (line == null) break;        // end of input
      if (line.trim().isEmpty()) continue;
      run(autoTerminate(line), true);
      hadError = false;               // one bad line shouldn't kill the session
    }
  }

  /** REPL nicety: let the user type "2 + 3" without a trailing semicolon. */
  private static String autoTerminate(String line) {
    String t = line.trim();
    if (t.endsWith(";") || t.endsWith("}") || t.endsWith("{")) return line;
    return line + ";";
  }

  /** The whole front-to-back pipeline for one chunk of source. */
  private static void run(String source, boolean repl) {
    run(source, repl, interpreter);
  }

  private static void run(String source, boolean repl, Interpreter interp) {
    sourceLines = source.split("\n", -1);

    Scanner scanner = new Scanner(source);
    List<Token> tokens = scanner.scanTokens();

    Parser parser = new Parser(tokens);
    List<Stmt> statements = parser.parse();
    if (hadError) return; // don't try to resolve a broken parse tree

    Resolver resolver = new Resolver(interp);
    resolver.resolve(statements);
    if (hadError) return; // don't run code with scoping errors

    interp.replMode = repl;
    interp.interpret(statements);
  }

  /** Entry point used by the test harness: fresh interpreter, reset error flags. */
  static void runForTest(String source) {
    hadError = false;
    hadRuntimeError = false;
    run(source, false, new Interpreter());
  }

  // =====================================================================
  // Error reporting
  // =====================================================================

  /** Scanner errors, which only know a line + column (no token yet). */
  static void error(int line, int column, String message) {
    report(line, column, "", message);
  }

  /** Parser/resolver errors, which know the exact token at fault. */
  static void error(Token token, String message) {
    if (token.type == TokenType.EOF) {
      report(token.line, token.column, " at end", message);
    } else {
      report(token.line, token.column, " at '" + token.lexeme + "'", message);
    }
  }

  static void runtimeError(RuntimeError error) {
    Token t = error.token;
    System.err.println("[line " + (t == null ? "?" : t.line) + "] Runtime error: " + error.getMessage());
    if (t != null) showSource(t.line, t.column);
    hadRuntimeError = true;
  }

  private static void report(int line, int column, String where, String message) {
    System.err.println("[line " + line + "] Error" + where + ": " + message);
    showSource(line, column);
    hadError = true;
  }

  /**
   * Print the offending source line with a caret underneath, e.g.
   *
   *     print (3 + ) * 2;
   *                ^
   */
  private static void showSource(int line, int column) {
    int idx = line - 1;
    if (idx < 0 || idx >= sourceLines.length) return;

    String src = sourceLines[idx].replace("\t", " "); // keep caret aligned
    System.err.println("    " + src);

    StringBuilder caret = new StringBuilder("    ");
    for (int i = 1; i < column; i++) caret.append(' ');
    caret.append('^');
    System.err.println(caret);
  }
}
