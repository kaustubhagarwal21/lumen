package lumen;

/**
 * Control-flow signal thrown by a {@code break} statement. Like {@link Return},
 * it's an exception only so it can unwind the Java stack — here, back to the
 * nearest enclosing loop, which catches it. Stack-trace machinery is disabled
 * because we never inspect it.
 */
class BreakSignal extends RuntimeException {
  BreakSignal() {
    super(null, null, false, false);
  }
}
