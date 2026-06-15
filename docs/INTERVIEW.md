# Interview cheat-sheet — Lumen

This is the project's real value: it lets you answer a whole class of questions
from *experience* instead of theory. Read this until you can say each answer in
your own words without looking. If you can't yet explain something, open the file
it points to and trace the code.

---

## 30-second pitch

> "Lumen is a small scripting language I built in Java — it has variables,
> functions, closures, lists, and control flow. I implemented the whole front
> end by hand: a lexer that turns text into tokens, a recursive-descent parser
> that builds an AST, a resolver pass that figures out variable scoping, and a
> tree-walking interpreter that executes the AST. I also added things the
> reference design didn't have, like a list type, `break`/`continue`, native
> functions, and error messages with a caret pointing at the bad token."

---

## Q: Walk me through what happens when you run a program.

Four stages (point at the README pipeline diagram if you have it):

1. **Scanner** ([Scanner.java](../src/lumen/Scanner.java)) — reads characters,
   groups them into **tokens**. `"1 + 2"` → `[NUMBER 1] [PLUS] [NUMBER 2] [EOF]`.
2. **Parser** ([Parser.java](../src/lumen/Parser.java)) — consumes tokens and
   builds an **AST** by recursive descent. One method per grammar rule.
3. **Resolver** ([Resolver.java](../src/lumen/Resolver.java)) — one static pass
   over the tree that records, for each variable use, how many scopes up its
   declaration lives.
4. **Interpreter** ([Interpreter.java](../src/lumen/Interpreter.java)) — walks
   the AST and executes each node, producing values and side effects.

The first three stages are the front end of a normal compiler; the difference is
the back end — instead of generating code, I evaluate the tree directly.

## Q: How does operator precedence work in your parser? (the classic)

It's encoded in the **shape of the grammar**. Each precedence level is one
method that calls the next-tighter level:

```
expression → ... → equality → comparison → term(+ -) → factor(* / %) → unary → call → primary
```

`term()` handles `+`/`-` and calls `factor()` for its operands; `factor()`
handles `*`/`%`. Because `factor` is "deeper" in the call chain, `2 + 3 * 4`
naturally parses as `2 + (3 * 4)` — the tree shape *is* the precedence.

- **Left-associativity** (`1 - 2 - 3` = `(1-2)-3`) comes from a **loop** inside
  the method that folds operators to the left.
- **Right-associativity** (assignment `a = b = c`) comes from **recursion**
  instead of a loop.

## Q: Explain closures. How do they work in your implementation?

A closure is a function that remembers the environment it was *defined* in.

Trace `makeCounter` ([examples/closures.lum](../examples/closures.lum)):

```lumen
fun makeCounter() {
  var count = 0;
  fun increment() { count = count + 1; return count; }
  return increment;
}
var next = makeCounter();
next(); next();   // 1, 2
```

Key idea: a `LumenFunction` ([LumenFunction.java](../src/lumen/LumenFunction.java))
stores a reference to the `Environment` active when it was created (its
**closure**). When you call it, it makes a *new* environment chained off that
closure. So `increment` still sees the `count` from the `makeCounter` call that
produced it — and two counters have independent state because each call to
`makeCounter` created a separate environment.

Environments ([Environment.java](../src/lumen/Environment.java)) are just a
hash map of names → values plus a pointer to the enclosing environment — a
linked chain. Looking up a variable walks the chain outward.

## Q: What does the Resolver add? Why not just look variables up at runtime?

Two reasons:

1. **Correctness.** Without it, a variable lookup that walks the environment
   chain at runtime can bind to the *wrong* variable if the surrounding scope
   changed between when a closure was created and when it runs. The resolver
   computes the scope distance once, statically, so each variable use is pinned
   to exactly the binding that was lexically in scope. (This is the subtle bug
   that closures expose.)
2. **It catches static errors** before running: `return` outside a function,
   `break`/`continue` outside a loop, using a variable in its own initializer
   (`var a = a;`), and re-declaring a name in the same scope.

It's essentially a mini **semantic analysis** pass.

## Q: How are `return`, `break`, and `continue` implemented?

As **control-flow exceptions** ([Return.java](../src/lumen/Return.java),
[BreakSignal.java](../src/lumen/BreakSignal.java),
[ContinueSignal.java](../src/lumen/ContinueSignal.java)). When `return` executes
deep inside nested blocks/loops, throwing unwinds the Java stack straight back to
the function-call boundary, which catches it. `break`/`continue` are caught by
the enclosing loop. I disable the exceptions' stack-trace capture since I never
inspect it — it's purely a jump mechanism, not an error.

**Gotcha I handled:** for-loops are desugared into while-loops, but a naive
desugaring puts the increment inside the loop body — so `continue` would skip it
and the loop would never advance (infinite loop). I keep the increment on the
`While` node itself and run it after each iteration, *including* after a
`continue`. ([Parser.java](../src/lumen/Parser.java) `forStatement`,
[Interpreter.java](../src/lumen/Interpreter.java) `visitWhileStmt`.)

## Q: What design patterns did you use? (OOP angle)

- **Visitor pattern** — the AST node classes (`Expr`, `Stmt`) each `accept` a
  `Visitor<R>`. The resolver and interpreter are visitors. This lets me add new
  *operations* over the tree (resolve, evaluate) without editing every node
  class. Connects directly to the "composite + visitor" combo from OOP.
- **Interpreter pattern** — literally what the project is.
- Dispatch is via polymorphism (`accept` → the right `visitX` method), not big
  `instanceof` chains.

## Q: Why a tree-walking interpreter? What are the trade-offs?

- **Pro:** simplest design that's still a real implementation — easy to read,
  easy to extend, and the AST maps 1:1 to the language semantics.
- **Con:** slow. Re-walking the AST and doing virtual dispatch for every
  operation has overhead.
- **Next step:** compile the AST to **bytecode** and run it in a VM loop (Part II
  of Crafting Interpreters) — much faster. Other extensions: classes/inheritance,
  a garbage collector, a register-based VM.

## Q: How does dynamic typing work here? How do you handle type errors?

Values are Java `Object`s (`Double`, `String`, `Boolean`, `List`, `null` for
nil, `LumenCallable` for functions). Operators check types at runtime and throw
a `RuntimeError` with the offending token, e.g. adding a number and a string.
The token lets me print the exact line and a caret. (`checkNumberOperands`,
`stringify` in the interpreter.)

## Q: How did you test it? (no tutorial has this by default)

A self-written harness ([test/lumen/Tests.java](../test/lumen/Tests.java)) — 60
cases, no JUnit. Each runs a snippet through the *real* pipeline, captures stdout
and stderr, and asserts the output. It covers happy paths (precedence, closures,
lists, recursion) and error paths (undefined variables, type errors, division by
zero, parse errors, scoping errors). Exit code is non-zero on any failure, so it
works in CI.

---

## Things to be honest about (don't oversell)

- It's based on the architecture of *Crafting Interpreters*. Say so if asked —
  then pivot to what you added and how deeply you understand it.
- No bytecode VM, no GC of your own (you lean on the JVM), no classes/OOP in the
  language itself (yet). These are great "what would you do next" answers.

## If they ask "add feature X" live

You already have the muscle memory. The recipe for any new statement/expression:
1. Token(s) in `TokenType` + `Scanner`.
2. A node in `Expr`/`Stmt` (+ the visitor interface method).
3. Parse it in `Parser`.
4. Resolve sub-expressions in `Resolver` (+ any static checks).
5. Execute it in `Interpreter`.
6. A test in `Tests.java`.

That's exactly the 6-step path I followed to add `break`/`continue` — point to it.
