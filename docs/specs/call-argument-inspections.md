# Call Argument Inspections

Behavioral specification for validating Crystal method call arguments against `def` signatures.

## Scope

Unqualified overload lookups use `GlobalSearchScope.allScope(project)` so that
indexed synthetic-library definitions participate. Require visibility and callable
ownership then filter this candidate universe; project scope alone would omit
stdlib overloads even when the selected program requires them.

`CrystalArgumentCountInspection` validates calls to methods declared with `def`. It reports missing required arguments, excess arguments, and unknown named arguments when the call can be resolved to one or more exact method definitions.

The same resolution, overload, and diagnostic rules apply to every supported call syntax:

```crystal
process()
process value
process
Processor.process(value)
Processor.process value
Processor.process
processor.process(value)
processor.process value
processor.process
```

Parenthesized, bare-argument, and argumentless calls differ only in how their arguments are extracted from PSI. Syntax must not change receiver resolution, hierarchy lookup, overload applicability, constructor precedence, or suppression.

`CrystalTypeCheckInspection` matches named arguments against the parameter's call-site name. Constructor instance-variable assignment shorthand such as `initialize(@age : Int32)` derives that name by removing `@`, so `Boo.new age: value` must validate `value` against `Int32` exactly like `initialize(age : Int32)`. This shorthand is distinct from Crystal's separate `external internal` parameter-name syntax.

FFI functions declared with `lib fun` are outside the current inspection scope because they require separate declaration indexing and call resolution.

## Signature-Only Requirement Model

Whether an argument is required is determined exclusively from the method signature. Assignments, nil checks, fallback expressions, type annotations, and all other statements inside the method body have no effect on caller requirements.

```crystal
def add(x, y)
  y ||= 0
  x + y
end

add 5 # Missing required argument: y
```

The body assignment does not make `y` optional. The signature must declare the default:

```crystal
def add(x, y = 0)
  x + y
end
```

## Parameter Classification

| Signature syntax | Classification | Valid argumentless call |
|------------------|----------------|-------------------------|
| `x` | Required | No |
| `x : Int32` | Required | No |
| `x : String?` | Required | No |
| `x = default_value` | Optional | Yes |
| `x : Type = default_value` | Optional | Yes |
| `x : Type? = nil` | Optional | Yes |
| `*args` | Optional variadic | Yes |
| `**options` | Optional variadic | Yes |

A type annotation never changes arity. In particular, a nilable parameter still requires an explicit argument unless the signature assigns a default:

```crystal
def greet(name : String?)
end

greet        # Missing required argument: name
greet nil    # Valid
greet "Ada"  # Valid
```

An explicit default value is the only way to make a regular parameter optional:

```crystal
def greet(name : String? = nil)
end

greet # Valid
```

Splat and double-splat parameters accept zero arguments themselves. They do not make other regular parameters optional:

```crystal
def log(level, *messages)
end

log # Missing required argument: level

def configure(mode, **options)
end

configure # Missing required argument: mode
```

Combined signatures retain the same classification rules:

```crystal
def configure(nilable : String?, optional = 1, *rest,
              named_required, named_optional = 2, **options)
end

configure # Missing required arguments: nilable, named_required
```

Block parameters are excluded from argument-count calculation. Block-presence validation is a separate concern.

## Parameter Ordering

Required positional parameters precede optional positional parameters. Parameters after a named-only separator or positional splat are named-only. A named-only parameter without a default remains required and must be reported when an argumentless call omits it:

```crystal
def build(required, optional = 10, *rest, named_required, named_optional = 0)
end

build # Missing required arguments: required, named_required
```

Positional arguments never satisfy a named-only parameter. The inspection tracks the bare `*`
separator and `*splat` boundary, so `def configure(*, named : Int32)` rejects `configure(1)`
with `Missing required argument(s): 'named'` while `configure(named: 1)` is valid, and
`def configure(*rest, named : Int32)` likewise requires `named:` by name.

`CrystalParameterOrderInspection` reports the invalid signature itself: a required positional
parameter declared after an optional positional parameter (`def foo(a = 1, b)`) is flagged with
`Required parameter must have a default value`, matching the compiler. Named-only parameters
after a bare `*` or a splat stay valid (`def foo(*a, b)`, `def foo(*, b)`), as do optional
parameters before a block or double splat.

## Argument Ordering

