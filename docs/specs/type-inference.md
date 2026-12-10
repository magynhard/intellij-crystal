# Type Inference

## Ownership

`de.magynhard.crystal.analysis` is the single owner of PSI-based type resolution. A
`CrystalTypeResolutionSession` returns either an ordered `CrystalTypeResolution.Known` set or
`Unknown`. Completion, expression inspections, PSI references, and legacy string APIs adapt this
result; they do not call each other to infer types.

Each session owns PSI memoization, method-return memoization and recursion guards, exact type and
method caches, and one cached `CrystalMethodHierarchy`. Runtime lookup uses `CrystalIndexService`
and never scans project files.

Forged-class lookup caches stub-index hits and misses per simple name within the
session. A missing forge-index entry never triggers a PSI walk over the effective
require closure: ordinary type queries must not parse unrelated dependency trees.
Variable-flow reentrancy is tracked by PSI-position identity and variable-name
value, so fresh lookup keys still detect an active lookup of the same binding.

Each session also captures exactly one immutable effective-source snapshot from its PSI context.
Neutral StubIndex candidate lists for types, named methods, and methods by enclosing type are
filtered against that snapshot before exact identity, hierarchy metadata, ambiguity, duplicate
signature, or completeness logic runs. The visible program consists of one selected containing
entry's forward transitive require closure and the configured prelude closure. Entry selection
prefers a matching selected Crystal Run/Build/Spec file, then a proven ancestor library entry,
then the current file itself (see `require.md`). Previously visited reverse dependents,
independent programs, and reopenings outside that context cannot affect resolution.

Consumers must construct sessions from the actual PSI location being analyzed. Completion passes
its completion position for both value and type-object receivers; a `Project` or project directory
is not a valid substitute because it has no file load context. Missing or incomplete effective
sources remain authoritative and do not trigger an all-project fallback.
Registered static finished-body views retain their lexical PSI location but
inherit the physical macro file's load context. Arbitrary nonphysical fragments
without source attribution still have no effective sources.

## Sequential Variable Flow

Variable lookup composes source-ordered PSI from the active lexical boundary to the use site. Each
statement produces a binding with provenance, fall-through, and exceptional states. Joins merge
only branches that reach the join. A reachable unsupported or unprovable path makes the merged
result `Unknown`; the resolver never picks the first reverse descendant assignment.

- Direct assignments replace the incoming binding.
- `if`, `unless`, `case`, ternary, postfix modifiers, `&&`, and `||` preserve every reachable path.
- Expression-position `return`, `break`, and `next` evaluate their ordered values and then terminate
  their path. Assignments in those values can reach rescue or other abrupt continuations but never
  leak into a later fall-through variable state, including logical, ternary, grouped, call-argument,
  and indexed-assignment RHS positions. Logical chains retain cumulative truthiness with `&&`
  precedence over `||`. Return exits propagate outward; break exits join the enclosing loop's outgoing
  state; next exits feed its subsequent iterations. A protected `begin`'s ensure body transforms its
  normal, exceptional, and abrupt continuations before they reach their destinations.
- Indexed assignments evaluate receiver/index components before the RHS. Compound forms add a
  potentially raising getter phase, every falling RHS path can reach a potentially raising setter,
  and `||=`/`&&=` also retain the path that skips the RHS. A postfix rescue handler receives the
  merged states from every reachable failure phase; a non-raising ordinary assignment does not
  make its rescue handler reachable.
- Destructuring assignments (`x, y = …`) evaluate every right-hand value first and then bind
  one variable per local target with assignment provenance. Comma-separated values map
  positionally (exact count modulo splat); array right-hand sides contribute their element
  type to every target because destructuring indexes; tuple right-hand sides resolve
  positionally; any other single right-hand side resolves through its indexed element type
  (`Array(T)` element, `Tuple(...)` positional). Splat targets collect the rest (`Array`
  from arrays, `Tuple` preserving order from tuples and multi-value right-hand sides).
  Count-mismatched multi-value forms, too-small tuples, and non-indexable single right-hand
  sides stay `Unknown`, as do indexed/member/macro targets as bindings. The whole
  multi-assignment expression evaluates to its last target's type.
