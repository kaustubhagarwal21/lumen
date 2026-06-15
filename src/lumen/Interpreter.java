package lumen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The tree-walking interpreter: the heart of the language.
 *
 * It implements two Visitors — one over expressions (which produce a value) and
 * one over statements (which produce a side effect). Running a program is just
 * walking the AST and doing what each node says.
 */
class Interpreter implements Expr.Visitor<Object>, Stmt.Visitor<Void> {
  /** The outermost scope, where native functions live. Never goes away. */
  final Environment globals = new Environment();

  /** The scope we're currently executing in. Swaps as we enter/leave blocks. */
  private Environment environment = globals;

  /** Resolver output: for each variable use, how many scopes up its binding is. */
  private final Map<Expr, Integer> locals = new HashMap<>();

  /** When true (the REPL), bare expression statements print their value. */
  boolean replMode = false;

  Interpreter() {
    Natives.install(globals);
  }

  void interpret(List<Stmt> statements) {
    try {
      for (Stmt statement : statements) {
        execute(statement);
      }
    } catch (RuntimeError error) {
      Lumen.runtimeError(error);
    }
  }

  // =====================================================================
  // Expressions — each returns the computed value.
  // =====================================================================

  @Override
  public Object visitLiteralExpr(Expr.Literal expr) {
    return expr.value;
  }

  @Override
  public Object visitGroupingExpr(Expr.Grouping expr) {
    return evaluate(expr.expression);
  }

  @Override
  public Object visitUnaryExpr(Expr.Unary expr) {
    Object right = evaluate(expr.right);
    switch (expr.operator.type) {
      case BANG:
        return !isTruthy(right);
      case MINUS:
        checkNumberOperand(expr.operator, right);
        return -(double) right;
      default:
        return null; // unreachable
    }
  }

  @Override
  @SuppressWarnings("unchecked")
  public Object visitBinaryExpr(Expr.Binary expr) {
    Object left = evaluate(expr.left);
    Object right = evaluate(expr.right);

    switch (expr.operator.type) {
      case GREATER:
        checkNumberOperands(expr.operator, left, right);
        return (double) left > (double) right;
      case GREATER_EQUAL:
        checkNumberOperands(expr.operator, left, right);
        return (double) left >= (double) right;
      case LESS:
        checkNumberOperands(expr.operator, left, right);
        return (double) left < (double) right;
      case LESS_EQUAL:
        checkNumberOperands(expr.operator, left, right);
        return (double) left <= (double) right;
      case BANG_EQUAL:
        return !isEqual(left, right);
      case EQUAL_EQUAL:
        return isEqual(left, right);

      case MINUS:
        checkNumberOperands(expr.operator, left, right);
        return (double) left - (double) right;
      case STAR:
        checkNumberOperands(expr.operator, left, right);
        return (double) left * (double) right;
      case SLASH:
        checkNumberOperands(expr.operator, left, right);
        if ((double) right == 0) throw new RuntimeError(expr.operator, "Division by zero.");
        return (double) left / (double) right;
      case PERCENT:
        checkNumberOperands(expr.operator, left, right);
        if ((double) right == 0) throw new RuntimeError(expr.operator, "Modulo by zero.");
        return (double) left % (double) right;

      case PLUS:
        // '+' is overloaded: numeric add, string concat, or list concat.
        if (left instanceof Double && right instanceof Double) {
          return (double) left + (double) right;
        }
        if (left instanceof String && right instanceof String) {
          return (String) left + (String) right;
        }
        if (left instanceof List && right instanceof List) {
          List<Object> result = new ArrayList<>((List<Object>) left);
          result.addAll((List<Object>) right);
          return result;
        }
        throw new RuntimeError(expr.operator,
            "Operands must be two numbers, two strings, or two lists.");

      default:
        return null; // unreachable
    }
  }

  @Override
  public Object visitLogicalExpr(Expr.Logical expr) {
    Object left = evaluate(expr.left);
    // Short-circuit: only evaluate the right side if we have to.
    if (expr.operator.type == TokenType.OR) {
      if (isTruthy(left)) return left;
    } else { // AND
      if (!isTruthy(left)) return left;
    }
    return evaluate(expr.right);
  }

