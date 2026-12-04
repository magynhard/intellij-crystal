# Completion

Specs to define the behaviour of code completion in the Crystal plugin.

## Architecture

`CrystalCompletionContributor` owns IntelliJ registration and the ordered dispatch policy. The
require, suppression, override, type, class-body, annotation, DOT, namespace, and free-text
branches remain in that contributor because their order and early returns are behaviorally
significant.

A single `CrystalTypeResolutionSession` is built for an actual DOT completion and threaded
through receiver resolution (`CrystalCompletionReceiverResolver.resolve`), method lookup
(`CrystalCompletionHelper.getMethodsAsLookups` / `getStaticMethodsAsLookups`), and synthetic-`new`
classification (`CrystalTypeObjectCompletionProvider`). Sharing the session ensures all three
paths observe the same effective-source snapshot, so a VFS event arriving between them cannot
mix stale and fresh type visibility. Named-argument label completion also builds one session,
sharing its captured source snapshot with callable and field-key lookup. Ordinary require-string,
free-text, annotation, class-body, type, and namespace completion do not construct a type-resolution
session; free-text, type, and top-level method candidates are filtered through one `effectiveSources` snapshot per completion instead
(see Dependency-Aware Name Completion below). The
no-session public overloads remain for callers that construct their own session.

Context classification is implemented by package-level helpers in `CrystalCompletionContext`.
Candidate generation is split between `CrystalLocalCompletionProvider` for scope-sensitive
locals, parameters, variables, and methods, and `CrystalSymbolCompletionProvider` for classes
and constants. Indexed type, method, and constant access goes through `CrystalIndexService`;
same-file constants keep their live-PSI collection as the deduplication baseline, and
instance/class variables are collected from live PSI because no declaration indexes
exist for them. Local candidates share one deduplication set across all candidate sources. The split
preserves the contributor's established dispatch order, ranking, deduplication, and results.

For an otherwise complete hierarchy, DOT method collection is best-effort per
signature. If a require-visible reopening duplicates one canonical method signature
across files, omit that signature rather than the whole receiver's completion list.
Other overloads and unrelated direct
or inherited methods remain available. A conflicting direct signature blocks an
ancestor with the same signature; completion must not pick a substitute target.
Exact named resolution and argument checks retain their strict ambiguity rules.
This covers assigning `expression.target` and completing `target.` when crystalline
reopens the compiler's `Crystal::ASTNode#accept(visitor)`.

Private file-level constants are file-local. Bare-name constant completion inside
a type's namespace includes its private constants from require-visible reopenings,
but excludes private constants from unrelated owners. Explicit `Owner::` completion
does not expose private type constants.

## General Behaviours

### Triggering

| Trigger | Context | Popup Content |
|---------|---------|---------------|
| `.` after a type object | Static methods of the type + `.new` when constructible |
| `.` after a value expression | Instance methods of every resolved receiver type |
| `::` after CONSTANT | Nested types |
| Ctrl+Space anywhere | Context-dependent (scope items, classes, etc.) |

### Disambiguation

Completion respects namespace hierarchy. When multiple classes share the same simple
name (e.g. `Foo::Sub` and `Bar::Sub`), only methods/types from the correct enclosing
class are suggested.

### Uppercase-Prefix Rule

Free-text completion distinguishes between lowercase and uppercase prefixes:

- **Lowercase prefix** → scope items (parameters, local variables, @vars, class methods) + top-level (global) methods. No classes or stdlib types.
- **Uppercase prefix** → scope items + classes + stdlib types.
- **Empty prefix** → scope items + classes + stdlib types + top-level methods.

This prevents hundreds of class names from polluting the popup when typing lowercase identifiers.

**Example:**
```crystal
name = "hello"
na     # ← only scope items (name), no class names
Na     # ← scope items + class names starting with "Na"
       # ← (empty) scope items + class names
```

### Suppression

No completion is offered in these contexts:

- Inside string literals (not interpolation)
- After integer literals on the same line, unless followed by a member-access DOT
- After float literals on the same line, unless followed by a member-access DOT

```crystal
"hello"     # ← no completion after the closing quote
42          # ← no completion after 42
3.14        # ← no completion after 3.14
```

**Exception — `require` path completion:** the caret inside a `require "...<caret>"` string IS offered completion, even though it is inside a string literal. Dispatch and lookup construction are specified in [`require.md`](require.md).

---

## Specific Behaviours

### Free-Text Completion

Free-text completion offers scope-aware suggestions based on the current cursor position.

#### Named Arguments

At the beginning of a parenthesized or bare call argument, completion also offers named labels:

```crystal
struct Person
  property name : String
  property active : Bool = true
  def initialize(display_name @name : String, *, detail : String? = nil)
  end
end

Person.new(<caret>)       # display_name: String, detail: String?
Person.new(dis<caret>)    # display_name:
```

- Written method and constructor parameters contribute their **external** call-site names, not
  local bindings or storage names. Record headers contribute their generated initializer fields.
  An ordinary struct's properties do not create constructor parameters.
- Labels show written type restrictions, including generic/union annotations. Parameters without
  defaults rank above optional parameters and ordinary expression candidates. A nilable written
  method parameter is still required unless it has a default.
- Accepting an entry inserts `label: ` and leaves the caret after the space. An existing colon and
  horizontal spacing are reused; accepting with `:` does not insert a second colon. String-literal
  external names are quoted and escaped on insertion.
- Already supplied named arguments, including arguments after the caret, are omitted. Known
  positional arguments consume ordinary parameters but not named-only parameters. Overloads
  incompatible with supplied labels/positional counts contribute nothing; compatible overloads
  merge labels and retain their type alternatives. This is shape filtering, not type-based overload
  selection for an unfinished call.
- Splat/block formal names and `_` external labels are not candidates. An unresolved call-site
  splat suppresses label suggestions because its supplied keys/positions are unknown.
- Completion inside an argument value, collection, expression, or macro context does not borrow
  labels from the outer call. A nested runtime call may offer its own labels. Existing expression
  completion remains available alongside labels at an argument's initial identifier.
- DOT calls use exact shared receiver/constructor resolution. Bare calls use the exact implicit-self
  hierarchy or require-visible top-level methods, with local shadowing and conservative suppression
  for macro/method pools. Unknown, ambiguous, unrequired, and incomplete receivers never borrow
  unrelated same-name signatures.

For the supported `LSP::Initializer` source pattern, `CompletionItem.new(<caret>)` additionally offers
source-written instance-field keys such as `label:`, `kind:`, and `detail:`. The matcher verifies the
complete fixed `self.new(**args)` allocation/forwarding body and the full `@type.instance_vars`
initializer template, ignoring layout/comments while preserving string contents. A module name,
`**args`, or an arbitrary field loop alone is insufficient. The shared allocation proof must hold,
and written/replacement positional initializers suppress this field-key model. The named-only
JSON::Serializable initializer can coexist with it.

This advisory model reads ordinary/query accessors and type-body instance-variable declarations
from the exact require-visible owner and its reopenings; class variables, nested types, conditional
fields, bang-accessor expansion, inherited/module-generated fields, and arbitrary macro-generated
fields are not inferred. Written nilable fields and fields with defaults rank as optional. Generic
field restrictions retain their source spelling (for example `T`). These suggestions are neither a
closed key set nor a complete signature: the constructor remains `Incomplete` for generated
field/argument validation, so completion does not add argument-count/type warnings.

#### Dependency-Aware Name Completion

Indexed type and top-level-method candidates are offered only when their defining file is
visible through the current program context (the configured `prelude.cr` closure plus
one containing entry's forward transitive require closure, selected as specified in `require.md` —
the same `effectiveSources` snapshot DOT completion uses). Each completion computes the snapshot once and filters stub-index
candidates by exact file membership before emitting lookup elements:

- **Types/classes** (`CrystalSymbolCompletionProvider.addAllClasses`): an indexed name is
  kept only when at least one indexed declaration lives in the snapshot. Unrequired shard
  or project files contribute no candidates; the current file is always part of its own
  snapshot, so same-file types are unaffected.
- **Top-level methods** (`CrystalLocalCompletionProvider.addTopLevelMethods`): live PSI of
  the current file is always offered; indexed cross-file methods only when a defining file
  is in the snapshot. Own-class and inherited class methods are filtered the same way.
