package lumen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static lumen.TokenType.*;

/**
 * The lexer: turns raw source text into a flat list of {@link Token}s.
 * Hand-written single-pass scanner with one character of lookahead.
 */
class Scanner {
  private final String source;
  private final List<Token> tokens = new ArrayList<>();

  private int start = 0;     // index of the first char of the lexeme being scanned
  private int current = 0;   // index of the char currently being considered
  private int line = 1;      // 1-based current line
  private int lineStart = 0; // index where the current line began (for columns)

  private static final Map<String, TokenType> keywords = new HashMap<>();
  static {
    keywords.put("and", AND);
    keywords.put("break", BREAK);
    keywords.put("continue", CONTINUE);
    keywords.put("else", ELSE);
    keywords.put("false", FALSE);
    keywords.put("for", FOR);
    keywords.put("fun", FUN);
    keywords.put("if", IF);
    keywords.put("nil", NIL);
    keywords.put("or", OR);
    keywords.put("print", PRINT);
    keywords.put("return", RETURN);
    keywords.put("true", TRUE);
    keywords.put("var", VAR);
    keywords.put("while", WHILE);
  }

  Scanner(String source) {
    this.source = source;
  }

  List<Token> scanTokens() {
    while (!isAtEnd()) {
      start = current;
      scanToken();
    }
    tokens.add(new Token(EOF, "", null, line, current - lineStart + 1));
    return tokens;
  }

  private void scanToken() {
    char c = advance();
    switch (c) {
      case '(': addToken(LEFT_PAREN); break;
      case ')': addToken(RIGHT_PAREN); break;
      case '{': addToken(LEFT_BRACE); break;
      case '}': addToken(RIGHT_BRACE); break;
      case '[': addToken(LEFT_BRACKET); break;
      case ']': addToken(RIGHT_BRACKET); break;
      case ',': addToken(COMMA); break;
      case '.': addToken(DOT); break;
      case '-': addToken(MINUS); break;
      case '+': addToken(PLUS); break;
      case ';': addToken(SEMICOLON); break;
      case '*': addToken(STAR); break;
      case '%': addToken(PERCENT); break;
      case '!': addToken(match('=') ? BANG_EQUAL : BANG); break;
      case '=': addToken(match('=') ? EQUAL_EQUAL : EQUAL); break;
      case '<': addToken(match('=') ? LESS_EQUAL : LESS); break;
      case '>': addToken(match('=') ? GREATER_EQUAL : GREATER); break;
      case '/':
        if (match('/')) {
          // line comment: consume to end of line
          while (peek() != '\n' && !isAtEnd()) advance();
        } else if (match('*')) {
          blockComment();
        } else {
          addToken(SLASH);
        }
        break;
      case ' ':
      case '\r':
      case '\t':
        break; // ignore whitespace
      case '\n':
        line++;
        lineStart = current;
        break;
      case '"': string(); break;
      default:
        if (isDigit(c)) {
          number();
        } else if (isAlpha(c)) {
          identifier();
        } else {
          Lumen.error(line, columnOf(start), "Unexpected character '" + c + "'.");
        }
        break;
    }
  }

  private void identifier() {
    while (isAlphaNumeric(peek())) advance();
    String text = source.substring(start, current);
    TokenType type = keywords.getOrDefault(text, IDENTIFIER);
    addToken(type);
  }

  private void number() {
    while (isDigit(peek())) advance();
    // fractional part
    if (peek() == '.' && isDigit(peekNext())) {
      advance(); // consume '.'
      while (isDigit(peek())) advance();
    }
    addToken(NUMBER, Double.parseDouble(source.substring(start, current)));
  }

  private void string() {
    StringBuilder value = new StringBuilder();
    while (peek() != '"' && !isAtEnd()) {
      char c = peek();
      if (c == '\n') {
        line++;
        advance();
        value.append('\n');
        lineStart = current;
        continue;
      }
      if (c == '\\') {
        advance(); // consume backslash
        if (isAtEnd()) break;
        char e = advance();
        switch (e) {
          case 'n': value.append('\n'); break;
          case 't': value.append('\t'); break;
          case 'r': value.append('\r'); break;
          case '"': value.append('"'); break;
          case '\\': value.append('\\'); break;
          default:
            Lumen.error(line, columnOf(current - 2), "Unknown escape sequence '\\" + e + "'.");
        }
        continue;
      }
      value.append(advance());
    }

    if (isAtEnd()) {
      Lumen.error(line, columnOf(start), "Unterminated string.");
      return;
    }
    advance(); // closing quote
    addToken(STRING, value.toString());
  }

  /** Supports nested block comments: /* ... /* ... *\/ ... *\/ */
  private void blockComment() {
    int depth = 1;
    while (depth > 0 && !isAtEnd()) {
      if (peek() == '/' && peekNext() == '*') {
        advance(); advance(); depth++;
      } else if (peek() == '*' && peekNext() == '/') {
        advance(); advance(); depth--;
      } else {
        if (peek() == '\n') { line++; lineStart = current + 1; }
        advance();
      }
    }
    if (depth > 0) Lumen.error(line, columnOf(start), "Unterminated block comment.");
  }

  // ---- low-level helpers ----

  private boolean match(char expected) {
    if (isAtEnd() || source.charAt(current) != expected) return false;
    current++;
    return true;
  }

  private char peek() {
    if (isAtEnd()) return '\0';
    return source.charAt(current);
  }

  private char peekNext() {
    if (current + 1 >= source.length()) return '\0';
    return source.charAt(current + 1);
  }

  private char advance() {
    return source.charAt(current++);
  }

  private void addToken(TokenType type) {
    addToken(type, null);
  }

  private void addToken(TokenType type, Object literal) {
    String text = source.substring(start, current);
    tokens.add(new Token(type, text, literal, line, columnOf(start)));
  }

  private int columnOf(int index) {
    return index - lineStart + 1;
  }

  private boolean isDigit(char c) { return c >= '0' && c <= '9'; }

  private boolean isAlpha(char c) {
    return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
  }

  private boolean isAlphaNumeric(char c) { return isAlpha(c) || isDigit(c); }

  private boolean isAtEnd() { return current >= source.length(); }
}
