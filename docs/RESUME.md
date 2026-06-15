# Resume material for Lumen

Real numbers from this build (update if you keep extending it):

- ~2,300 lines of Java, 19 source files, **no parser generators / libraries** (pure JDK)
- 60-case test suite, all passing
- 8 example programs
- Stages: lexer, recursive-descent parser, static resolver, tree-walking evaluator
- Features: closures, first-class functions, lists, `break`/`continue`, ~20 native functions, caret error messages

---

## Primary bullet (use this one)

> **Lumen — Programming Language & Interpreter (Java)**
> Designed and built a dynamically-typed scripting language with a tree-walking
> interpreter from scratch (~2.3k LOC, no parser generators): hand-written lexer,
> recursive-descent parser, a static resolution pass for lexical scoping, and an
> AST evaluator supporting first-class functions and **closures**. Extended the
> core with a list type (indexing, negative indices, concatenation), `break`/`continue`,
> and a ~20-function native library, plus compiler-style error messages (line +
> caret). Verified with a **60-case test suite** covering parsing, scoping,
> closures, control flow, and runtime/compile-time errors.

## One-line version (tight resume)

> **Lumen — Interpreter for a custom scripting language (Java):** built a
> tree-walking interpreter from scratch — hand-written lexer, recursive-descent
> parser, lexical-scope resolver, and AST evaluator with closures, lists, and
> `break`/`continue`; ~2.3k LOC, 60 passing tests, zero external libraries.

## Two-bullet version (if the section allows detail)

> **Lumen — Programming Language & Interpreter (Java)** · *personal project*
> - Built the full front end by hand — lexer → recursive-descent parser → AST —
>   plus a static resolver that binds each variable to its lexical scope, giving
>   correct closure semantics; evaluated by an AST-walking interpreter.
> - Designed the language: first-class functions/closures, a list type with
>   indexing and Python-style negative indices, `break`/`continue`, a ~20-function
>   native standard library, and a REPL. Covered by a 60-case test suite.

---

## Where it goes

Replace or sit alongside your weakest current project (likely the Mental Health
EDA). It balances an ML-heavy profile with clear CS-fundamentals depth, which is
exactly what the portfolio was missing.

## Tips

- Put a GitHub link on it. A reviewer skimming the README + clean commit history
  is worth more than the bullet alone.
- Keep the numbers honest and current. If you add classes/inheritance later,
  bump the bullet and the test count.
- In the interview, never say "I followed a tutorial." Say "I built a tree-walking
  interpreter and added X and Y the reference didn't have" — then be ready to go
  deep (see `docs/INTERVIEW.md`).