  @Override
  public Object visitVariableExpr(Expr.Variable expr) {
    return lookUpVariable(expr.name, expr);
  }

  @Override
  public Object visitAssignExpr(Expr.Assign expr) {
    Object value = evaluate(expr.value);
    Integer distance = locals.get(expr);
    if (distance != null) {
      environment.assignAt(distance, expr.name, value);
    } else {
      globals.assign(expr.name, value);
    }
    return value; // assignment is an expression; it evaluates to the value
  }

  @Override
  public Object visitCallExpr(Expr.Call expr) {
    Object callee = evaluate(expr.callee);

    List<Object> arguments = new ArrayList<>();
    for (Expr argument : expr.arguments) {
      arguments.add(evaluate(argument));
    }

    if (!(callee instanceof LumenCallable)) {
      throw new RuntimeError(expr.paren, "Can only call functions.");
    }
    LumenCallable function = (LumenCallable) callee;

    if (function.arity() >= 0 && arguments.size() != function.arity()) {
      throw new RuntimeError(expr.paren,
          "Expected " + function.arity() + " argument(s) but got " + arguments.size() + ".");
    }

    try {
      return function.call(this, arguments);
    } catch (NativeError e) {
      // Give the native's complaint a source position to point at.
      throw new RuntimeError(expr.paren, e.getMessage());
    }
  }

  @Override
  public Object visitListExpr(Expr.ListLiteral expr) {
    List<Object> elements = new ArrayList<>();
    for (Expr element : expr.elements) {
      elements.add(evaluate(element));
    }
    return elements;
  }

  @Override
  public Object visitIndexExpr(Expr.Index expr) {
    Object target = evaluate(expr.object);
    Object index = evaluate(expr.index);

    if (target instanceof List) {
      List<?> list = (List<?>) target;
      return list.get(checkIndex(expr.bracket, index, list.size()));
    }
    if (target instanceof String) {
      String s = (String) target;
      return String.valueOf(s.charAt(checkIndex(expr.bracket, index, s.length())));
    }
    throw new RuntimeError(expr.bracket, "Only lists and strings can be indexed.");
  }

  @Override
  @SuppressWarnings("unchecked")
  public Object visitIndexSetExpr(Expr.IndexSet expr) {
    Object target = evaluate(expr.object);
    if (!(target instanceof List)) {
      throw new RuntimeError(expr.bracket, "Can only assign to elements of a list.");
    }
    List<Object> list = (List<Object>) target;
    Object index = evaluate(expr.index);
    Object value = evaluate(expr.value);
    list.set(checkIndex(expr.bracket, index, list.size()), value);
    return value;
  }

  // =====================================================================
  // Statements — each performs a side effect, returns nothing (Void).
  // =====================================================================

  @Override
  public Void visitExpressionStmt(Stmt.Expression stmt) {
    Object value = evaluate(stmt.expression);
    if (replMode && value != null) {
      System.out.println(stringify(value));
    }
    return null;
  }

  @Override
  public Void visitPrintStmt(Stmt.Print stmt) {
    Object value = evaluate(stmt.expression);
    System.out.println(stringify(value));
    return null;
  }

  @Override
  public Void visitVarStmt(Stmt.Var stmt) {
    Object value = null;
    if (stmt.initializer != null) {
      value = evaluate(stmt.initializer);
    }
    environment.define(stmt.name.lexeme, value);
    return null;
  }

  @Override
  public Void visitBlockStmt(Stmt.Block stmt) {
    executeBlock(stmt.statements, new Environment(environment));
    return null;
  }

  @Override
  public Void visitIfStmt(Stmt.If stmt) {
    if (isTruthy(evaluate(stmt.condition))) {
      execute(stmt.thenBranch);
    } else if (stmt.elseBranch != null) {
      execute(stmt.elseBranch);
    }
    return null;
  }

  @Override
  public Void visitWhileStmt(Stmt.While stmt) {
    while (isTruthy(evaluate(stmt.condition))) {
      try {
        execute(stmt.body);
      } catch (BreakSignal b) {
        break;                 // exit the loop entirely
      } catch (ContinueSignal c) {
        // skip the rest of the body; fall through to the increment below
      }
      // For for-loops, the increment runs every iteration — even after continue.
      if (stmt.increment != null) evaluate(stmt.increment);
    }
    return null;
  }