Once a named argument appears, Crystal accepts only further named arguments, block passes,
and `do` blocks: `f(a: 1, 2)` fails with `expected named argument, not 2`, as do splats
(`*`), double splats (`**`), `out` arguments, and heredoc markers after a named argument.
`CrystalArgumentOrderInspection` flags the offending argument with the compiler's message
and `GENERIC_ERROR`, in both parenthesized and bare lists. Spaced-colon type shapes
(`x : Type`) never open the named phase (`f(x : Int32, 2)` is valid), and macro-controlled
tails stop reporting because their expansion is unknown.

## Bracket Calls

Tight brackets after an expression form `CrystalBracketCallAccess` (`Foo[]`, `Foo[1]`,
`obj[0]`), never an array literal. `CrystalArgumentCountInspection` checks arity against
the `def []` targets resolved through `CrystalBracketCallResolver`: `Foo[]` against
`def self.[](x)` reports `Missing required argument(s): 'x'`, `Foo[1, 2]` reports the
excess form. `CrystalTypeCheckInspection` checks the bracket arguments against the same
targets through the shared overload machinery (`Foo["a"]` against `def self.[](x : Int)`
reports the mismatch form); zero-argument calls have nothing to compare and return early.
Constant roots resolve in static mode, value receivers through type inference in instance
mode. Macro-backed (`Int64[]`), unknown, and ambiguous receivers resolve
to nothing and stay suppressed; index reads and the Number `[]` macro typing path are
preserved by flattening the wrapper back to its token sequence before matching.

## Lib Fun Calls

FFI calls (`LibC.exit(1)`) resolve through `CrystalLibFunIndex` to their
`CrystalFunDefinition` declarations (stub v21 carries the declaration name and the
qualified library owner; only the Crystal declaration name is indexed, never an
external symbol alias or macro-spliced name). `CrystalDotCallTargetResolver` returns a
`LibFunctions` result only for exact qualified library identities inside the effective
require closure; candidates group by signature shape and absent or ambiguous targets
stay suppressed. Navigation returns the same targets through `CrystalDotCallReference`,
and a resolved `LibFunctions` result heals the `Cannot find` diagnostic.

All `lib fun` parameters are required (the compiler rejects defaults and splats), so
the count check needs no optional states: named, unnamed, and variadic parameters
count positionally, unknown named keys report `Unknown named argument 'z'`, and a
trailing `...` absorbs the rest unchecked. Unnamed type-only parameters (`Int32`,
`Char*`, including `|`-continuations and proc fragments) count explicitly — their PSI
shape (`CrystalTypePath` leaves, parenthesized fragments) differs from ordinary
`CrystalParameter` elements. Parentheseless declarations (`fun getch = GetChar`) carry
no checkable shape and suppress the call, while empty parentheses (`fun nop()`)
enforce zero arity; splat, block, and macro-spliced parameters suppress the signature.

The type check applies the shared compatibility rules plus FFI-only implicit
conversions: `String` converts to a C-char pointer (pointee `UInt8`, directly or
through a require-visible alias such as `alias Char = UInt8`), and `nil` is a valid
null pointer for any pointee. A lib-local alias shadows global same-name aliases
(lexical scope); lib bodies use the unstubbed `type_alias_lib` shape, so the owner
library of the resolved `fun` is consulted before the global alias index. A `String`
argument to any other pointer spelling is a definite mismatch even though the shared
rules treat the `Char*` spelling as unknown — otherwise a missing char alias would
pass silently.

## Chained calls

A DOT call whose receiver is itself a completed DOT call
(`env.status(:not_found).json(...)`) resolves the preceding call through the same
exact resolver and uses its annotated return type as the receiver evidence for the
outer call. No chain-specific fallback exists in the inspections: once the receiver
type is exact, the outer call flows through the ordinary method pool, arity, type,
navigation, and `Cannot find` paths.

The preceding call must be applicable and unambiguous:

- It resolves to exact methods (never name-only), or to a zero-argument typed
  plain accessor with one exact non-nil return type. Other accessor shapes,
  constructors, lib-fun, and unresolved predecessors stay suppressed.
- Its arguments satisfy at least one overload by arity (the shared
  `evaluateOverload` shapes; splat, double-splat, and macro-spliced arguments
  make the shape unknowable). When no overload applies, the outer call stays
  silent and the inner call reports its own diagnostic at its own site.
- Every applicable overload carries the same annotated return type. Absent
  annotations are never inferred from bodies, and union or nilable returns stay
  suppressed like any other union receiver.
- The return resolves to one exact type identity; nesting deeper than four
  preceding calls stays suppressed to bound hierarchy lookups.

