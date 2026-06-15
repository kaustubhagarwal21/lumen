package lumen;

/**
 * Control-flow signal used to unwind the Java call stack back to the function
 * call boundary when a Lumen {@code return} executes. It's an exception only
 * for its stack-unwinding behaviour; the superclass constructor disables the
 * expensive stack-trace machinery since we never inspect it.
 */
class Return extends RuntimeException {
  final Object value;

  Return(Object value) {
    super(null, null, false, false);
    this.value = value;
  }
}