- Loops include the zero-iteration incoming binding and every observed intermediate body binding.
- A protected `begin` records binding states at potential throw points. Rescue starts from the
  proven exceptional state, so a pure `value = "ready"` before a potentially raising call is visible
  in rescue. Call arguments are evaluated in source order, and the post-argument state is recorded
  at the enclosing call operation, so `consume(value = "ready")` exposes `String` if `consume`
  raises. If argument evaluation or an assignment itself may raise before establishing its result,
  that exceptional state remains `Unknown` instead of being narrowed by a later operation state.
  Else runs only after a normally falling-through body. Ensure transforms outgoing flow but does
  not become the protected expression's value.
- Method and block parameters are incoming bindings. External/internal parameter names use the
  internal body name.
- Statement-level typed local variable declarations (`x : T = expr` / `x : T`,
  excluding ivars/cvars/`self`) bind `x` in local reference resolution and
  variable flow with annotation provenance (`T`), evaluating `expr` first and
  invalidating prior `responds_to?` guarantees.
- Local variables and method/block parameters shadow same-named methods: when a
  `CrystalVariableReference` resolves to a local declaration or parameter,
  expression resolution never falls back to `resolveUnqualifiedCall` even if
  its inferred type is `Unknown`. Local variables stop at the nearest
  method/macro or file boundary. Block parameters shadow outer bindings only
  inside their block.
- Instance variables stop at the nearest class, module, struct, or enum. Nested and sibling types
  never inherit lexical instance-variable evidence from an outer type.

## Guard Narrowing

Parameter hover documentation uses the original read site's flow state even when
navigation resolves that reference to its parameter declaration. Guarded reads
display the narrowed type (including full generic and union types); reassignments
replace that type normally. Hovering the parameter declaration itself continues
to show its declared signature.

Branch conditions refine a local's or parameter's union for the branches they prove:
`if x` drops `Nil` (the `else` keeps only falsy members), `unless x.nil?` and the `else`
of `if x.nil?` drop `Nil`, `if x.is_a?(T)` replaces the state with `T` (the `else`
subtracts it from a known union), `case x when T` replaces it per arm (the `else`
keeps the remainder), conditional assignment (`if x = expr`) binds first, ternary
expressions (`cond ? then_expr : else_expr`) apply the same narrowing to `then_expr`
(true polarity) and `else_expr` (false polarity) without misreading nil-safe
indexing `[]?` as a ternary, and abrupt guards (`return "" if x.nil?`) narrow
the fall-through. Type-set guards stay syntactically
direct — bare variables, `.nil?`, and `.is_a?(Type)` only; binary conditions, negations,
method calls, `== nil`, loops, `in` patterns,
and macros keep the incoming type set. Reassignment inside a branch overwrites the refined
state like any other binding. Unrecognized or empty remainders keep the incoming state,
never an empty union. Exact receiver resolution consumes a single known non-nil
use-site type for locals and parameters before consulting declaration evidence.
An exact base-class parameter or constructor assignment must not hide a subtype
proven by `case ... when Subtype` or `is_a?(Subtype)`, including captured reads
inside a branch's block. Reassignment replaces that refinement, block parameters
shadow it, and sibling branches and code after the guard retain their own flow
states. This does not extend guard inference to other receiver shapes or permit
name-only fallback for unknown or ambiguous types.

`case target = expression` binds the subject before applying the same per-arm
type refinement as `case target`. The assigned value supplies the `else` and
unmatched state; an older binding cannot survive the subject assignment. Writes
inside an arm replace its refinement, and non-type patterns do not narrow it.

