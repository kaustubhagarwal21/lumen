package lumen;

import java.util.List;

/**
 * Expression AST nodes. Each node accepts a {@link Visitor}, which is how the
 * resolver and interpreter walk the tree (the Visitor pattern).
 */
abstract class Expr {
  interface Visitor<R> {
    R visitAssignExpr(Assign expr);
    R visitBinaryExpr(Binary expr);
    R visitCallExpr(Call expr);
    R visitGroupingExpr(Grouping expr);
    R visitLiteralExpr(Literal expr);
    R visitLogicalExpr(Logical expr);
    R visitUnaryExpr(Unary expr);
    R visitVariableExpr(Variable expr);
    R visitListExpr(ListLiteral expr);
    R visitIndexExpr(Index expr);
    R visitIndexSetExpr(IndexSet expr);
  }

  abstract <R> R accept(Visitor<R> visitor);

  /** name = value */
  static class Assign extends Expr {
    final Token name;
    final Expr value;
    Assign(Token name, Expr value) { this.name = name; this.value = value; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitAssignExpr(this); }
  }

  /** left <op> right (arithmetic, comparison, equality) */
  static class Binary extends Expr {
    final Expr left;
    final Token operator;
    final Expr right;
    Binary(Expr left, Token operator, Expr right) {
      this.left = left; this.operator = operator; this.right = right;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitBinaryExpr(this); }
  }

  /** callee(arguments) */
  static class Call extends Expr {
    final Expr callee;
    final Token paren; // closing ')', used for error positions
    final List<Expr> arguments;
    Call(Expr callee, Token paren, List<Expr> arguments) {
      this.callee = callee; this.paren = paren; this.arguments = arguments;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitCallExpr(this); }
  }

  /** ( expression ) */
  static class Grouping extends Expr {
    final Expr expression;
    Grouping(Expr expression) { this.expression = expression; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitGroupingExpr(this); }
  }

  /** number / string / boolean / nil literal */
  static class Literal extends Expr {
    final Object value;
    Literal(Object value) { this.value = value; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitLiteralExpr(this); }
  }

  /** left (and|or) right — short-circuiting */
  static class Logical extends Expr {
    final Expr left;
    final Token operator;
    final Expr right;
    Logical(Expr left, Token operator, Expr right) {
      this.left = left; this.operator = operator; this.right = right;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitLogicalExpr(this); }
  }

  /** <op> right (! or unary -) */
  static class Unary extends Expr {
    final Token operator;
    final Expr right;
    Unary(Token operator, Expr right) { this.operator = operator; this.right = right; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitUnaryExpr(this); }
  }

  /** a bare identifier read */
  static class Variable extends Expr {
    final Token name;
    Variable(Token name) { this.name = name; }
    <R> R accept(Visitor<R> visitor) { return visitor.visitVariableExpr(this); }
  }

  /** [ e1, e2, ... ] */
  static class ListLiteral extends Expr {
    final Token bracket;
    final List<Expr> elements;
    ListLiteral(Token bracket, List<Expr> elements) {
      this.bracket = bracket; this.elements = elements;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitListExpr(this); }
  }

  /** object[index] (read) */
  static class Index extends Expr {
    final Expr object;
    final Token bracket;
    final Expr index;
    Index(Expr object, Token bracket, Expr index) {
      this.object = object; this.bracket = bracket; this.index = index;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitIndexExpr(this); }
  }

  /** object[index] = value (write) */
  static class IndexSet extends Expr {
    final Expr object;
    final Token bracket;
    final Expr index;
    final Expr value;
    IndexSet(Expr object, Token bracket, Expr index, Expr value) {
      this.object = object; this.bracket = bracket; this.index = index; this.value = value;
    }
    <R> R accept(Visitor<R> visitor) { return visitor.visitIndexSetExpr(this); }
  }
}