Argument types of the inner call do not participate in overload selection: a
type-mismatched inner argument is the inner call's own diagnostic and does not
invalidate the return-type evidence, while arity ambiguity among applicable
overloads suppresses rather than guesses.

## Call Discovery And Ownership

Argumentless calls without parentheses do not contain an argument-list PSI element:

- A direct call such as `greet` is represented as `CrystalVariableReference`.
- A receiver call such as `Greeter.greet` contains `CrystalDotCallAccess` with neither `CrystalCallArgs` nor `CrystalBareArgumentList`.

The inspection must visit these PSI forms directly and evaluate them with an empty argument list. It must not change the grammar or reinterpret variable PSI globally. Each syntactic call site is inspected exactly once:

- A `CrystalVariableReference` is eligible when it is not already the method name of an explicit call and is not a receiver or namespace segment. Ownership checks skip both whitespace and explicit newline tokens so multiline DOT chains remain receiver calls. An eligible reference may be nested as an operand, assignment value, return value, or argument because Crystal permits argumentless method calls in expression positions.
- A `CrystalDotCallAccess` owns an argumentless DOT-call only when both `callArgs` and `bareArgumentList` are absent.
- Parenthesized and bare-argument calls remain owned by their call-expression or argument-list visitor paths. Their nested `CrystalDotCallAccess` and method-name leaves must not create duplicate diagnostics.
- The split `call_args COMMA bare_argument_list` shape (`restrict (X), context`) keeps the post-comma tail outside `call_args`; arity and type checks must read it via `trailingBareArguments`, or a present argument is reported missing and a mistyped one goes unchecked.

Direct variable references are checked only when a local-only resolver does not identify a regular parameter, block parameter, or preceding local assignment and dedicated StubIndex queries do not identify a type declaration or same-named macro. Parameter shadowing uses every directly declared identifier in a destructured parameter and uses only the internal declaration name when an external call-site name is present. The inspection never invokes general reference resolution or `CrystalMethodIndex` for this path. This preserves local/declaration shadowing and prevents a same-named indexed method from producing a false positive. Other declaration kinds and full Crystal call-precedence modeling remain outside this focused change.

After local-shadow filtering, direct calls query only `CrystalTopLevelMethodIndex`. Instance methods and class methods enclosed by unrelated types are never candidates for an unqualified argumentless call. All same-named top-level overloads are evaluated. The lookup must use StubIndex and must not scan project files. Unsupported inherited or otherwise inexact unqualified resolution remains tracked in `TODO.md`.

## DOT-Call Receiver Resolution

Every DOT-call must resolve its receiver to one distinct, exact type identity before method candidates are considered. Resolution uses only these sources:

- A constant, qualified constant, or absolute constant receiver resolved by lexical namespace rules. Explicit qualified and absolute receivers retain their written identity; a simple constant must intersect type-index results with its enclosing lexical namespace prefixes, including the global prefix, to produce one distinct qualified identity.
- The nearest preceding assignment to a local variable in the current lexical scope, provided that assignment resolves to one exact type. A later assignment is irrelevant. A nearer reassignment replaces all older receiver information at that call site; if the nearer assignment cannot resolve exactly, the call is suppressed instead of falling back to an older assignment.
- A method or block parameter with one exact type restriction.
- An instance variable with an exact declared type, including a typed instance-variable parameter, either on the enclosing type or deterministically inherited from its complete instance hierarchy (included modules and superclasses without unordered cross-file reopenings).
- An instance variable whose relevant assignments across the enclosing type (and complete instance hierarchy when no explicit declaration constrains it) consistently infer the same exact type.
- A class variable (`@@var`) whose declarations and plain `=` assignments inside the immediate enclosing type are macro-free and agree on one exact non-union, non-nilable type.

Relevant instance-variable assignments exclude nested type declarations and macro-controlled regions. When a type has an incomplete hierarchy (unresolved superclass/include, macro-controlled edges, or cross-file reopenings) and no local explicit declaration, inherited evidence is suppressed rather than guessed. Every relevant assignment must resolve to the same exact type; an unknown, ambiguous, union, nilable, or conflicting assignment suppresses resolution rather than selecting a type by proximity or source order. Similarly, class-variable resolution suppresses compound writes, conflicting or unknown writes, union/nilable annotations, macro-controlled writes, and nested-type leakage.