Within a pure `&&` chain, a direct `is_a?` guard refines the tracked local in
subsequent operands, including a chain used as a postfix `unless` condition.
Grouped standalone guards also use the existing direct-guard rules. Parenthesized
assignment guards (`(target = rhs).is_a?(Type)`, `(target = rhs).nil?`,
`(target = rhs).responds_to?(:m)`) evaluate `rhs` first, bind `target`, and apply
their guard narrowing to later `&&` operands and positive branches. Operands
are folded in order, so an intervening assignment replaces the refinement.
`x.is_a? T && y` parses the logical chain into the guard's own argument list,
so the proven type cuts before the top-level logical operator and the parser
shape never erases the refinement. An `elsif` branch refines its tracked
local through the clause's own condition at true polarity only when entering
the clause body, never while evaluating the condition itself. Later `&&` operands
inside a bare `is_a?` argument use the proven leading type check; its receiver
and type operand keep their incoming state. Previous members
of the chain already applied as false while descending from the `if`. Nilable
reader annotations (`T?`) keep the resolvable branches in inferred results
even when `Nil` has no indexed declaration. A written `include M` inside a
deterministic `%w` class forge ({% for %} class {{name.id}} … {% end %})
supplies the module edge for every expansion: the class stub stores the forge
`%w` names under a dedicated stub index, and the hierarchy treats that edge
as complete without executing any macro. Grouped local assignments
(`(base_name = candidate)`) also act as truthiness
guards: the later `&&` operand sees the assigned type without `Nil`. Ordinary
flow after the expression retains its nullable state. Hover must keep the
read-site PSI rather than jumping back to the grouped declaration and losing
that refinement. Unrelated multi-assignments preserve incoming types while
still evaluating their right-hand sides in source order.
The positive branch of a pure `&&` condition inherits the same source-ordered
facts because every operand must have succeeded. The false branch and mixed
`&&`/`||` expressions remain conservative; no positive fact leaks into sibling
branches or past a skipped assignment. Grouped write targets show the assigned
right-hand-side type before truthiness refinement (`String | Nil` for
`split(...).first?`), while later `&&` operands and the successful body see `String`.
`CrystalGuardedAssignmentFlowTest` covers crystalline's AST-variable lookup
patterns, actual missing members, exact navigation, and refinement lifetime.

A constant-path `when` pattern retains its written type name when it has no
indexed declaration, as with classes emitted by `macro finished`. This is guard
evidence, not a resolved declaration or macro expansion. Exact member consumers
must validate that name in the active source context and suppress lookup when it
is unavailable or ambiguous. A known flow type (including an unresolved guarded
name or a union) is authoritative: failure to obtain one exact identity must not
restore the original base-class parameter or an older constructor assignment.
Value, range, regex, and other non-type-shaped patterns do not supply such evidence.

Statically readable module `finished` hooks may supply actual declaration views
through the same captured session. Typed plain and query accessors supply shared method
signatures and lexically resolved result types, including across DOT chains.
A parenthesized accessor with an initializer block (`getter(x) { … }`) infers
the block's type only when the block is a single bounded-inferable statement
(`{ {} of Key => Def }`); other blocks keep the name-only reader, so no partial
evidence invents chains.
Eligibility, source mapping, cache invalidation, and conservative exclusions are
specified in [Static Finished Declarations](static-finished-declarations.md).

### Responds-To Member Guarantees

A direct guard on a bound local or parameter, `value.responds_to?(:inner)` or
`value.responds_to? :inner`, proves availability of that named member in the
positive branch — including bodies guarded by a postfix `if`/`unless` modifier
(`type.accept(self) if type.responds_to? :accept`, `x.sub_only if x.is_a?(Sub)`,
`x.upcase unless x.nil?`). `unless` else arms and surviving early-exit paths use the same
condition polarity. The accepted argument is exactly one plain literal method
symbol (`:name`, optionally with a `?`, `!`, or `=` suffix); strings, dynamic
arguments, malformed argument lists, repeated method-call receivers, and direct
instance/class-variable guards do not supply this proof.

These facts accompany the existing variable flow without selecting a concrete
subclass or changing its nominal type set. They are keyed by the tracked variable's
lexical binding scope, so block/proc parameters, rescue bindings, and loop variables
cannot borrow another binding's guarantee just because their names match.
Refinements and captured reads of the same binding retain its facts. Joins keep
only methods guaranteed on every reachable path for the same binding. A write
invalidates that binding's facts after evaluating the RHS, preserving facts about
other, shadowed bindings. Assignment-target hovers still describe the assigned
value; RHS reads use the preceding binding instead of recursively reading the
assignment's own result.

When exact member lookup finds no declaration but this flow fact proves the method
exists, the DOT resolver returns `Suppressed`, not an invented target. Missing-name,
arity, and type diagnostics cannot blame the nominal base or borrow an unrelated
implementation's signature. Concrete navigation and result typing still require
ordinary exact declaration evidence; the guard alone supplies neither a return
type nor a completion method signature. A separate
[Guarded Member Navigation](guarded-member-navigation.md) path can expose known
ancestor-verified declarations as non-exact navigation results without changing
that type-inference contract. `CrystalRespondsToGuardTest` covers the
crystalline exception-unwrapping shape and fact lifetime/identity boundaries.

