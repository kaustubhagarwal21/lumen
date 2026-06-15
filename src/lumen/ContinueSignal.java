package lumen;

/**
 * Control-flow signal thrown by a {@code continue} statement. The enclosing loop
 * catches it, skips the rest of the body, runs the increment (for for-loops),
 * and proceeds to the next iteration.
 */
class ContinueSignal extends RuntimeException {
  ContinueSignal() {
    super(null, null, false, false);
  }
}