Transparent parentheses do not change receiver identity. A grouped receiver is transparent only when it contains one expression whose complete structure is a local/instance-variable access or a constant path composed of an optional leading `::`, one constant root, and namespace accesses. The resolver preserves the full written qualified or absolute path through nested grouping. Assignment, comma, conditional, union, nilable, or other composite expressions are not transparent and remain suppressed. Call-valued receivers resolve only through the chained-call rule below; every other call shape stays suppressed.

Constant receivers search class methods. Inferred value receivers search instance methods. Top-level methods, instance methods on unrelated types, and class methods on unrelated types never enter the candidate set. Resolution and hierarchy lookup use StubIndex-backed declarations across project and synthetic-library scopes and must not scan project files or fall back to a method name alone.

The receiver's exact type and its ancestors form one hierarchy lookup. All exact same-named overloads from that hierarchy form the candidate set and are evaluated independently. An unrelated declaration must not enter the set, and a rejecting declaration at a nearer hierarchy level must not block an inherited overload that accepts the call.

`CrystalDotCallTargetResolver.resolve(access)` is the shared target-resolution boundary. `CrystalCallExtractor` derives one descriptor from the owning `CrystalDotCallAccess`, containing the exact receiver PSI, normalized receiver spelling, method-name PSI/name, and the argument holder. The access itself is the holder for argumentless calls; `CrystalCallArgs` and `CrystalBareArgumentList` remain the holders for parenthesized and bare calls.

Hierarchy traversal carries both exact qualified type identity and method exposure mode. Direct declarations are searched first, then later `include`/`extend` edges before earlier edges, and finally the superclass while preserving static or instance receiver mode. An `include` exposes module instance methods to instance lookup; an `extend` exposes module instance methods to static lookup. Metadata is combined across exact type reopenings. Every simple-name StubIndex result is filtered back to its declaration's qualified identity before it can contribute a type, edge, or method.

Hierarchy completeness is part of resolution. A missing, ambiguous, unsupported, or conflicting relevant superclass/include/extend identity suppresses the call instead of returning a partial candidate set or an implicit constructor. Edges for the other receiver mode are irrelevant: unresolved `extend` metadata does not suppress instance lookup, and unresolved `include` metadata does not suppress static lookup.

Qualified enclosing declarations contribute every namespace prefix. Inside `class Outer::Runner`, a simple `Service` therefore considers `Outer::Runner::Service`, `Outer::Service`, and global `Service`. The same candidate generation applies to constant calls, typed parameters, local constructor assignments, and instance-variable annotations.

`extend self` exposes the exact type's instance methods to its static receiver while retaining direct `def self.name` methods. Legal visibility wrappers around include/extend statements do not hide those edges. Methods or relevant edges inside macro-control regions are not unconditional evidence and make the affected hierarchy lookup incomplete. The same rule applies when an exact class/module/struct declaration or reopening is itself enclosed by a file-level or type-level macro-control sibling region.

Nearest-first candidate deduplication uses a resolver-specific structural signature rather than completion display text. Explicitly delimited fields retain parameter kind, separate external/internal names, normalized type restrictions (including direct `type_union` restrictions on anonymous block parameters), named-only position, and required/default shape. Default expression contents do not participate. Within one file, later exact type methods and repeated include/extend edges take precedence. Identical signatures from exact reopenings in different files suppress because require/load precedence is not indexed; callable-distinct cross-file overloads remain candidates. Multiple relevant include/extend edges contributed by different files also suppress until their load precedence can be proven.

Task 3 returns exact candidate definition sets only. Argument applicability and uniquely closest rejecting-overload selection remain the responsibility of Task 4, after target resolution succeeds.

## Constructor Resolution

Calls to `.new` use one constructor-specific overload pool for every call syntax. Against the exact receiver's applicable hierarchy, combine:

1. All explicit `def self.new` definitions, including inherited definitions.
2. All `initialize` definitions, including inherited definitions, because Crystal's compiler exposes each initializer through an implicit `new` forwarder.

Explicit `self.new` methods are ordered first for stable navigation and presentation. They coexist with callable-distinct initializer-backed overloads, but shadow an initializer forwarder when one of that initializer's default-expanded dispatch signatures is identical. Positional parameter names and default values do not distinguish dispatch signatures; parameter kinds, type restrictions, required blocks, and named-only call names do. Only when the resulting pool is empty does the resolver provide implicit zero-argument construction.

A generic constructor receiver such as `Box(Int32).new` resolves to the exact root identity `Box` before applying this precedence. The direct constructor target and any downstream local assignment use the same structural extractor. Every generic argument must itself be a constant-only type root; call-valued, union, nilable, or otherwise composite arguments suppress resolution. Record/type collisions use the shared exact-identity constructor precedence described below.

