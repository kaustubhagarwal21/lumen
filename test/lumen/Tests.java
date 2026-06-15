package lumen;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

/**
 * A small, self-contained test harness — no JUnit needed.
 *
 * Each case runs a snippet of Lumen source through the real pipeline
 * ({@link Lumen#runForTest}) while capturing everything it prints (both normal
 * output and error messages), then checks that output.
 *
 *   expect(name, source, output)        -> output must match exactly
 *   expectContains(name, source, text)  -> output must contain text (for errors)
 *
 * Run with:  java -cp out lumen.Tests
 * Exits non-zero if any test fails.
 */
public class Tests {
  private static int passed = 0;
  private static int failed = 0;

  public static void main(String[] args) {
    // ---- expressions & operator precedence ----
    expect("grouping then precedence", "print (3 + 4) * 2 - 1;", "13");
    expect("multiply binds tighter than add", "print 3 + 4 * 2;", "11");
    expect("unary minus", "print -5 + 3;", "-2");
    expect("nested grouping", "print 2 * (3 + (4 - 1));", "12");
    expect("modulo", "print 17 % 5;", "2");
    expect("real division", "print 10 / 4;", "2.5");
    expect("comparison", "print 3 <= 3;", "true");
    expect("equality", "print 1 == 1;", "true");
    expect("inequality", "print 1 != 2;", "true");
    expect("logical not", "print !false;", "true");
    expect("string concatenation", "print \"foo\" + \"bar\";", "foobar");
    expect("nil is falsey", "print !nil;", "true");

    // ---- logical short-circuit ----
    expect("or returns first truthy", "print false or \"yes\";", "yes");
    expect("and returns operand", "print true and 5;", "5");

    // ---- variables & scope ----
    expect("declare and read", "var a = 10; print a;", "10");
    expect("reassign", "var a = 1; a = 2; print a;", "2");
    expect("block shadows then restores",
        "var a = \"global\"; { var a = \"local\"; print a; } print a;",
        "local\nglobal");

    // ---- control flow ----
    expect("if/else true branch", "if (true) print \"yes\"; else print \"no\";", "yes");
    expect("if/else false branch", "if (false) print \"yes\"; else print \"no\";", "no");
    expect("while counts up", "var i = 0; while (i < 3) { print i; i = i + 1; }", "0\n1\n2");
    expect("for counts up", "for (var i = 0; i < 3; i = i + 1) print i;", "0\n1\n2");
    expect("break exits loop",
        "for (var i = 0; i < 10; i = i + 1) { if (i == 3) break; print i; }", "0\n1\n2");
    expect("continue skips (and for-increment still runs)",
        "for (var i = 0; i < 5; i = i + 1) { if (i % 2 == 0) continue; print i; }", "1\n3");
    expect("break in while",
        "var i = 0; while (true) { if (i == 2) break; print i; i = i + 1; }", "0\n1");
    expect("break only exits the inner loop",
        "for (var i = 0; i < 2; i = i + 1) {"
            + "  for (var j = 0; j < 5; j = j + 1) { if (j == 1) break; print str(i) + \",\" + str(j); }"
            + "}",
        "0,0\n1,0");

    // ---- functions, recursion, closures ----
    expect("function returns value", "fun add(a, b) { return a + b; } print add(3, 4);", "7");
    expect("recursion (fibonacci)",
        "fun fib(n) { if (n < 2) return n; return fib(n - 1) + fib(n - 2); } print fib(10);",
        "55");
    expect("closure keeps private state",
        "fun makeCounter() { var c = 0; fun inc() { c = c + 1; return c; } return inc; }"
            + " var next = makeCounter(); print next(); print next(); print next();",
        "1\n2\n3");
    expect("closure captures lexical binding",
        "var x = \"global\";"
            + " fun outer() { var x = \"outer\"; fun inner() { print x; } inner(); }"
            + " outer();",
        "outer");

    // ---- lists (a make-it-yours extension) ----
    expect("list literal prints", "print [1, 2, 3];", "[1, 2, 3]");
    expect("index read", "var l = [10, 20, 30]; print l[1];", "20");
    expect("index write", "var l = [1, 2, 3]; l[0] = 99; print l;", "[99, 2, 3]");
    expect("negative index", "var l = [1, 2, 3]; print l[-1];", "3");
    expect("list concatenation", "print [1, 2] + [3, 4];", "[1, 2, 3, 4]");
    expect("nested indexing", "print [[1, 2], [3, 4]][1][0];", "3");
    expect("string indexing", "print \"hello\"[1];", "e");

    // ---- native functions ----
    expect("len of list", "print len([1, 2, 3, 4]);", "4");
    expect("len of string", "print len(\"hello\");", "5");
    expect("append mutates", "var l = [1]; append(l, 2); print l;", "[1, 2]");
    expect("pop returns and shrinks", "var l = [1, 2, 3]; print pop(l); print l;", "3\n[1, 2]");
    expect("type of values",
        "print type([1]); print type(\"x\"); print type(1); print type(nil);",
        "list\nstring\nnumber\nnil");
    expect("sqrt", "print sqrt(16);", "4");
    expect("str", "print str(42) + \"!\";", "42!");
    expect("num parses string", "print num(\"3.14\");", "3.14");
    expect("upper", "print upper(\"hi\");", "HI");

    // ---- a real algorithm written in Lumen: bubble sort ----
    expect("bubble sort in Lumen",
        "fun sort(a) {"
            + "  for (var i = 0; i < len(a); i = i + 1) {"
            + "    for (var j = 0; j < len(a) - 1 - i; j = j + 1) {"
            + "      if (a[j] > a[j + 1]) { var t = a[j]; a[j] = a[j + 1]; a[j + 1] = t; }"
            + "    }"
            + "  }"
            + "  return a;"
            + "}"
            + "print sort([5, 2, 8, 1, 9, 3]);",
        "[1, 2, 3, 5, 8, 9]");

    // ---- runtime errors ----
    expectContains("undefined variable", "print x;", "Undefined variable 'x'.");
    expectContains("add number and string", "print 1 + \"a\";", "Operands must be");
    expectContains("compare non-numbers", "print 1 < \"a\";", "Operands must be numbers.");
    expectContains("division by zero", "print 1 / 0;", "Division by zero.");
    expectContains("index out of bounds", "print [1, 2][5];", "out of bounds");
    expectContains("call a non-function", "var x = 3; x();", "Can only call functions.");
    expectContains("wrong argument count", "fun f(a) { return a; } f(1, 2);", "Expected 1 argument");

    // ---- compile-time errors (scan / parse / resolve) ----
    expectContains("missing semicolon", "print 1", "Expect ';'");
    expectContains("unterminated string", "print \"abc;", "Unterminated string.");
    expectContains("invalid assignment target", "1 + 2 = 3;", "Invalid assignment target.");
    expectContains("return outside function", "return 1;", "Can't return from top-level code.");
    expectContains("break outside loop", "break;", "Can't use 'break' outside a loop.");
    expectContains("continue outside loop", "continue;", "Can't use 'continue' outside a loop.");
    expectContains("self-reference in initializer",
        "{ var a = a; }", "Can't read local variable in its own initializer.");

    System.out.println();
    System.out.println(passed + " passed, " + failed + " failed");
    if (failed > 0) System.exit(1);
  }

