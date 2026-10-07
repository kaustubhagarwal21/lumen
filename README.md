# Lumen

A small, dynamically-typed scripting language with a **tree-walking interpreter
written from scratch in Java** — hand-written lexer, recursive-descent parser,
a static resolver for lexical scoping, and an AST-walking evaluator with
first-class functions and closures.

```lumen
fun makeCounter() {
  var count = 0;
  fun increment() { count = count + 1; return count; }
  return increment;        // a closure: it remembers `count`
}

var next = makeCounter();
print next();   // 1
print next();   // 2
```

It's based on the architecture of *Crafting Interpreters* by Robert Nystrom, but
the language (Lumen), its built-ins, lists, error reporting, and the test suite
are the parts I built on top.

---

## Quick start

You need a JDK (17+). Check with `javac -version`.

**Windows (cmd):**
```bat
build.bat                  :: compile everything into out\
run.bat examples\tour.lum  :: run a script
repl.bat                   :: start the interactive REPL
test.bat                   :: run the test suite
```

**macOS / Linux / Git Bash:**
```sh
./build.sh
./run.sh examples/tour.lum
```

**Or just call `java` directly:**
```sh
javac -d out src/lumen/*.java
java -cp out lumen.Lumen examples/tour.lum   # run a file
java -cp out lumen.Lumen                       # REPL
```

---

## How it works (the pipeline)

Source text flows through four stages. This mirrors the front end of a real
compiler — the difference is the back end: instead of emitting machine code or
bytecode, we *walk the syntax tree and execute it directly*.

```
 source text
     │
     ▼
 ┌─────────┐   characters → tokens
 │ Scanner │   "1 + 2"  →  [NUMBER 1] [PLUS] [NUMBER 2]
 └─────────┘
     │  List<Token>
     ▼
 ┌─────────┐   tokens → AST (recursive descent)
 │ Parser  │   builds a tree:  (+ 1 2)
 └─────────┘
     │  List<Stmt>
     ▼
 ┌──────────┐  one static pass over the tree
 │ Resolver │  binds every variable use to a scope distance
 └──────────┘
     │  (annotations stored in the Interpreter)
     ▼
 ┌─────────────┐  walks the tree, produces values / effects
 │ Interpreter │
 └─────────────┘
```

### File map

| File | Role | Compiler-theory name |
|------|------|----------------------|
| `Scanner.java` | text → tokens | lexical analysis / lexer |
| `Token.java`, `TokenType.java` | the token vocabulary | — |
| `Expr.java`, `Stmt.java` | the AST node types (Visitor pattern) | abstract syntax tree |
| `Parser.java` | tokens → AST | recursive-descent parsing |
| `Resolver.java` | binds names to scopes; static checks | semantic analysis |
| `Environment.java` | a scope: names → values, chained | symbol table / activation record |
| `Interpreter.java` | evaluates the AST | tree-walking evaluation |
| `LumenFunction.java`, `LumenCallable.java` | callable values + closures | — |
| `Natives.java` | built-in functions (the std-lib primitives) | — |
| `Lumen.java` | entry point, REPL, error reporting | driver |

If you've done Compiler Design: `Expr`/`Stmt` are the AST, the `Visitor<R>`
interface is the classic way to add operations (resolving, evaluating) over a
node hierarchy without touching the node classes, and `Parser.java` is a
textbook **predictive recursive-descent** parser.

---

## The part everyone gets stuck on: precedence in the parser

The grammar encodes operator precedence and associativity *in its shape*. Each
precedence level is one method that calls the next-tighter level, so lower
precedence sits higher in the call chain:

```
expression → assignment → or → and → equality → comparison
           → term (+ -) → factor (* / %) → unary → call → primary
```

`term()` handles `+`/`-`, and to get its operands it calls `factor()`, which
handles `*`/`%`. Because `factor` is "deeper," `2 + 3 * 4` parses as
`2 + (3 * 4)` for free — the tree shape *is* the precedence.

Left-associativity (`1 - 2 - 3` = `(1 - 2) - 3`) comes from looping:

```java
private Expr term() {
  Expr expr = factor();
  while (match(MINUS, PLUS)) {          // loop, folding to the left
    Token op = previous();
    Expr right = factor();
    expr = new Expr.Binary(expr, op, right);
  }
  return expr;
}
```

Right-associativity (assignment: `a = b = c`) comes from recursion instead of a
loop — see `assignment()`.

---

## Language tour