The `self.new` definition-set search traverses direct exact types and static superclasses only. It does not traverse `extend` edges or become incomplete from unresolved or macro-controlled extends, because extended module instance methods named `new` are not constructor overloads. The `initialize` search retains normal instance superclass/include hierarchy semantics. Both searches must be complete before the combined pool is authoritative. Ordinary static method calls continue to treat unresolved relevant extend edges as incomplete.

The inspection evaluates the complete combined overload pool and accepts the call when any explicit `self.new` or initializer-backed overload accepts. This is required for stdlib types such as `Deque(T)`, whose explicit `self.new(array)` and `self.new(size, &block)` overloads coexist with `initialize`, `initialize(initial_capacity)`, and `initialize(size, value)`; `Deque(Int32).new` therefore resolves through the parameterless initializer. When no overload accepts, the inspection reports against its uniquely closest overload. Receiver-less `new` in class context (`new [name], global` in ast.cr) uses the same pool instead of the plain method index, which only sees written `new` definitions. When the pool is not authoritative — incomplete hierarchy, unresolvable superclass, abstract or non-instantiable type — the inspection emits no argument diagnostics and returns; diagnostics resume once the hierarchy completes. Implicit construction supplies an exact zero-argument signature only when both explicit definition sets are empty; positional or named arguments are excess, resolved splat and double-splat counts are excess on the method name, unresolved expansions suppress validation, and a block pass does not count as an argument. The implicit fallback additionally requires provable constructor absence: a non-empty `macro included` hook in a directly or transitively included module, or a non-empty `macro inherited` hook in a superclass, can generate `initialize` / `self.new` that stub indexing never sees (stdlib LSP `Initializer` defines `self.new(**args)` for every includer), so such calls suppress instead of reporting against zero arguments — e.g. `Request.new(id: 0)` on a class including that module. Hooks in the type's own declarations never fire for itself and don't count; empty hooks and constructor-less macros (`property`, `getter`) keep the implicit verdict.

Implicit construction is only trustworthy when the receiver's declaring source parsed cleanly. A grammar gap that breaks a stdlib file can leave only constructors appearing before the error in the index: unsupported setter definitions in `uri.cr` historically removed `URI#initialize`, while the unsupported nilable compound restriction `(Hash(K, V), K -> V)?` left only Hash's parameterless initializer and dropped the later `self.new(default_value : V, ...)`, producing a false "expected at most 0" report for `Hash(String, Int32).new(0)`. Parser goldens, stdlib source canaries, and real-stdlib constructor integration tests guard these failures; see method-definitions-and-bare-calls.md for the grammar rules. The same file also documents the macro-uncertainty rule: macro-generated sibling names no longer suppress explicitly written definitions, so constructors in classes like `HTTP::Client` (which generates methods via `{% for %}`) resolve to their textual `def self.new`/`initialize` overloads.

Every constant `.new` spelling delegates to the shared neutral constructor resolver. Simple constants select the nearest lexical identity across require-visible indexed records, current-file record syntax, and exact indexed types; qualified and absolute constants use their exact written identity. A record produces `RecordFallback` when it occupies the selected identity. When a record and indexed type share that exact identity, the record wins before class/struct constructor lookup. A nearer nested class or struct therefore takes precedence over a farther global record, while a nearer nested record takes precedence over a farther indexed type. Inferred record value receivers remain unsupported; records are not treated as ordinary indexed classes.

Record fallback retains exact identity. A record nested as `Other::Config` cannot satisfy top-level `Config.new`, while simple `Config.new` inside `Other` and explicit `Other::Config.new` both select that record. A record declaration inside a file-level or type-level macro-control region is conditional evidence and suppresses resolution when its identity would otherwise be selected. An unrelated `A::Config` does not suppress exact class `B::Config`. An exact abstract class is not constructible; `.new` suppresses rather than producing an implicit constructor.

Record constructors require a clean parse of the declaration's source file before
their field lists may supply arity or type diagnostics. A recovered header can still
resolve a type annotation, but a truncated field list cannot prove unknown named
arguments or missing required arguments.

## Suppression

Argument diagnostics require exact resolution. The inspection emits no argument-count or named-argument diagnostic when the target depends on any of the following:

- An unknown or ambiguous receiver identity.
- A union or nilable receiver type, unless control-flow narrowing supplies one exact non-nil
  type in a guard-refined branch (bare-variable truthiness, `.nil?`, conditional assignment,
  `.is_a?(Type)`, type `case`, abrupt guards).
