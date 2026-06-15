package lumen;

/**
 * Thrown by built-in (native) functions when given bad arguments. The
 * interpreter catches it at the call site and re-wraps it as a
 * {@link RuntimeError} carrying the call's source position.
 */
class NativeError extends RuntimeException {
  NativeError(String message) {
    super(message);
  }
}
