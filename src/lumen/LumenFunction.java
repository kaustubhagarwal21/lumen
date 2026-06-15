package lumen;

import java.util.List;

/**
 * A user-defined function. It pairs the function's syntax (declaration) with
 * the environment it was defined in (closure) — capturing that environment is
 * exactly what makes closures work.
 */
class LumenFunction implements LumenCallable {
  private final Stmt.Function declaration;
  private final Environment closure;

  LumenFunction(Stmt.Function declaration, Environment closure) {
    this.declaration = declaration;
    this.closure = closure;
  }

  @Override
  public int arity() {
    return declaration.params.size();
  }

  @Override
  public Object call(Interpreter interpreter, List<Object> arguments) {
    // Each call gets a fresh scope chained off the closure.
    Environment environment = new Environment(closure);
    for (int i = 0; i < declaration.params.size(); i++) {
      environment.define(declaration.params.get(i).lexeme, arguments.get(i));
    }

    try {
      interpreter.executeBlock(declaration.body, environment);
    } catch (Return returnValue) {
      return returnValue.value;
    }
    return null; // functions with no explicit return yield nil
  }

  @Override
  public String toString() {
    return "<fn " + declaration.name.lexeme + ">";
  }
}