- Conflicting local-variable receiver information that prevents one exact nearest assignment from being resolved.
- Conflicting instance-variable or class-variable declarations/assignments, or macro-controlled/incomplete-hierarchy variable evidence.
- A record instance method until record values use exact generated-signature resolution.
- A macro-interpolated receiver, method name, or constructor target.
- A method whose availability is proven only by a direct `responds_to?` guard,
  while exact declaration lookup on the nominal receiver finds no target. A
  member-presence proof does not establish arity or parameter types; unrelated
  same-named methods must not supply those signatures. Even ancestor-verified
  navigation candidates are not a dispatch or signature-validation pool.
- A chained call whose preceding call cannot serve as exact evidence: unannotated predecessors (annotations are never inferred from bodies), union or nilable returns, several applicable overloads with distinct returns, constructor/lib-fun predecessors, unsupported or argument-bearing accessors, splat or double-splat predecessor arguments, macro-spliced predecessor arguments, or nesting deeper than four preceding calls.
- An unqualified call inside a type whose exact identity has indexed declarations outside the effective sources, when no visible overload accepts the call by arity: without an explicit containing entry, a standalone-library context may omit required same-type overloads, so a rejecting verdict would blame a partial pool. Acceptance verdicts stay; selecting a containing program entry can provide the complete pool (crystalline `ext/compiler.cr` forwarding to a compiler overload with a `location:` named argument). Other programs are never unioned to grow that pool.
- A published stdlib whose `prelude.cr` is not yet in library scope also makes
  same-type pool completeness unprovable. Rejecting arity and type verdicts stay
  suppressed until attachment; the probe reads only the cached SDK root and
  takes read access for the platform file index, without subprocess discovery.
  An aborted same-type index scan likewise suppresses rejection instead of
  claiming completeness. Platform cancellation propagates.
- A DOT call inside `{{ … }}` or a macro body: its receiver is a macro-runtime object (TypeNode, StringLiteral, …) dispatching to the `Crystal::Macros` compiler API, never to a runtime `def`.

Macro interpolation contained only inside an argument does not suppress an otherwise exact target. The argument cannot be validated before expansion, so a call whose argument list starts an argument with `{{ … }}` is exempt from arity diagnostics (see Macro context).

Unknown methods and calls with no exact receiver-specific declaration are likewise suppressed, except that constructor resolution can produce the implicit zero-argument signature defined above. A resolved declaration may still reject the supplied arguments and produce a diagnostic. The inspection must prefer no diagnostic over a name-only guess.

Candidate discovery applies cheap PSI and name gates before reference or index resolution. It performs only direct StubIndex queries and introduces no project-wide file scans.

## Overloads

Every overload in the exact candidate set is evaluated independently. A call is valid when at least one overload accepts its positional and named arguments. For example, an argumentless call is valid when at least one overload accepts zero arguments:

```crystal
def process(value)
end

def process
end

process # Valid
```

When no overload accepts the supplied arguments, the inspection reports from the uniquely closest overload using the existing overload ranking. Equally close overloads that omit different required parameter names are ranked deterministically by the sorted missing-name list (then sorted unknown named args), so the diagnostic does not follow collection order.

`CrystalTypeCheckInspection` evaluates candidate overloads as complete calls rather than independent per-slot checks: it filters to arity-applicable overloads (falling back to the full pool only when none match arity), accepts a call only when a single overload accepts every resolved argument slot (positional, named, splat, and double-splat), and otherwise ranks the closest failing overload(s) by fewest slot mismatches (breaking ties by deepest first failing slot) to report the rejected argument(s). This prevents split-overload false negatives such as `Deque(Int32).new([1], 2)` where different arguments match different overloads.

## Joint method+macro pool

Verified against the compiler, a macro and a same-named `def` form one overload pool selected by applicability: `bar(1)` calls `def bar(a)` while `bar(1, 2)` calls `macro bar(a, b)`, and only when nothing applies does the compiler blame the `def` (`wrong number of arguments for 'bar' (given 3, expected 1)`). The count inspection therefore evaluates macros alongside methods:

