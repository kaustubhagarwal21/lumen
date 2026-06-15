package lumen;

import java.util.List;

/** Statement AST nodes. */
abstract class Stmt {
  interface Visitor<R> {
    R visitBlockStmt(Block stmt);
    R visitExpressionStmt(Expression stmt);
    R visitFunctionStmt(Function stmt);
    R visitIfStmt(If stmt);
    R visitPrintStmt(Print stmt);
    R visitReturnStmt(Return stmt);
    R visitVarStmt(Var stmt);
    R visitWhileStmt(While stmt);
    R visitBreakStmt(Break stmt);
    R visitContinueStmt(Continue stmt);
  }

  abstract <R> R accept(Visitor<R> visitor);

  /** { ... } */
  static class Block extends Stmt {
    final List<Stmt> statements;
    Block(List<Stmt> statements) { this.statements = statements; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitBlockStmt(this); }
  }

  /** expression ; */
  static class Expression extends Stmt {
    final Expr expression;
    Expression(Expr expression) { this.expression = expression; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitExpressionStmt(this); }
  }

  /** fun name(params) { body } */
  static class Function extends Stmt {
    final Token name;
    final List<Token> params;
    final List<Stmt> body;
    Function(Token name, List<Token> params, List<Stmt> body) {
      this.name = name; this.params = params; this.body = body;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitFunctionStmt(this); }
  }

  /** if (condition) thenBranch else elseBranch */
  static class If extends Stmt {
    final Expr condition;
    final Stmt thenBranch;
    final Stmt elseBranch;
    If(Expr condition, Stmt thenBranch, Stmt elseBranch) {
      this.condition = condition; this.thenBranch = thenBranch; this.elseBranch = elseBranch;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitIfStmt(this); }
  }

  /** print expression ; */
  static class Print extends Stmt {
    final Expr expression;
    Print(Expr expression) { this.expression = expression; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitPrintStmt(this); }
  }

  /** return value ; */
  static class Return extends Stmt {
    final Token keyword;
    final Expr value;
    Return(Token keyword, Expr value) { this.keyword = keyword; this.value = value; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitReturnStmt(this); }
  }

  /** var name = initializer ; */
  static class Var extends Stmt {
    final Token name;
    final Expr initializer;
    Var(Token name, Expr initializer) { this.name = name; this.initializer = initializer; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitVarStmt(this); }
  }

  /**
   * while (condition) body.
   * {@code increment} is non-null only for for-loops: it runs after every
   * iteration (including after a {@code continue}), which is why we keep it on
   * the loop instead of appending it to the body.
   */
  static class While extends Stmt {
    final Expr condition;
    final Stmt body;
    final Expr increment;
    While(Expr condition, Stmt body, Expr increment) {
      this.condition = condition; this.body = body; this.increment = increment;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitWhileStmt(this); }
  }

  /** break ; */
  static class Break extends Stmt {
    final Token keyword;
    Break(Token keyword) { this.keyword = keyword; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitBreakStmt(this); }
  }

  /** continue ; */
  static class Continue extends Stmt {
    final Token keyword;
    Continue(Token keyword) { this.keyword = keyword; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitContinueStmt(this); }
  }
}