  // ---- harness internals ----

  private static void expect(String name, String source, String expected) {
    String got = capture(source).trim();
    if (got.equals(expected.trim())) {
      pass(name);
    } else {
      fail(name, "expected: " + show(expected.trim()) + "\n        got:      " + show(got));
    }
  }

  private static void expectContains(String name, String source, String needle) {
    String got = capture(source).trim();
    if (got.contains(needle)) {
      pass(name);
    } else {
      fail(name, "expected to contain: " + show(needle) + "\n        got:                 " + show(got));
    }
  }

  private static void pass(String name) {
    passed++;
    System.out.println("PASS  " + name);
  }

  private static void fail(String name, String detail) {
    failed++;
    System.out.println("FAIL  " + name);
    System.out.println("        " + detail);
  }

  private static String show(String s) {
    return s.replace("\n", "\\n");
  }

  /** Run a snippet, capturing both stdout and stderr into one string. */
  private static String capture(String source) {
    PrintStream oldOut = System.out;
    PrintStream oldErr = System.err;
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    PrintStream stream = new PrintStream(buffer);
    System.setOut(stream);
    System.setErr(stream);
    try {
      Lumen.runForTest(source);
    } catch (Throwable t) {
      stream.println("UNCAUGHT " + t);
    } finally {
      System.out.flush();
      System.err.flush();
      System.setOut(oldOut);
      System.setErr(oldErr);
    }
    // Normalize Windows CRLF so comparisons are platform-independent.
    return buffer.toString().replace("\r\n", "\n");
  }
}