- Unqualified calls consider require-visible macros that are callable from the call site: top-level macros anywhere once required, type-owned macros only from their owner or its nesters (a `Foo`-owned macro is invisible at top level, mirroring `def` visibility; macros cannot have receivers, so no `self`-method exclusion applies).
- When no `def` applies but a visible macro accepts the arity, the call stays silent (`bar(1, 2)` against `def bar(a)` plus `macro bar(a, b)`); when nothing applies, the diagnostic still blames the closest `def`, matching the compiler.
- Macro-only calls report against the macro parameter lists (macro definitions reuse the method `parameter_list` grammar, so required, defaulted, splat, and named shapes evaluate identically, including `Unknown named argument` — the compiler reports `no parameter named 'zzz'`).
- A macro's leading `call` parameter is compiler-bound and never checkable: with a block (or without arguments) the compiler passes the macro its own call node — stdlib `macro spawn(call, *, name = nil, same_thread = false, &block)` tests `call.is_a?(Call)` — while a written positional argument binds the same slot (`spawn 1` compiles; `macro m(call, *, name); m` reports `missing arguments: call, name`). The slot is therefore excluded and positional arity is left unchecked for such a macro; named arguments stay verified against the remaining names. `def foo(call)` keeps a normal required parameter. Measuring the slot as an ordinary parameter reported `Missing required argument(s): 'call'` on every `spawn { … }`.
- DOT calls suppress `def`-based arity only through receiver-owned visible macros (`Foo.bar(1, 2)` with `macro bar(a, b)` in `Foo`); a top-level macro is never reachable through a receiver (`undefined method 'bar' for Foo.class`), and inherited or included macro owners are excluded. Macro-only DOT calls stay silent (no macro resolution variant) but heal the `Cannot find` diagnostic.
- Limits: argument types of macro calls stay unchecked everywhere (macro arguments are ASTs); bare argumentless references keep their suppress-on-macro-existence rule; unrequired macros never participate.

## Diagnostics

Missing arguments use the existing message format:

```text
Missing required argument(s): 'name', 'age'
```

The diagnostic uses `ProblemHighlightType.GENERIC_ERROR` and highlights the innermost method-name element:

- `greet` in a direct call.
- `create` in `Factory.create`.

Unknown or unresolved calls do not produce argument-count diagnostics.

## Bare generic restrictions (`X(_)` wildcards)

Crystal models a bare generic restriction (`paragraph : Array`,
`item : Indexable`, splat `*arrays : Array`) as its own instantiation with
unbound type arguments — `Array(_)` etc. String-only compatibility cannot see
that (bare `Array` is not the same base as `Indexable`, and renaming the side
`"#Indexable"` would guess). Two mechanisms cover the "mismatch → acceptance
only" rule (`CrystalGenericIncludeCompat`, v0.2.9):

- `CrystalTypeCompatibility.isCompatible` treats the pseudo type argument
  `_` on either side as compatible with anything. `_` is produced only by
  the resolver below — crystal cannot spell it in source.
- `includeEdgeCompatible` derives the arity from the base's own
  `type_parameters` declarations (require-effective scope; ambiguous arity or
  a declaration absence keeps the old verdict). For a bare generic side it
  synthesizes the wildcard argument list. The include-chain walk then
  substitutes includer type parameters as before; a wildcard element is
  carried through the chain and accepts every other side.

Consequences (compiler-verified against Crystal 1.21):

- `def self.product(*arrays : Array); Indexable.cartesian_product(arrays); end`
  — bare `Array(_)`, its include chain substitutes `Indexable(_)`, accepted
  (array.cr:1265).
- `def f(x : Indexable)` (bare) accepts `Array(Int32)` and friends.
- `Indexable.cartesian_product("not indexable")` STAYS reported: `String` has
  no resolvable generic arity, the verdict stays the string comparison's
  definite mismatch. Definite mismatches are never weakened.

## Verification Matrix

Automated tests must cover the following behavior across parenthesized, bare-argument, and argumentless syntax where each form is legal:

