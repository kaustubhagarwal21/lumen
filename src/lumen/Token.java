package lumen;

/** A single lexical token, with source position for error reporting. */
class Token {
  final TokenType type;
  final String lexeme;
  final Object literal;
  final int line;
  final int column; // 1-based column of the first character of the lexeme

  Token(TokenType type, String lexeme, Object literal, int line, int column) {
    this.type = type;
    this.lexeme = lexeme;
    this.literal = literal;
    this.line = line;
    this.column = column;
  }

  @Override
  public String toString() {
    return type + " " + lexeme + " " + literal;
  }
}
