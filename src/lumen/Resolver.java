package lumen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

/**
 * A static-analysis pass that runs between parsing and interpreting. For every
 * variable reference it figures out exactly how many scopes "up" the variable
 * lives, and hands that distance to the interpreter. This is what gives the
 * language correct lexical scoping (closures capture the binding that was in
 * scope when the closure was created, not whatever happens to be live later).
 *
 * It also catches a few static errors: returning outside a function, reading a
 * variable in its own initializer, and re-declaring a name in the same scope.
 */
class Resolver implements Expr.Visitor<Void>, Stmt.Visitor<Void> {
  private final Interpreter interpreter;
  private final Stack<Map<String, Boolean>> scopes = new Stack<>();
  private FunctionType currentFunction = FunctionType.NONE;
  private int loopDepth = 0; // how many loops we're currently nested inside

  private enum FunctionType { NONE, FUNCTION }

  Resolver(Interpreter interpreter) {
    this.interpreter = interpreter;
  }

  void resolve(List<Stmt> statements) {
    for (Stmt statement : statements) {
      resolve(statement);
    }
  }

  private void resolve(Stmt stmt) { stmt.accept(this); }
  private void resolve(Expr expr) { expr.accept(this); }

  private void beginScope() { scopes.push(new HashMap<>()); }
  private void endScope() { scopes.pop(); }

  private void declare(Token name) {
    if (scopes.isEmpty()) return;
    Map<String, Boolean> scope = scopes.peek();
    if (scope.containsKey(name.lexeme)) {
      Lumen.error(name, "Already a variable named '" + name.lexeme + "' in this scope.");
    }
    scope.put(name.lexeme, false); // declared but not yet ready
  }

  private void define(Token name) {
    if (scopes.isEmpty()) return;
    scopes.peek().put(name.lexeme, true); // now safe to reference
  }

  private void resolveLocal(Expr expr, Token name) {
    for (int i = scopes.size() - 1; i >= 0; i--) {
      if (scopes.get(i).containsKey(name.lexeme)) {
        interpreter.resolve(expr, scopes.size() - 1 - i);
        return;
      }
    }
    // not found in any local scope -> assume it's global
  }

  private void resolveFunction(Stmt.Function function, FunctionType type) {
    FunctionType enclosingFunction = currentFunction;
    currentFunction = type;
    // A loop outside the function does not enclose code inside it, so 'break'
    // inside a function body (with no loop of its own) is an error.
    int enclosingLoopDepth = loopDepth;
    loopDepth = 0;

    beginScope();
    for (Token param : function.params) {
      declare(param);
      define(param);
    }
    resolve(function.body);
    endScope();

    currentFunction = enclosingFunction;
    loopDepth = enclosingLoopDepth;
  }

  // ---- statements ----

  @Override public Void visitBlockStmt(Stmt.Block stmt) {
    beginScope();
    resolve(stmt.statements);
    endScope();
    return null;
  }

  @Override public Void visitVarStmt(Stmt.Var stmt) {
    declare(stmt.name);
    if (stmt.initializer != null) {
      resolve(stmt.initializer);
    }
    define(stmt.name);
    return null;
  }

  @Override public Void visitFunctionStmt(Stmt.Function stmt) {
    declare(stmt.name);
    define(stmt.name); // define eagerly so the function can recurse
    resolveFunction(stmt, FunctionType.FUNCTION);
    return null;
  }

  @Override public Void visitExpressionStmt(Stmt.Expression stmt) {
    resolve(stmt.expression);
    return null;
  }

  @Override public Void visitIfStmt(Stmt.If stmt) {
    resolve(stmt.condition);
    resolve(stmt.thenBranch);
    if (stmt.elseBranch != null) resolve(stmt.elseBranch);
    return null;
  }

  @Override public Void visitPrintStmt(Stmt.Print stmt) {
    resolve(stmt.expression);
    return null;
  }

  @Override public Void visitReturnStmt(Stmt.Return stmt) {
    if (currentFunction == FunctionType.NONE) {
      Lumen.error(stmt.keyword, "Can't return from top-level code.");
    }
    if (stmt.value != null) {
      resolve(stmt.value);
    }
    return null;
  }

  @Override public Void visitWhileStmt(Stmt.While stmt) {
    resolve(stmt.condition);
    if (stmt.increment != null) resolve(stmt.increment);
    loopDepth++;
    resolve(stmt.body);
    loopDepth--;
    return null;
  }

  @Override public Void visitBreakStmt(Stmt.Break stmt) {
    if (loopDepth == 0) {
      Lumen.error(stmt.keyword, "Can't use 'break' outside a loop.");
    }
    return null;
  }

  @Override public Void visitContinueStmt(Stmt.Continue stmt) {
    if (loopDepth == 0) {
      Lumen.error(stmt.keyword, "Can't use 'continue' outside a loop.");
    }
    return null;
  }

  // ---- expressions ----

  @Override public Void visitVariableExpr(Expr.Variable expr) {
    if (!scopes.isEmpty() && scopes.peek().get(expr.name.lexeme) == Boolean.FALSE) {
      Lumen.error(expr.name, "Can't read local variable in its own initializer.");
    }
    resolveLocal(expr, expr.name);
    return null;
  }

  @Override public Void visitAssignExpr(Expr.Assign expr) {
    resolve(expr.value);
    resolveLocal(expr, expr.name);
    return null;
  }

  @Override public Void visitBinaryExpr(Expr.Binary expr) {
    resolve(expr.left);
    resolve(expr.right);
    return null;
  }

  @Override public Void visitCallExpr(Expr.Call expr) {
    resolve(expr.callee);
    for (Expr argument : expr.arguments) {
      resolve(argument);
    }
    return null;
  }

  @Override public Void visitGroupingExpr(Expr.Grouping expr) {
    resolve(expr.expression);
    return null;
  }

  @Override public Void visitLiteralExpr(Expr.Literal expr) {
    return null;
  }

  @Override public Void visitLogicalExpr(Expr.Logical expr) {
    resolve(expr.left);
    resolve(expr.right);
    return null;
  }

  @Override public Void visitUnaryExpr(Expr.Unary expr) {
    resolve(expr.right);
    return null;
  }

  @Override public Void visitListExpr(Expr.ListLiteral expr) {
    for (Expr element : expr.elements) {
      resolve(element);
    }
    return null;
  }

  @Override public Void visitIndexExpr(Expr.Index expr) {
    resolve(expr.object);
    resolve(expr.index);
    return null;
  }

  @Override public Void visitIndexSetExpr(Expr.IndexSet expr) {
    resolve(expr.object);
    resolve(expr.index);
    resolve(expr.value);
    return null;
  }
}