- A direct top-level method with one or more required parameters.
- Constant, qualified constant, and absolute constant receivers.
- Class and instance receiver methods with required, optional, excess, positional, and named arguments.
- Constructors resolved through the combined explicit `self.new` and initializer-backed overload pool, including a call accepted only by an initializer while explicit `self.new` definitions also exist.
- Receiver-less `new` in class context (`new [name], global` in ast.cr) resolving through the same combined pool; explicit-receiver calls and instance-method bodies keep their established paths.
- Implicit zero-argument construction only when both explicit definition sets are empty; rejecting explicit overloads must not fall through to implicit construction.
- Receiver types inferred from the nearest local assignment, typed parameters, typed instance variables, and consistent instance-variable assignments collected across the current enclosing type regardless of source order or control-flow branch while excluding nested and inherited type bodies.
- Local reassignment before and after a call, proving that only the nearest preceding assignment controls that call site and that an unresolved nearer assignment suppresses fallback.
- Methods inherited by class and instance receivers, including a nearer inapplicable declaration that must not block an inherited applicable overload.
- Overloads where one overload accepts the supplied arguments and calls where one uniquely closest rejecting overload supplies the diagnostic.
- Same-named class methods on unrelated receiver types, which must not affect the call.
- Same-named instance and top-level methods, which must not satisfy or invalidate a constant receiver call.
- Untyped, typed, and nilable required parameters.
- Parameters with explicit defaults.
- Splat and double-splat-only signatures.
- Required parameters combined with splat or double-splat parameters.
- Required named-only parameters.
- A combined nilable/default/splat/named-only/double-splat signature that reports only required regular parameters.
- Local variables, regular parameters, destructured method/block/macro parameters, internal parameter names, type declarations, and same-named macros that shadow indexed method names.
- Simple constant receivers resolved through an unambiguous enclosing lexical namespace, including rejection of ambiguous and unrelated namespace identities.
- Simple record constructors validated through exact require-visible `RecordFallback`, including argumentless calls and lexical collisions with indexed types. Field names may be keyword tokens (`record Span, start : Int32, end : Int32`) or instance/class-variable shorthands (`record Point, @x : Int32, @@y : Int32`): the shared `CrystalPsiUtils.recordFieldInfo` reads the name before the colon as an `IDENTIFIER`, any `keyword_identifier` token, or a sigil-stripped instance/class variable, so the `end`/`x`/`y` fields count towards arity and type checks instead of being dropped.
- Suppression for unknown, ambiguous, union, nilable, conflicting, class-variable, macro-controlled record, record-instance, and macro-interpolated targets.
- Unknown methods and calls without an exact receiver-specific declaration.
- Single ownership of every call site, with no duplicate diagnostics from nested DOT-call, call-expression, argument-list, or method-name PSI.

Existing direct-call shadowing, parameter classification, excess-argument, named-argument, and splat-expansion behavior remains unchanged except where this contract explicitly unifies resolution across call syntax. Record instance calls remain suppressed pending exact generated-signature resolution; exact qualified record constructors use the shared constructor resolver now.

## Macro context (v13)

Calls inside `{{ … }}` macro interpolations and macro definition bodies are
exempt from ordinary argument diagnostics: their arguments are ASTs consumed
by macro expansion, not typed values. Resolution and diagnostics rules:

- Unqualified call names in macro context resolve to project macros
  (`CrystalMacroDefinition`) or builtin `Crystal::Macros` macro-methods
  (`run(filename, *args) : MacroId`, `system`, `puts`, … — from
  `compiler/crystal/macros.cr`, indexed as a single-file stdlib root; the
  rest of the compiler tree stays excluded). Ordinary project methods with
  the same name (e.g. `Catalyst::CLI.run`) are NOT candidates there.
- Argument-count and type-check inspections suppress all argument
  diagnostics for calls inside macro context.
- DOT calls inside macro context resolve to nothing (`{{ "x".upcase }}` must
  not navigate to `String#upcase`): `{{ receiver.method }}` dispatch targets
  the macro-API classes compiled into the compiler, so resolving them against
  runtime `def`s would be false. Receiver-method resolution inside `{{ … }}`
  is deliberately unsupported; only bare names resolve (to macros or builtin
  macro-methods).
- A macro-spliced argument (`{{ … }}`) outside macro context makes the call's
  arity unknowable before expansion: the splice may expand to zero or more
  arguments, or to an operator between operands. `to_f32 {{ op.id }} other`
  (`crystal/compiler_rt.cr`) expands to `to_f32 + other`, so the splice is not
  an argument at all and the zero-argument `to_f32` must not report "Too many
  arguments". Calls whose argument list starts an argument with a macro splice
  are therefore exempt from arity diagnostics, while the target still resolves.
  A splice nested deeper inside an argument (`foo(bar({{ x }}))`) leaves the
  argument count known and stays checked.
- Qualified calls outside macro context keep full diagnostics
  (`Catalyst::CLI.run("str")` still reports the `Array(String)` mismatch,
  highlighted on the offending argument).
- Operator-named and special method definitions parse for the stdlib macro
  API: backtick (`` def `(command) ``), shift/comparison/power/bracket names
  (`def <<`, `def ==`, `def [](index)`, `def []=(index, value)`, …).