## Expression Values

Scalar literals resolve to Crystal's default runtime types. Arrays, hashes, and tuples preserve
their structured rendered types, including ordered element/key/value unions. Unknown collection
members make the collection unknown.

Index reads resolve through the receiver's collection type: `Array(T)`, `Slice(T)`, and
`StaticArray(T, N)` yield `T`, `Hash(K, V)` yields `V`, `String` yields `String` for `Regex` or
`String` index arguments (or `Char | String` for mixed unions) and `Char` for integer/`Char`
indexes, and `Tuple(...)` yields the literal-indexed element when in bounds (the union of every
element for a dynamic index, and `Unknown` for out-of-bounds literal indexes). Range and
multi-argument `[]` reads first dispatch through exact, annotated `[]` overload return types
before falling back to compiler-proven container fast paths (`Array`, `Slice`, `String`); unsupported
containers such as `StaticArray[0..1]` stay `Unknown` rather than blindly returning the receiver
type. The nil-safe `[]?` postfix adds `Nil` to the element (`arr[i]?` is `T | Nil`, `s[/re/]?` is
`String | Nil`). Chained indexes (`matrix[row][col]`) resolve one step at a time. Collections
outside the name table (`Deque(T)`, the `Indexable` modules, and user types with their own
`def [](...)`) resolve the element through the shared exact call resolver's `[]` overload return
annotation, so no name-only guess is made. Unknown receivers and unsupported collections stay
`Unknown`; the resolver never falls back to the receiver type for an element read. An indexed
receiver seeds a following dot-call chain with the element type, so `lines[0].strip` and
`by_name["a"].value` resolve through the element's methods instead of degrading to `Unknown`.

Crystal's nilable shorthand `T?` is expanded to `T | Nil` while annotations, parameters, and return
types are parsed, so a nilable generic (`Array(String)?`) participates in element extraction and
union compatibility instead of staying an opaque pseudo-type name. A nilable collection indexed
without `?` still yields the non-nil element (the `Nil` union member is dropped by the element
mapping), and `arr[i]?` keeps `T | Nil`.

Conditional expression values merge only falling-through paths. `if`, `unless`, and `case` share
the same structured execution result, so a terminating arm contributes its return but not an
assignment value. Missing `else` paths contribute `Nil`. Every `elsif`, `when`, `in`, and rescue
path participates in source order; a reachable unknown path makes the result unknown.

Simple indexed assignments have the value of their RHS. Compound indexed assignments (both direct
and parenthesized) resolve the indexed getter first and combine it with the RHS through exact
semantics: `||=` merges non-nil element types with the RHS, `&&=` preserves `Nil` (and `Bool` when
applicable) alongside the RHS because Crystal expands `target[i] &&= rhs` through `[]?`, and binary
compound operators (`+=`, `-=`, `*=`, etc.) dispatch through the binary operator resolver (staying
`Unknown` when getter, RHS, or operator cannot resolve cleanly). Postfix `if`/`unless` adds `Nil`
for the skipped path, and postfix `rescue` merges the successful value with the handler value.
`alignof(T)` and `instance_alignof(T)` resolve to `Int32` alongside `sizeof` / `instance_sizeof` /
`offsetof`. Inherited generic module/superclass return annotations also substitute bindings through
implicit primitive superclasses (e.g. `Int32` → `Int` → `Number` → `Comparable(Number)`), and when
stdlib `primitives.cr` declares its numeric conversion loop (`struct {{num.id}}`), `CrystalStaticDeclarations`
synthesizes typed conversion signatures (`to_i`, `to_u`, `to_f`, `to_i8`–`to_u128`, `to_f32`, `to_f64`,
and `unsafe_chr` on integer primitives) for primitive numeric structs that lack explicit written defs.

Logical operators return values, not a fixed `Bool`:

- Always-truthy left operands make `left && right` return `right` and `left || right` return `left`.
- `Nil` and literal `false` take the inverse paths.
- `Bool` is mixed because it can represent true or false.
- Mixed `Bool`/`Nil` unions retain only reachable short-circuit left alternatives and include the
  right result only when the right operand can execute.

