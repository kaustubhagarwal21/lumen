package lumen;

/** An error raised while executing a program (carries the token to blame). */
class RuntimeError extends RuntimeException {
  final Token token;

  RuntimeError(Token token, String message) {
    super(message);
    this.token = token;
  }
}
