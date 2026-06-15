package lumen;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

/**
 * Built-in functions written in Java and pre-loaded into the global scope, so
 * every Lumen program can call them. These are the language's "standard library"
 * primitives — things that can't be written in Lumen itself (clock, I/O) plus a
 * few conveniences (math, string, list helpers).
 *
 * Each native is an anonymous subclass of {@link NativeFn}. Bad arguments are
 * reported by throwing {@link NativeError}, which the interpreter turns into a
 * proper runtime error with a source position.
 */
class Natives {
  static void install(Environment globals) {
    // --- core ---

    globals.define("clock", new NativeFn("clock", 0) {
      public Object call(Interpreter i, List<Object> args) {
        return (double) System.currentTimeMillis() / 1000.0;
      }
    });

    globals.define("len", new NativeFn("len", 1) {
      public Object call(Interpreter i, List<Object> args) {
        Object x = args.get(0);
        if (x instanceof String) return (double) ((String) x).length();
        if (x instanceof List) return (double) ((List<?>) x).size();
        throw new NativeError("len() expects a string or a list.");
      }
    });

    globals.define("str", new NativeFn("str", 1) {
      public Object call(Interpreter i, List<Object> args) {
        return Interpreter.stringify(args.get(0));
      }
    });

    globals.define("num", new NativeFn("num", 1) {
      public Object call(Interpreter i, List<Object> args) {
        Object x = args.get(0);
        if (x instanceof Double) return x;
        if (x instanceof String) {
          try {
            return Double.parseDouble(((String) x).trim());
          } catch (NumberFormatException e) {
            throw new NativeError("num() cannot convert \"" + x + "\" to a number.");
          }
        }
        throw new NativeError("num() expects a string or a number.");
      }
    });

    globals.define("type", new NativeFn("type", 1) {
      public Object call(Interpreter i, List<Object> args) {
        Object x = args.get(0);
        if (x == null) return "nil";
        if (x instanceof Double) return "number";
        if (x instanceof String) return "string";
        if (x instanceof Boolean) return "boolean";
        if (x instanceof List) return "list";
        if (x instanceof LumenCallable) return "function";
        return "unknown";
      }
    });

    globals.define("input", new NativeFn("input", 1) {
      public Object call(Interpreter i, List<Object> args) {
        System.out.print(Interpreter.stringify(args.get(0)));
        try {
          BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
          String line = reader.readLine();
          return line == null ? "" : line;
        } catch (IOException e) {
          throw new NativeError("input() failed to read from standard input.");
        }
      }
    });

    // --- list mutation ---

    globals.define("append", new NativeFn("append", 2) {
      @SuppressWarnings("unchecked")
      public Object call(Interpreter i, List<Object> args) {
        if (!(args.get(0) instanceof List)) {
          throw new NativeError("append() expects a list as its first argument.");
        }
        ((List<Object>) args.get(0)).add(args.get(1));
        return args.get(0);
      }
    });

    globals.define("pop", new NativeFn("pop", 1) {
      @SuppressWarnings("unchecked")
      public Object call(Interpreter i, List<Object> args) {
        if (!(args.get(0) instanceof List)) {
          throw new NativeError("pop() expects a list.");
        }
        List<Object> list = (List<Object>) args.get(0);
        if (list.isEmpty()) throw new NativeError("pop() from an empty list.");
        return list.remove(list.size() - 1);
      }
    });

    installMath(globals);
    installString(globals);
  }

  // --- math helpers ---

  private static void installMath(Environment g) {
    g.define("sqrt",  new NativeFn("sqrt", 1)  { public Object call(Interpreter i, List<Object> a) { return Math.sqrt(num(a, 0, "sqrt")); }});
    g.define("floor", new NativeFn("floor", 1) { public Object call(Interpreter i, List<Object> a) { return Math.floor(num(a, 0, "floor")); }});
    g.define("ceil",  new NativeFn("ceil", 1)  { public Object call(Interpreter i, List<Object> a) { return Math.ceil(num(a, 0, "ceil")); }});
    g.define("round", new NativeFn("round", 1) { public Object call(Interpreter i, List<Object> a) { return (double) Math.round(num(a, 0, "round")); }});
    g.define("abs",   new NativeFn("abs", 1)   { public Object call(Interpreter i, List<Object> a) { return Math.abs(num(a, 0, "abs")); }});
    g.define("pow",   new NativeFn("pow", 2)   { public Object call(Interpreter i, List<Object> a) { return Math.pow(num(a, 0, "pow"), num(a, 1, "pow")); }});
    g.define("min",   new NativeFn("min", 2)   { public Object call(Interpreter i, List<Object> a) { return Math.min(num(a, 0, "min"), num(a, 1, "min")); }});
    g.define("max",   new NativeFn("max", 2)   { public Object call(Interpreter i, List<Object> a) { return Math.max(num(a, 0, "max"), num(a, 1, "max")); }});
  }

  // --- string helpers ---

  private static void installString(Environment g) {
    g.define("upper", new NativeFn("upper", 1) { public Object call(Interpreter i, List<Object> a) { return str(a, 0, "upper").toUpperCase(); }});
    g.define("lower", new NativeFn("lower", 1) { public Object call(Interpreter i, List<Object> a) { return str(a, 0, "lower").toLowerCase(); }});

    g.define("substr", new NativeFn("substr", 3) {
      public Object call(Interpreter i, List<Object> a) {
        String s = str(a, 0, "substr");
        int start = (int) num(a, 1, "substr");
        int end = (int) num(a, 2, "substr");
        if (start < 0 || end > s.length() || start > end) {
          throw new NativeError("substr() indices out of range.");
        }
        return s.substring(start, end);
      }
    });

    g.define("ord", new NativeFn("ord", 1) {
      public Object call(Interpreter i, List<Object> a) {
        String s = str(a, 0, "ord");
        if (s.length() != 1) throw new NativeError("ord() expects a single-character string.");
        return (double) s.charAt(0);
      }
    });

    g.define("chr", new NativeFn("chr", 1) {
      public Object call(Interpreter i, List<Object> a) {
        return String.valueOf((char) (int) num(a, 0, "chr"));
      }
    });
  }

  // --- tiny argument-checking helpers shared by the natives above ---

  private static double num(List<Object> args, int index, String fn) {
    if (!(args.get(index) instanceof Double)) {
      throw new NativeError(fn + "() expects number argument(s).");
    }
    return (double) args.get(index);
  }

  private static String str(List<Object> args, int index, String fn) {
    if (!(args.get(index) instanceof String)) {
      throw new NativeError(fn + "() expects a string argument.");
    }
    return (String) args.get(index);
  }
}