Equality and relational comparisons resolve to `Bool`. Spaceship `<=>`, regex
match `=~`, and not-match `!~` dispatch through the same exact overload
resolver: an applicable annotated overload decides the result (`String#=~` is
`Int32 | Nil`), while an unannotated or ambiguous overload stays `Unknown`
instead of a token-based boolean guess.

Overloadable arithmetic and bitwise operators dispatch exactly like method
calls (`left op right` binds as `left.op(right)`) with the flattened operand's
own postfix chain resolved before the dispatch (`Time.utc - date.to_utc` calls
`Time#-(Time) : Time::Span`, never a `to_utc` on the operator result). An
overload is applicable when one of its annotated parameter type sets
intersects the right operand's type set; the distinct merged return
annotations of all applicable overloads decide the result. Crystal's
precedence hierarchy selects the applied dispatch order, so
`a - b * c` types as `Moment#-(Offset)` when the multiplication returns
`Offset`. Receivers without any applicable overload degrade to `Unknown`
exactly like a crystal compile error; the compiler-imposed numeric primitive
family retains the plain-merging semantics for same-typed operands without
annotated overloads. Union-mixed or unresolvable operands stay unknown.

## Reachability And Returns

Statement analysis produces return types, an optional falling-through value, and `fallsThrough`.
An unconditional return stops its statement list. Conditional returns remain reachable alongside
fall-through paths. If every branch of an `if`, `case`, or protected body terminates, later returns
and implicit tails are unreachable and excluded.

Unannotated method results merge every reachable explicit return with the reachable implicit tail.
Comma-separated return values resolve as `Tuple(...)` in source order. For a postfix return,
assignments in those values belong only to the returning branch; the guard-false fallthrough
state includes effects from evaluating the guard but not from unevaluated return values.
Postfix rescue evaluates abrupt values before its handler and remains abrupt after a successful
handler; it never exposes a false fall-through path to a method's implicit tail.
Method-level rescue, else, and ensure use the same protected-body semantics as `begin`. Ensure
affects termination; its ordinary expression value does not replace the protected value. Direct and
mutual recursion terminate as `Unknown`, and completed method results are memoized per session.

## Type Identity And Hierarchy

Simple and relative qualified constants (without leading `::`) resolve by ordered
lexical identity: the nearest enclosing qualified candidate is checked first, then each
outer candidate, then the global identity (`Analysis::Visitor` inside
`Crystalline::Workspace` tries `Crystalline::Workspace::Analysis::Visitor`,
`Crystalline::Analysis::Visitor`, then `Analysis::Visitor`, across types, aliases,
superclasses, and forged edges). The first exact identity shadows later candidates.
Absolute references (`::A::B`) require their exact global identity. Generic roots are
normalized by one exact-root utility for receiver, superclass, include, and extend lookup.

`CrystalMethodHierarchy` is session-owned and caches exact declarations, methods by exact type,
edges, metadata, named results, and all-method collections. Named macro uncertainty is
name-sensitive: a controlled `hidden` method does not suppress unconditional `visible`, while an
interpolated unknown method name conservatively affects every named lookup. Macro interpolation in
a method body does not affect its method-name metadata. All-method completion is best-effort: it
omits macro-controlled methods and dynamically named methods while retaining every certain method.
Named lookup remains strict and incomplete when its requested name is uncertain. Hierarchy order is
direct declaration, reverse include/extend exposure order, then superclass traversal. Results carry
stable depth, precedence, exact receiver identity, receiver mode, and one shared canonical signature
key.

Named lookup filters the shared hierarchy while preserving name-specific completeness. The
all-method API remains incomplete for ambiguous hierarchy edges and cross-file duplicate metadata,
but not merely because an unrelated method name is macro-controlled.
When a complete hierarchy contains the same canonical signature in multiple
source files, all-method collection omits that signature and marks the result
incomplete while retaining unrelated methods. The omitted signature still
shadows ancestors, so completion cannot substitute an inherited implementation.
Named lookup remains strict for the conflicting method. This allows
`Crystal::ASTNode` completion even when a project reopens `accept(visitor)`.
Implicit-self methods take precedence. One exact top-level method remains a fallback only when the
implicit-self hierarchy has no candidate; ambiguous top-level overloads are unknown.

