package lumen;

import java.util.List;

/** Anything that can be called: user-defined functions and native functions. */
interface LumenCallable {
  /** Number of parameters expected, or -1 for "don't check" (variadic natives). */
  int arity();

  Object call(Interpreter interpreter, List<Object> arguments);
}
