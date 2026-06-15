package lumen;

/** Base class for built-in functions, carrying a display name and arity. */
abstract class NativeFn implements LumenCallable {
  private final String name;
  private final int arity;

  NativeFn(String name, int arity) {
    this.name = name;
    this.arity = arity;
  }

  @Override
  public int arity() {
    return arity;
  }

  @Override
  public String toString() {
    return "<native fn " + name + ">";
  }
}