Crystal's compiler-imposed hierarchy is represented as neutral exact hierarchy edges. The stdlib
source never declares these superclasses, so they are implicit (verified against the compiler):
signed `Int8`/`Int16`/`Int32`/`Int64`/`Int128` and unsigned `UInt8`/`UInt16`/`UInt32`/`UInt64`/
`UInt128` inherit `Int` (the stdlib source declares no abstract `UInt`; `UInt32.superclass == Int`),
`Float32`/`Float64` inherit `Float`, `Int` and `Float` inherit `Number`, and
`Number`/`Struct`/`Enum`/`Bool`/`Char`/`Symbol` inherit `Value`, while `Value` and `Reference`
inherit `Object`. A `class` or `struct` declaration without a `superclassClause` inherits the
compiler-imposed base — `Reference` for classes, `Struct` for structs — so every resolved type
reaches `Object` and methods written inside a reopened `class Object` (e.g. `Object#to_json : String`
from `require "json"`, the target a bare `{…}.to_json` call dispatches to) are exposed to every
receiver for lookup, navigation, argument validation, and completion. User-defined `enum Status`
declarations inherit the `Enum` base (the compiler-imposed parent — NOT `Struct`; verified via
`Status < Enum`), so enum receivers reach `Enum` (to_s/hash/<=>) and through `Value` the `Object`
root (`{…}.to_json` from `require "json"`). An enum's `: Type` suffix (e.g. `enum Color : UInt8`)
is the underlying storage type and never treated as a superclass edge. `Object` itself stays the
hierarchy root: it receives no implicit edge and cannot self-loop. Modules cannot inherit and keep
no superclass. The implicit base edge degrades gracefully: when the base declaration (`Reference`,
`Struct`, `Enum`, `Value`, `Object`) is not indexed in the caller's require closure, the edge is
dropped and the type stays chainless but complete, exactly like a type without any hierarchy.
Traversal uses the same visited set as explicit hierarchy traversal and remains cycle-safe. The
edge contributes methods only when the parent declaration is indexed.

## Constructors

Constructor and record collision classification is neutral and shared by DOT targets and PSI
references. Ordered lexical candidates choose a record before a type at the same exact identity,
then continue outward only when that identity has neither. An exact class or struct combines explicit
`self.new` methods with the implicit `new` overloads forwarded to every `initialize`; only an empty
combined set yields implicit zero-argument construction. Modules and enums are unavailable;
abstract classes are rejected; macro-controlled or incomplete exact declarations are incomplete.
Multiple constructor methods remain a multi-target result. `CrystalDotCallReference.multiResolve()`
returns every exact overload for IntelliJ's navigation chooser, while `resolve()` returns a target
only when exactly one remains. The same polyvariant rule applies to regular static and instance
methods.
Implicit, record, and initializer-backed constructor expressions preserve the exact qualified
receiver identity as their instance result, including written generic arguments. Explicit
`self.new` factories use their actual declared or inferable return type instead of assuming
that every factory returns its owner. Multiple retained constructors must agree on that result;
unknown or differing results stay `Unknown`.
Record macro fallback remains a separate declaration path before normal type construction where
the call consumer supports records.

Fixed method headers in require-visible `included` and `inherited` hooks can contribute
constructor return evidence without executing macros. The entire hook projection must parse cleanly;
unconditional methods and an optional outer `verbatim do` envelope are supported. Dynamic
headers, conditional outer controls, generic hook owners, and unmodeled outer calls remain
opaque. Source-backed views are cached on the physical hook file, never stubbed or indexed.
Private/protected initializer bodies remain opaque: lexer-identified initializer headers are
projected to macro bodies without changing text length or source offsets. This handles LSP's
inline conditional default-value operators without expanding or recovering their generated code.

A constructor returning an allocated local (`instance = self.allocate`, initialization calls,
then `instance`) proves the concrete receiver type when no other writes, abrupt exits, blocks,
or overriding allocators intervene. A single fixed helper can carry the same proof; helper
cycles, multiple helper candidates, and written overrides invalidate it. This covers both
LSP's keyword constructor and JSON::Serializable's delegated constructor. Hooks that install
additional inherited hooks are not replayed as their original included hook on subclasses.

Constructor signature completeness and result evidence remain separate: macro constructors
retain `Incomplete` classification with known fixed headers, so their generated ivar/field
requirements do not produce guessed argument diagnostics. Their proven result is nevertheless
shared by constructor/variable hovers, assignment flow, completed-call completion, and exact
member chains. Missing or unprovable results never fall back to the constructor owner's members.