  @Override
  public Void visitBreakStmt(Stmt.Break stmt) {
    throw new BreakSignal();
  }

  @Override
  public Void visitContinueStmt(Stmt.Continue stmt) {
    throw new ContinueSignal();
  }

  @Override
  public Void visitFunctionStmt(Stmt.Function stmt) {
    // Capture the current environment as the closure.
    LumenFunction function = new LumenFunction(stmt, environment);
    environment.define(stmt.name.lexeme, function);
    return null;
  }

  @Override
  public Void visitReturnStmt(Stmt.Return stmt) {
    Object value = null;
    if (stmt.value != null) value = evaluate(stmt.value);
    // Unwind the Java stack back to the function call (see Return.java).
    throw new Return(value);
  }

  // =====================================================================
  // Helpers
  // =====================================================================

  /** Run a list of statements in a given scope, restoring the old scope after. */
  void executeBlock(List<Stmt> statements, Environment environment) {
    Environment previous = this.environment;
    try {
      this.environment = environment;
      for (Stmt statement : statements) {
        execute(statement);
      }
    } finally {
      this.environment = previous;
    }
  }

  /** Called by the Resolver: record how far up a variable's binding lives. */
  void resolve(Expr expr, int depth) {
    locals.put(expr, depth);
  }

  private Object lookUpVariable(Token name, Expr expr) {
    Integer distance = locals.get(expr);
    if (distance != null) {
      return environment.getAt(distance, name.lexeme);
    }
    return globals.get(name); // unresolved -> must be global (or undefined)
  }

  private void execute(Stmt stmt) {
    stmt.accept(this);
  }

  private Object evaluate(Expr expr) {
    return expr.accept(this);
  }

  /** Validate and normalize an index (supports Python-style negatives). */
  private int checkIndex(Token where, Object index, int size) {
    if (!(index instanceof Double)) {
      throw new RuntimeError(where, "Index must be a number.");
    }
    double d = (double) index;
    if (d != Math.floor(d) || Double.isInfinite(d)) {
      throw new RuntimeError(where, "Index must be a whole number.");
    }
    int i = (int) d;
    if (i < 0) i += size; // -1 means last element
    if (i < 0 || i >= size) {
      throw new RuntimeError(where, "Index " + (int) d + " out of bounds for length " + size + ".");
    }
    return i;
  }

  /** Lumen truthiness: only nil and false are falsey; everything else is truthy. */
  private boolean isTruthy(Object object) {
    if (object == null) return false;
    if (object instanceof Boolean) return (boolean) object;
    return true;
  }

  private boolean isEqual(Object a, Object b) {
    if (a == null && b == null) return true;
    if (a == null) return false;
    return a.equals(b);
  }

  private void checkNumberOperand(Token operator, Object operand) {
    if (operand instanceof Double) return;
    throw new RuntimeError(operator, "Operand must be a number.");
  }

  private void checkNumberOperands(Token operator, Object left, Object right) {
    if (left instanceof Double && right instanceof Double) return;
    throw new RuntimeError(operator, "Operands must be numbers.");
  }

  /** Convert a runtime value into the text we show the user. */
  static String stringify(Object object) {
    if (object == null) return "nil";

    if (object instanceof Double) {
      String text = object.toString();
      if (text.endsWith(".0")) {
        text = text.substring(0, text.length() - 2); // 3.0 -> 3
      }
      return text;
    }

    if (object instanceof List) {
      List<?> list = (List<?>) object;
      StringBuilder sb = new StringBuilder("[");
      for (int i = 0; i < list.size(); i++) {
        if (i > 0) sb.append(", ");
        sb.append(stringifyElement(list.get(i)));
      }
      return sb.append("]").toString();
    }

    return object.toString();
  }

  /** Inside a list we quote strings so [1, "a"] is unambiguous. */
  private static String stringifyElement(Object object) {
    if (object instanceof String) return "\"" + object + "\"";
    return stringify(object);
  }
}