```lumen
// Comments: // line, and /* nested /* block */ */ comments.

// Values: numbers (doubles), strings, booleans, nil, lists, functions.
var n = 42;
var s = "hi";
var ok = true;
var nothing = nil;

// Operators: + - * / %, == != < <= > >=, and / or / !.
// '+' also concatenates strings and lists.
print "a" + "b";        // ab
print [1, 2] + [3];     // [1, 2, 3]

// Control flow.
if (n > 10) print "big"; else print "small";
while (n > 40) { n = n - 1; }
for (var i = 0; i < 3; i = i + 1) print i;
for (var i = 0; i < 5; i = i + 1) { if (i == 3) break; if (i == 1) continue; print i; }

// Functions are first-class: pass them around, return them, nest them.
fun apply(f, x) { return f(x); }
fun square(x) { return x * x; }
print apply(square, 5);   // 25

// Lists with indexing (negative indices allowed) and in-place assignment.
var xs = [10, 20, 30];
print xs[-1];   // 30
xs[0] = 99;
```

### Built-in functions

| Function | Description |
|---|---|
| `clock()` | seconds since the epoch (for timing) |
| `print` *(statement)* | print a value and a newline |
| `len(x)` | length of a string or list |
| `str(x)` / `num(x)` | convert to string / parse to number |
| `type(x)` | `"number"`, `"string"`, `"boolean"`, `"nil"`, `"list"`, `"function"` |
| `input(prompt)` | read a line from stdin |
| `append(list, x)` / `pop(list)` | grow / shrink a list |
| `sqrt`, `floor`, `ceil`, `round`, `abs`, `pow`, `min`, `max` | math |
| `upper`, `lower`, `substr`, `ord`, `chr` | strings |

### Grammar (EBNF)

```ebnf
program     → declaration* EOF ;
declaration → funDecl | varDecl | statement ;
funDecl     → "fun" IDENTIFIER "(" parameters? ")" block ;
varDecl     → "var" IDENTIFIER ( "=" expression )? ";" ;
statement   → exprStmt | forStmt | ifStmt | printStmt | returnStmt | whileStmt
            | breakStmt | continueStmt | block ;
breakStmt   → "break" ";" ;
continueStmt→ "continue" ";" ;
block       → "{" declaration* "}" ;
expression  → assignment ;
assignment  → ( call "[" expression "]" | IDENTIFIER ) "=" assignment | logic_or ;
logic_or    → logic_and ( "or" logic_and )* ;
logic_and   → equality ( "and" equality )* ;
equality    → comparison ( ( "!=" | "==" ) comparison )* ;
comparison  → term ( ( ">" | ">=" | "<" | "<=" ) term )* ;
term        → factor ( ( "-" | "+" ) factor )* ;
factor      → unary ( ( "/" | "*" | "%" ) unary )* ;
unary       → ( "!" | "-" ) unary | call ;
call        → primary ( "(" arguments? ")" | "[" expression "]" )* ;
primary     → NUMBER | STRING | "true" | "false" | "nil"
            | "(" expression ")" | IDENTIFIER | "[" arguments? "]" ;
```

---

## What I added on top of the textbook Lox

- **A list type** with literals `[1, 2, 3]`, indexing (`xs[i]`), in-place
  assignment (`xs[i] = v`), **negative indices** (`xs[-1]`), and `+` concatenation.
- **A standard-library of native functions** (`len`, `str`, `num`, `type`,
  math, string helpers, `append`/`pop`, `input`).
- **Friendly error messages** with a line number and a caret pointing at the
  exact token:
  ```
  [line 1] Error at ')': Expect expression.
      print (3 + ) * 2;
                 ^
  ```
- **Nested block comments**, string escape sequences (`\n`, `\t`, `\"`, …),
  and a **modulo** operator.
- **`break` and `continue`** with a subtlety handled correctly: in a for-loop,
  `continue` still runs the increment (so it doesn't infinite-loop), and the
  resolver rejects `break`/`continue` used outside a loop.
- **REPL expression echo**: the book's REPL runs statements; Lumen's also
  prints the value of a bare expression (`> 2 + 3` → `5`).
- **A 60-case test suite** (`Tests.java`) covering parsing, scoping, closures,
  lists, control flow, native functions, and both runtime and compile-time errors.

---

## Tests

`test/lumen/Tests.java` runs each snippet through the real pipeline, captures
its output, and checks it — no external test framework.

```bat
test.bat
```
```
PASS  grouping then precedence
...
60 passed, 0 failed
```

---

## Why a tree-walker (and what's next)

A tree-walking interpreter is the simplest design that's still a *real* language
implementation: it's easy to read and reason about. The trade-off is speed —
re-walking the AST for every operation is slower than compiling to bytecode.

The natural next step is a **bytecode virtual machine** (Part II of *Crafting
Interpreters*): compile the AST to a flat instruction stream and execute it in a
loop, which is dramatically faster. Classes/inheritance and a garbage collector
are other natural extensions.

---

## More docs

- [docs/INTERVIEW.md](docs/INTERVIEW.md) — the questions this project lets you
  answer, with crisp answers (closures, precedence, the resolver, trade-offs).
- [docs/RESUME.md](docs/RESUME.md) — ready-to-paste résumé bullets.

## License

Free to use for learning. The architecture follows *Crafting Interpreters*
(craftinginterpreters.com); the language design, extensions, and tests here are
my own.