Record field readers participate in the shared exact method hierarchy, including
records with separate struct reopenings. A reader's simple declared type is
resolved at its original field, preserving nested namespaces in call chains.
Untyped fields and unsupported type shapes supply a reader with unknown result,
not an inferred `Nil` from the empty synthetic body. See
[Static Finished Declarations](static-finished-declarations.md#record-field-readers).

## Compatibility APIs

`CrystalTypeInference.inferType(...)` preserves pre-analysis behavior by evidence source:

- Typed parameter annotations return the first union arm with outer generic arguments removed.
- Assignment expression results return the full rendered type, such as `Array(Int32)`,
  `Hash(String, Int32)`, or `Int32 | Nil`.

Union-preserving completion and expression consumers use structured session results directly.
`CrystalExpressionTypeResolver` remains a nullable wrapper over neutral resolution for existing
inspection callers; unused union-preserving compatibility adapters are not retained.

Unsuffixed decimal, hexadecimal (`0x`), octal (`0o`), and binary (`0b`) integer literals retain
unsuffixed numeric metadata so compatibility checks can apply Crystal's literal autocasting rules.
An explicit integer suffix such as `_i64` or `_u16` clears that metadata and preserves the declared
type.

## Type Aliases

Type aliases (`alias Name = Target`) are indexed declarations in the alias index. The shared
type resolution session treats a name that resolves to no class as a possible alias: a single
require-visible alias with this exact (possibly qualified) name unwraps to its target's identity
(`Bytes` → `Slice`, project aliases alike), so DOT completion on the alias root offers the
target's static methods plus `new`, and chains after `Alias.new` or alias-annotated parameters
infer the target's instance methods. Generic arguments of the target drop, mirroring ordinary
type-name normalization. Alias-to-alias chains recurse with a depth guard; ambiguous targets
(multiple visible same-named aliases) and unresolvable targets stay unresolved with no
fallback. Aliases are offered as type-annotation candidates through the alias index (typed
"alias"), gated by the same require closure as classes; unnamed receivers still never fall
back to name-only matches. Library type aliases (`lib` bodies) and alias-target *referencing*
(such as `Bytes` element-type mapping of the unwrapped generic target) remain outside this
mechanism.

## Conservative Limits

- Completed-call overload selection is not argument-type-aware; multiple candidates
  are known only when the retained signatures agree on their declared return type.
- Instance-call return annotations substitute fixed owner type parameters through
  exact written include and superclass edges. Every path to the method owner
  must agree; conflicting instantiations, variadic/defaulted type parameters,
  unsupported paths, and method-local `forall` instantiation stay unknown.
  Parameter restrictions and method-body specialization are not substituted.
- A definitely block-free DOT call excludes overloads with a definitely required,
  non-nilable typed block parameter. Literal blocks, block passes, and optional
  blocks retain the conservative return pool; this is not argument-aware overload
  selection. All remaining overloads must have the same instantiated return type.
- Guard narrowing covers only syntactically direct guards (bare-variable truthiness, `.nil?`,
  conditional assignment, `.is_a?(Type)`, type `case`, abrupt guards), plus preceding
  direct guards within pure `&&` chains. Loops, mixed `&&`/`||` expressions,
  `== nil`, other complex booleans, `in` patterns, and macros
  keep the incoming state.
- Proc result inference is not modeled.
- Cross-file reopening precedence remains strict and incomplete when multiple relevant declarations
  inside the effective source snapshot have an order that the index cannot prove. Reopenings outside
  the current file's prelude-plus-forward-require boundary do not participate at all.
- Declarations outside the effective source snapshot are ignored rather than used to resolve an
  otherwise missing type or method.
- Nonphysical injected Crystal PSI has no exact Crystal caller file. It therefore receives only the
  configured prelude closure. Core literal methods remain available inside ECR, but project, shard,
  current-host, reverse, and sibling context is not inferred. An all-project fallback is forbidden.
- Variable-flow results are memoized per session and mutually dependent reads terminate as
  `Unknown` (reentrant computation is genuinely unknowable, like the existing
  Unknown-on-cycle verdicts) instead of recursing without bound.
- Qualified type names prefer the stub tree (no file parsing under the global lock);
  only qualified headers fall back to the PSI walk, which stays authoritative.