- **Stdlib baseline** (`CrystalTypeCompletionProvider`): prelude types (`String`, `Int32`,
  `Array`, … — verified against the distribution's `prelude.cr`) are always offered, even
  without a configured SDK. Require-gated stdlib types (`JSON`, `YAML`, `Socket`, `Log`,
  `BigInt`, …) are offered when the index knows no declaration, or when an indexed
  declaration is visible; a known-but-unrequired declaration hides the name.
- **Type annotations** (`CrystalTypeCompletionProvider.getTypeLookups`): same rule as
  free-text types — prelude baseline plus visible indexed and require-gated names.
  Type aliases from the alias index are candidates too, typed "alias" and gated by
  the same require closure as classes.
- **After `of` / after hash `=>`** (collection type chains, e.g. `[] of <caret>`,
  `{} of String => <caret>`): classes only — the same candidate set as type
  annotations, with no local variables, no `require` keyword, and no constant
  scan. In the hash chain directly after `of`, confirming a class in the popup
  inserts ` => ` behind it and immediately reopens completion for the value
  type (posted past the selecting lookup's disposal, so the reopened popup
  cannot be torn down by the same dispatch).

Injected fragments without their own require closure (ECR) keep the legacy unfiltered
behavior, because the host template is not part of the require graph. Require-path
completion is unaffected: it lists requireable paths (discovery), not visible symbols.

The synthesized `require` keyword is a context-gated exception to ordinary
free-text candidates. It is offered only when the typed prefix starts an
independent file-scope statement, including between top-level compile-time
macro-control directives. It is not offered in runtime control flow, blocks,
type or callable bodies, macro definitions, DOT calls, namespace access, type
annotations, assignment values, arguments, conditions, unfinished multiline
expressions, or other larger expressions. Real methods named `require` remain
available through normal DOT completion. See [`require.md`](require.md) for
insertion and path-completion details.

The parser still creates `CrystalRequireStatement` PSI in excluded contexts.
`CrystalRequireContextInspection` reports the corresponding compiler error
instead of exposing a generic parser error.

#### Scope-Aware Local Variables

Variables are collected from the **enclosing scope** only:

1. If inside a method → scan the method body
2. If inside a block (not in a method) → scan the block
3. If at top-level → scan the entire file

Assignments **after** the caret position are excluded (forward-reference not allowed in Crystal).

```crystal
def foo
  x = 1        # ← included (before caret)
  y = 2        # ← included (before caret)
  z = 3        # ← NOT included (after caret)
end
```

Variables from **other methods** in the same file are NOT shown:

```crystal
def foo
  x = 1
end

def bar
  x =  # ← x from foo() is NOT suggested here
end
```

#### Block Parameters

Block parameters (`do |x, y|`) are collected from **all enclosing blocks** (not just the nearest one).

```crystal
[1, 2, 3].each do |item|
  [4, 5, 6].each do |inner|
    # ← inner, item are both suggested
  end
end
```

Block parameters use shorthand instance variable assignment syntax (`@param`), which is stripped to `param`:

```crystal
record Point, @x : Int32, @y : Int32

# Block params from record: x, y (not @x, @y)
```

**Priority:** 120 (highest)

#### Method Parameters

Parameters from the enclosing method definition are suggested.

```crystal
def greet(name : String, age : Int32)
  # ← name, age are suggested
end
```

**Priority:** 100

#### For-Loop Variables

Variables from `for` loops are collected from the `for` keyword up to the `in` keyword.

```crystal
for item in [1, 2, 3]
  # ← item is suggested
end

for key, value in {"a" => 1}
  # ← key, value are suggested
end
```

**Priority:** 90

#### Instance and Class Variables

Instance variables (`@var`) and class variables (`@@var`) of the **enclosing class** are suggested as soon as `@` (or `@@`) is typed — not only after a name character. They are collected from **all methods of the enclosing class** (e.g. `@name` defined in `initialize` is offered inside `greet`), because they are class fields available throughout the class.

- Typing `@`  → both `@instance` and `@@class` variables are offered.
- Typing `@@` → only `@@class` variables are offered.
- Typing `@na` → only `@name` (and any `@@name`-style) matches the prefix.

The auto-popup appears on `@` (via `CrystalAtCompletionConfidence`). String literals and `@[` annotation context are excluded.

```crystal
class Foo
  def initialize
    @name = "hello"
    @@count = 0
  end

  def greet
    @  # ← @name, @@count suggested (both)
    @@ # ← @@count suggested (class vars only)
  end
end
```

Nested classes are isolated: an inner class's `@vars` are not offered in the outer class.

> **Note on a bare sigil:** A standalone `@` with nothing typed after it is lexed as a loose `AT` token that the parser attaches directly to the file, which can truncate the enclosing class node in the PSI. As soon as a name character follows (`@n`), the token parses as a proper `INSTANCE_VAR` inside the class and scope resolution works normally. Completion of `@name` and `@@name` is therefore fully reliable once any name character is present; the bare-sigil case is best-effort (class scope resolved by caret offset).

**Priority:** 40

#### Class Method Priority

When inside a method, methods of the **enclosing class** (via `CrystalMethodByClassIndex`) are suggested with higher priority than global methods.

```crystal
class Foo
  def bar
    # ← bar, baz (own class methods) appear before global methods
  end

  def baz
  end
end
```

**Priority:** 30 (own class methods), 20 (inherited class methods), 0 (global methods)

#### Global (Top-Level) Methods

Top-level `def` definitions (methods defined outside any class/module/struct/enum) are suggested in **every** context — at the top level, inside a class method, or inside a block.

Two sources are merged:

1. **Current file (immediate)** — the live PSI of the file being edited is scanned for top-level `def`s, so just-typed or unsaved methods appear immediately without waiting for the stub index to be built or updated. Top-level defs are hoisted in Crystal (callable above their definition site within the file), so the entire file is scanned without the forward-reference restriction that applies to local variables.
2. **Stub index (`CrystalTopLevelMethodIndex`)** — cross-file project defs plus stdlib top-level helpers (`puts`, `pp`, `p`, `print`, `exit`, …), mirroring how class name completion includes stdlib types like `String`/`Int32`. The result's prefix matcher pre-filters names in-memory before loading any PSI from the index, keeping the popup responsive.

The lookup shows the full parameter signature:

```crystal
def kung(foo : String)
  foo
end

kung(  # ← shows (foo : String)
```

```crystal
class Foo
  def bar
    ku   # ← kung (top-level) and bar (own class method) are both suggested
  end
end
```

Self-receiver methods (`def self.xxx`) are **not** indexed or collected as top-level methods, including when such a definition appears directly at file level. Class-scoped self-receiver methods only appear via dot-completion on their enclosing class. A bare `kung` call will not resolve to `def self.kung` inside a class.

Local variables, parameters, and class methods of the enclosing class all take priority over (and dedup against) global methods of the same name. Only one lookup entry per name appears in the popup.

**Priority:** 0

#### Inherited Methods

For classes with a superclass (`class Foo < Bar`), methods from the **direct parent class** are suggested with priority 20.

```crystal
class Animal
  def speak
  end
end

class Dog < Animal
  def bark
    # ← bark (own), speak (inherited) are suggested
  end
end
```

Only the **direct superclass** is queried (no hierarchy traversal for performance).

---

### Dot-Completion

#### Shared Receiver Normalization Contract

`CrystalReceiverExpression` provides neutral PSI infrastructure for every consumer that needs a
conservative DOT receiver identity. Inspection resolvers and the expression-completion receiver
resolver both use the same normalization and exact constant-root contract.

`normalize(receiver)` promotes variable-access leaves to their composite PSI and unwraps nested
`CrystalExpression` and `CrystalGroupedExpression` nodes only while each wrapper contains exactly
one significant receiver expression. A grouped assignment is the nearest legal multi-expression
parenthesized form in the current grammar and remains opaque. Parenthesized comma-separated
expressions are not currently legal `grouped_expression` syntax; if such PSI becomes legal later,
the comma guard must continue to keep it opaque.

`extractExactConstantTypeRoot(receiver)` accepts complete constant identities such as `Foo`,
`Outer::Foo`, and `::Foo`, plus generic type-object calls such as `Box(Int32)` when every argument
is itself an exact type reference. It returns the written qualified root (`Box` for `Box(Int32)`).
Lowercase or dynamic namespace roots such as `value::Foo`, grouped assignments, multiple
expressions, macro interpolation, calls with value arguments, class variables, and otherwise
ambiguous receiver identities return no exact constant root.

#### Expression Receiver Analysis

`CrystalCompletionReceiverResolver` is the completion-facing receiver boundary. It finds the
member-access `DOT` immediately before IntelliJ's completion position. `CrystalPostfixChain` then
decomposes the complete semantic postfix prefix for both completion and neutral expression
analysis. The grammar can flatten a chain into
multiple `CrystalDotCallAccess` siblings or attach an argumentless continuation as a
`CrystalImplicitObjectCall` inside the preceding access's bare-argument PSI; both shapes are
processed recursively in source order for arbitrarily long argumentless or mixed chains. Every
attached implicit call is treated as a continuation only when its DOT is source-adjacent to the
preceding call. Whitespace before the DOT denotes a genuine bare argument, such as
`service.consume .helper`, and is not folded into the receiver chain. A bracket/index postfix
before the completion dot is resolved through the shared index-element mapping, so
`Box.new.items[0].` continues from the element type (`Array(String)` yields `String`) and a
custom `def [](...)` receiver resolves through the exact call resolver. Other unsupported tails
produce `Unknown` rather than allowing analysis of a shorter prefix. Receiver
text is not rebuilt with source regexes. Transparent grouping
is normalized through `CrystalReceiverExpression`; incomplete groups, direct or non-transparent
grouped assignment receivers, macro-interpolated receivers, unknown variables, ambiguous type
identities, and decimal points inside float tokens produce `Unknown`. Assignments nested inside a
supported `if`, `case`, or ternary receiver do not invalidate that receiver.

Exact constant paths are classified before value inference. All runtime values and completed calls
delegate to one `CrystalTypeResolutionSession` from the neutral `de.magynhard.crystal.analysis`
layer. The session owns ordered type sets, forward incoming/outgoing flow, truthiness-aware logical
values, rescue/else/ensure paths, structured reachability, exact constructor/type identities,
method returns, recursion guards, and cached StubIndex/hierarchy lookups. It never
collects assignments across a containing file or uses a project-wide first-name method fallback.

The nearest exact lexically visible indexed declaration produces
a type object with its simple and qualified identity; qualified and absolute paths are marked as
explicit identities, including qualified generic roots such as `Outer::Box(Int32)`. The completion
receiver resolver delegates every other receiver directly to the same neutral session and adapts
its ordered type set without a completion-owned inference path. Completed constructors consume
the shared constructor result, including fixed macro-hook allocation proofs and explicit
factories returning another type. Abstract classes, modules, enums, and unprovable results
remain `Unknown`. Completed methods require an exact indexed receiver identity and target
method; explicit return annotations are preserved, while unannotated returns use existing body
inference. Exactly one method candidate must remain for each exact receiver identity after
receiver, static/instance mode, and name filtering. Multiple overloads remain `Unknown` until
argument-aware applicability is shared with completion. Unknown or ambiguous targets remain
`Unknown`.

Top-level unions are expanded in source order, so typed parameters and explicit method returns of
`Foo | Bar` produce `Foo`, then `Bar`. Transparent outer type grouping is removed before splitting,
so `(Foo | Bar)` and `((Foo | Bar))` produce the same ordered set. Generic argument parentheses are
not transparent: `Array(Int32 | String)` produces the single outer lookup type `Array`. Empty
normalized names are discarded.

For parameters with external and internal names, receiver inference matches body references to the
internal name (the second identifier); ordinary one-name parameters retain that sole identifier.
Call-site external-name matching remains owned by argument handling and is unchanged.

Assignment expressions have the type of their right-hand side. Completion accepts assignment-valued
branches when the RHS resolves, but `if`, `case`, and ternary result inference is complete-or-unknown:
if any reachable branch has no type, receiver analysis returns `Unknown` instead of narrowing to the
typed sibling branches.

`CrystalExpressionTypeResolver` and `CrystalTypeInference` are compatibility adapters over the
neutral result. The legacy public inference API keeps annotation first-arm/base normalization while
assignment-derived values retain full rendered generic/union types. Completion and PSI references
do not depend on completion-owned or legacy file-wide inference.

`CrystalCompletionHelper` accepts an ordered list of exact receiver type roots and resolves them
through one neutral `CrystalTypeResolutionSession`. It collects instance methods with the shared
hierarchy metadata, preserves receiver and hierarchy order, and merges identical canonical
signatures across types while retaining distinct overloads. Qualified roots remain exact, so types
with the same simple name do not leak methods across namespaces. Primitive and generic outer roots
use the same indexed declaration path as project types. The existing single-type helper delegates
to this multi-type API. Every union branch must resolve to one exact, complete indexed hierarchy;
if any branch is missing, ambiguous, or incomplete, the helper returns no candidates for the whole
union rather than narrowing it. `Nil` is the one exception: the compiler defines it without any
Crystal source, and the nilable sugar `T?` expands to `T | Nil`, so a union branch that is exactly
`Nil` without an indexed declaration is skipped instead of erasing the resolvable branches. Any
indexed `Nil` declaration still contributes its methods like a regular branch, and a receiver that
resolves only to an unindexed `Nil` still offers nothing. Completed chain links follow the same
rule: a member that exists on the value branches contributes even when the unindexed `Nil` branch
lacks it, while any other unresolvable branch keeps the link unknown, so the receiver stays exact.

Dot completion works while a member access is still being written. A DOT with no method name yet
(`token.` at end of line, or before the next statement) parses as a nameless `dot_call_access`
carrying only the DOT child, so the enclosing statement — including a whole `loop do` body — is
never lost to a parse error. The receiver stays the flattened sibling expression, so the typed
members are still offered. Any other content after the bare DOT on the same line is not
accepted: invalid pseudo-method suffixes such as `value.!(args)` keep their parse errors, and an
undefined receiver still yields no candidates instead of unrelated name-only matches.

All-method completion treats macro-heavy type bodies as best-effort metadata. A `{{ ... }}` inside a
method body does not make the method name uncertain. Methods declared in `{% ... %}` regions and
methods whose name itself is interpolated are omitted, while unrelated certain methods on
`String`, `Time`, and similar stdlib-shaped types remain available. Exact named resolution used by
inspections and call-result inference remains incomplete when that requested name is uncertain.

The neutral hierarchy also supplies Crystal's compiler-implicit numeric parent edges, so an indexed
`Int32` declaration without an explicit superclass receives indexed `Int` methods. Best-effort
all-method collection continues walking resolved `include` and superclass edges (such as
`Int32` → `Int` → `Number` → `Comparable(Number)`) even when a sibling edge is incomplete, while
strict named lookup and inspections retain their completeness gate. Consequently, `5.` and `5.5.`
offer `Int#times`, `Float#round`, and `Comparable#clamp` in a realistic stdlib layout; unsigned and
floating primitive families likewise inherit from indexed `Int` and `Float` declarations.

DOT candidates come from StubIndex but are filtered to one effective source snapshot before exact
identity, hierarchy, overload, union, and macro rules run. For a physical `.cr` file this snapshot is
the configured `prelude.cr` closure plus the selected containing entry's forward transitive require closure. It
does not include callers outside that entry's program, unrequired siblings, or every indexed stdlib/project reopening.
Eligible module `finished` hooks also contribute statically parsed declaration
views, discovered through the macro index and filtered by that same snapshot.
Typed plain and query (`getter?` / `property?`) accessor signatures participate in method completion and result
inference, so `message.` offers `params` and `message.params.` can offer the
parameter object's members. Parenthesized declarations with an initializer
block (`getter(x) { … }`) carry no written return type: when the block's single
statement is a bounded-inferable value (`{ {} of Key => Def }`), its type
annotates the reader so `x.def_instances.` offers the hash members; otherwise
only the reader *name* enters method completion and chained receivers behind
such accessors stay suppressed instead of inferring the block's value. Untyped
bare accessors (`getter x` without either annotation or initializer block)
stay out entirely. This is bounded source interpretation, not macro execution;
see [Static Finished Declarations](static-finished-declarations.md).
Written enum members also supply their generated instance predicates through
this method model, so `token.delimiter_state.kind.` offers `heredoc?` and the
other exact enum queries after a typed record reader.
This produces the following core behavior with a normal split standard library:

```crystal
"text".                 # String#upcase and String#downcase from the prelude
3.                      # Int#times through the implicit Int32 -> Int edge
[1, 2].                 # Enumerable#each through Array -> Indexable -> Enumerable
items = [1, 2, 3, 4]
items.                   # The same collection hierarchy after local inference
```

Optional extensions such as `String#to_json` appear only when their file is reached by a direct or
transitive require. Shard methods, relative project reopenings, macro-control-wrapped top-level
requires, and wildcard requires follow the same boundary. Unknown or incomplete receivers still
have no name-only or all-index fallback.

The same captured session resolves exact identities for DOT receivers inferred from typed
parameters, assignments, and instance-variable evidence. These paths never perform a separate
all-scope identity lookup, so an unrequired global or namespaced type with the same simple name cannot
suppress completion, navigation, or inspection for the visible lexical identity.

`CrystalCompletionContributor` dispatches DOT completion exclusively through this receiver result.
`TypeObject` receivers are delegated to a focused provider that preserves static-method rendering,
record constructor signatures, synthetic `new` behavior, icons, and priority. Static candidates are
collected through the neutral exact-identity hierarchy API in static mode using the receiver's
resolved qualified name. This includes a simple constant resolved through lexical shadowing; no
simple-name type is selected and filtered after the fact. Type-object classification consults the
shared constructor classifier before indexed types, so record-vs-type precedence is decided at the
selected exact identity: a record wins over an indexed class with the same qualified name, while a
nearer lexical identity of either kind keeps precedence over a farther one. Exact record receiver
results retain the selected `CrystalConstructorResolution.Record` call, so same-simple-name records
cannot leak a constructor tail or type presentation across namespaces. Synthetic `new` eligibility
and its initializer signature are resolved through the shared constructor metadata of the exact
selected identity (`CrystalConstructorResolution.Methods`/`Implicit`); abstract, unavailable, or
incomplete constructor metadata suppresses the synthetic entry, an explicit `def self.new` still
suppresses it via the static candidate set, and qualified/absolute receivers keep their established
no-synthetic-`new` behavior.
Fixed `self.new` headers from supported macro hooks are real declaration candidates rather
than implicit constructor synthesis. They can be offered on qualified/absolute receivers too,
with the shared proven return type; opaque hooks do not gain such an entry. Their incomplete
field-validation metadata is not promoted into an argument-checking overload pool.
`ValueTypes` receivers are passed as one ordered set to the multi-type helper, so every union branch
contributes methods, identical canonical signatures appear once, and distinct overloads remain
separate. The contributor no longer classifies receivers from the token immediately before the DOT.

Receiver dispatch runs before ordinary numeric-literal suppression. Consequently, `3.` is direct
`Int32` member access and `3.14.` is `Float64` member access, while completion inside the float token
in `3.1` is not DOT completion. A syntactically recognized member-access DOT whose receiver resolves
to `Unknown` returns no candidates and never falls through to unrelated free-text project methods.

Direct literal receivers resolve to their Crystal runtime type, and transparent grouping produces
the identical candidate set:

```crystal
3.          # ← Int32 instance methods (e.g. times)
(3).        # ← identical to 3.
3.14.       # ← Float64 instance methods
"text".     # ← String instance methods (e.g. upcase)
("text").   # ← identical to "text".
```

Transparent grouping has full lookup parity: `Foo.`, `(Foo).`, and `((Foo)).` produce the same
type-object candidates, and grouping likewise preserves qualified/absolute constants, modules,
records, runtime variables, typed parameters, instance variables, scalar literals, collections,
operators, and supported method-result expressions. Runtime values receive instance methods only;
they do not receive constructors or static-only methods, and modules do not receive `new`.
Direct unwrapped operator receivers resolve the semantic expression prefix before the completion
DOT, while single and nested grouping produce the identical lookup multiset. Completed
argumentless, parenthesized, grouped, and mixed postfix chains are processed in source order;
unsupported index/tail components make the whole receiver `Unknown` and suppress fallback.
Inclusive and exclusive range expressions, including grouped and parseable beginless forms, resolve
to the indexed `Range` base for completion. Their endpoint types do not leak methods into the popup.
After `.new`, completed chains carry the shared proven result, including the concrete qualified
identity for allocating constructors and lexically selected same-simple-name nested types.

DOT-call method names expose a polyvariant PSI reference. Navigation returns every exact overload
for IntelliJ's chooser for both static and instance methods, including explicit constructor
overloads. Single-target `resolve()` succeeds only for a unique target; constructor record and
implicit handling retain their established precedence.

#### Static Method Completion (`CONSTANT.method`)

Shows all static methods (`def self.xxx`) of the given class.

```crystal
String.new        # ← new is offered
String.build do   # ← build is offered
```

When the constant is part of a namespace (`Foo::Sub.method`), only methods from `Foo::Sub` are shown (not from `Bar::Sub`).

```crystal
module Foo
  class Sub
    def self.bar
    end
  end
end

module Bar
  class Sub
    def self.baz
    end
  end
end

Foo::Sub.  # ← bar is offered, NOT baz
```

#### `.new` Constructor Completion

When typing `.new` after a class name, the **initialize parameters** are shown:

```crystal
class Person
  def initialize(@name : String, @age : Int32)
  end
end

Person.new(  # ← shows (name : String, age : Int32)
```

For classes **without** an `initialize` method, `.new` is still offered but with no parameters.

For **record** macros, `.new` is offered with the record's field parameters:

```crystal
record Point, x : Int32, y : Int32

Point.new(  # ← shows (x : Int32, y : Int32)
```

A field name may be a keyword token (`record Span, start : Int32, end : Int32`): the shared
`CrystalPsiUtils.recordFieldInfo` reads the name before the colon as an `IDENTIFIER`, any
`keyword_identifier` token, or an instance/class-variable shorthand (`record Point, @x : Int32,
@@y : Int32`), stripping the `@`/`@@` sigil so the field and its call-site name are `x`/`y`.
The same helper feeds record argument-count, type-check, and Parameter Info diagnostics.

Qualified and lexically selected records use the exact resolved record declaration. If both
`Left::Config` and `Right::Config` exist, `Right::Config.` renders only `Right::Config`'s `new`
signature and type text in direct or grouped form.

A record also wins when an indexed class shares its exact identity: with both top-level
`record Config, record_value : String` and `class Config`, `Config.` renders
`new(record_value : String)` rather than the class constructor, matching the shared DOT-call
constructor precedence.

Record constructor completion includes statically named declarations from required files through
`CrystalRecordIndex`, with the shared constructor classifier's exact identity and lexical precedence.
Unrequired or unrelated records offer no candidates. The live completion copy replaces records from
its indexed original so one declaration is not misclassified as a duplicate. See
[Record Type References](indexed-navigation.md#record-type-references).

Synthetic `new` for lexically selected simple constants uses the exact resolved identity. With
`Left::Service` and `Right::Service` defining different `initialize` signatures, `Service.` inside
`Right` renders only `Right::Service`'s initializer tail in direct or grouped form; qualified
`Left::Service.`/`Right::Service.` receivers offer no synthetic `new` at all.

#### Instance Method Completion (`variable.method`)

Shows instance methods based on **type inference**:

```crystal
name = "hello"    # ← inferred type: String
name.             # ← String methods (to_s, upcase, length, etc.)
```

If the type is **unknown** (no annotation, no assignment), **no methods** are offered. There is no fallback to showing all project methods.

```crystal
def foo(x)
  x.  # ← no methods offered (type of x is unknown)
end

def bar(x : String)
  x.  # ← String methods offered (type annotation)
end
```

#### Instance Variable Dot-Completion (`@var.method`)

Instance variables are resolved via type inference:

```crystal
class Foo
  @name = "hello"

  def bar
    @name.  # ← String methods offered
  end
end
```

---

### Type Annotations (`:`)

When typing `:` in a type annotation context, prelude types and require-visible project,
shard, and require-gated stdlib types are offered (see Dependency-Aware Name Completion
above).

```crystal
x : Str  # ← String, Struct, etc. are suggested
```

Filters by prefix. Includes nested types from the enclosing class:

```crystal
class Foo
  class Inner
  end

  x : In  # ← Inner, Int32, etc. are suggested
end
```

---

### Namespace Completion (`::`)

When typing `::` after a CONSTANT, nested types are offered:

```crystal
Foo::  # ← types nested inside Foo
```

Nested types and class constants are filtered through the context file's effective-source
snapshot, so a namespace defined in a file that is neither the current file nor in its forward
require closure (and not the prelude) contributes no candidates.

Auto-popup is triggered automatically (no Ctrl+Space needed). The `CrystalTypedHandler.checkAutoPopup()` detects the second `:` and schedules the popup.

---

### Annotations (`@[`)

When typing `@[`, a hardcoded list of Crystal annotations is offered:

```crystal
@[  # ← Flags, Link, AlwaysInline, etc. are suggested
```

---

### Class Body

When the caret is inside a class/struct body **but not inside a method**, class body macros/keywords are offered:

```crystal
class Foo
  get  # ← getter, getter!, getter? are suggested
  inc  # ← include is suggested
end
```

---

### Override Methods (`def ` in class)

When typing `def ` inside a class body, common methods to override are suggested:

```crystal
class Foo
  def   # ← initialize, to_s, inspect, ==, hash, etc. are suggested
end
```

The override suggestion inserts the full method signature with `super` call:

```crystal
class Foo
  def to_s(io)
    super
  end
end
```

---

## Priority Schema

| Item | Priority | Icon | Bold |
|------|----------|------|------|
| Required named argument labels | 150 | Parameter | ✗ |
| Optional named argument labels | 140 | Parameter | ✗ |
| Block parameters | 120 | Parameter | ✓ |
| Method parameters | 100 | Parameter | ✓ |
| For-loop variables | 90 | Variable | ✓ |
| Local variables | 50 | Variable | ✓ |
| Instance/class variables | 40 | Variable | ✓ |
| Own class methods | 30 | Method | ✗ |
| Inherited class methods | 20 | Method | ✗ |
| Global methods | 0 | Method | ✗ |

---

## Edge Cases

### Forward-Reference Excluded
Assignments **after** the caret are not included:
```crystal
x = 1
y = 2
# ← y is NOT suggested here (it's after the caret)
y = 3
```

### Nested Block Parameters
All enclosing block parameters are suggested (not just the nearest):
```crystal
[1].each do |a|
  [2].each do |b|
    [3].each do |c|
      # ← a, b, c all suggested
    end
  end
end
```

### Shorthand Instance Variable Block Parameters
Block parameters using `@param` syntax are stripped to `param`:
```crystal
# From record Point, @x, @y
# Block param shows as "x" not "@x"
```

### Multiple For-Loop Variables
Multiple variables in `for key, value in hash` are all suggested.

### Namespace Disambiguation
`Foo::Sub.method` only shows methods from `Foo::Sub`, not from `Bar::Sub`.

### Unknown Type Fallback
When type inference fails for `variable.method`, **no methods** are offered (not all project methods).

### `.new` Without `initialize`
Classes without an explicit `initialize` method still offer `.new` but with no parameters.

---

## Future Features (Not Yet Implemented)

The following features are documented as potential future enhancements:

### Enum Value Completion

Completion after enum type would show enum values:

```crystal
enum Color
  Red
  Green
  Blue
end

Color.  # ← would show Red, Green, Blue
```

### `include` Module Completion

Completion after `include` would show available modules:

```crystal
class Foo
  include  # ← would show all available modules
end
```

Currently only hardcoded `include` and `extend` are offered as class body macros.

### Constant Completion

Completion of constants defined in the project, filtered through the
current file's require closure (`addVisibleConstants`): same-file
declarations from live PSI, everything else from the constant index with
the result's prefix matcher pre-filtering names before any stub loads.
Private constants never leave their own file. Member constants after
`Foo::` enumerate the resolved owner's body with the same privacy gate:

```crystal
MY_CONSTANT = 42

x = MY_  # ← shows MY_CONSTANT
```
