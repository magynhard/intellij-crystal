# `require` Completion

Behavioral specification for Crystal's `require` statement and require-path completion.

## Language Model

`require` is a compiler keyword that accepts a string path:

```crystal
require "json"
require "./user"
```

The parser represents it as `CrystalRequireStatement`. Like the Crystal compiler parser, the plugin accepts `require` as a primary expression in every expression context. This keeps PSI structured even when the compiler later rejects the context.

Crystal permits `require` only at file scope. Compile-time macro controls may conditionally surround a top-level require statement. Semantic analysis rejects dynamic require expressions inside runtime control flow, postfix conditions, binary expressions, blocks, assignments, arguments, conditions, string interpolation, type declarations, `def`, and `fun`. Executing `require` inside macro interpolation or a macro-control directive is rejected as a macro execution error. Keyword completion also excludes macro-definition bodies, where generated source has separate completion requirements.

`require` may also be used as a method name after a receiver. A real method such as `def self.require(path)` is independent from the compiler keyword and remains available through normal DOT completion.

## Statement Completion

### Eligibility

The synthesized `require` statement lookup is offered when all of these conditions hold:

- The lowercase completion prefix matches `require`. An uppercase prefix such as `Req` does not match.
- The prefix starts an independent statement.
- The position is at file scope, including between top-level macro-control directives.
- The prefix is not preceded by `.`, `:`, or an unfinished argument/literal separator, ignoring whitespace, line breaks, and comments.

Valid contexts include:

```crystal
req<caret>

{% if flag?(:win32) %}
  req<caret>
{% end %}

foo; req<caret>
```

The statement lookup is not offered when the prefix belongs to a larger expression:

```crystal
Loader.req<caret>
loader.req<caret>
Loader::req<caret>
loader : req<caret>
loader = req<caret>
load(req<caret>)
if req<caret>
end

if flag?
  req<caret>
end

class Loader
  req<caret>
end

1.times do
  req<caret>
end

Loader.
  req<caret>

load(
  req<caret>
```

The receiver exclusions apply only to the synthesized statement lookup. If `Loader` defines a real class method named `require`, `Loader.<caret>` may offer that method with its method signature and normal method insertion behavior.

The synthesized lookup is the canonical bare `require` candidate. Local and indexed methods with the same name do not add duplicate bare candidates, including when a project defines a top-level `def require(path)`. Receiver completion remains independent.

### Presentation

The synthesized lookup uses:

- Lookup string: `require`
- Tail text: `(path)`
- Type text: none
- Method icon

### Insertion

Selecting the statement lookup:

1. Replaces the typed prefix with `require`.
2. Inserts ` ""`.
3. Places the caret between the quotes.
4. Opens path completion automatically.

The resulting document is:

```crystal
require "<caret>"
```

## Context Diagnostics

The parser always preserves a `CrystalRequireStatement`; invalid placement is reported by the `CrystalRequireContext` inspection instead of a generic `PsiErrorElement`.

Only the `require` keyword is highlighted. The path remains independently navigable and editable.

| Context | Diagnostic |
|---------|------------|
| Direct file scope, including between top-level macro-control directives | None |
| Inside `def` | `Can't require inside def` |
| Inside `fun` | `Can't require inside fun` |
| Inside a class, module, or struct | `Can't require inside type declarations` |
| Inside macro interpolation or a macro-control directive | `Can't execute Require in a macro` |
| Runtime control flow, blocks, assignments, arguments, conditions, and other nested expressions | `Can't require dynamically` |

## Static Dependency Collection

Require-aware analysis collects direct dependency paths from exactly one complete, interpolation-free double-quoted string literal in valid file-scope `CrystalRequireStatement` nodes. This includes requires conditionally surrounded by top-level macro-control directives. Parenthesized call argument lists containing macro-control directives remain structured PSI so parsing continues to later file-scope requires, including trailing stdlib wildcard dependencies. Adjacent or compound quoted expressions do not become dependency edges; escaped content inside the single literal remains valid.

Collection preserves source order. Requires rejected by the context inspection, requires executed inside macro directives, interpolated paths, and incomplete strings do not become dependency edges. An ordered length-prefixed fingerprint changes when a valid path is added, removed, reordered, or edited, but remains stable when unrelated method bodies change.

## Runtime Path Resolution

Require-aware analysis resolves edges without running the Crystal compiler and without scanning the
project. Every path whose filename starts with `.`, including `.hidden` and `.hidden.cr`, is relative
and starts at the requiring file's directory. Bare paths use compiler precedence:
the project's `lib/` root first, then the configured stdlib root. Exact candidates support both
`path.cr` and `path/path.cr`. For each root, lookup is deterministic and stops at the first existing
compiler-ordered form. Every filename is first tried with exactly one `.cr` suffix. A non-relative
nested path then tries shard `src` non-namespaced, shard `src` namespaced, ordinary directory-main,
shard non-namespaced directory-main, and shard namespaced directory-main forms, in that order. Bare
and relative paths instead try ordinary directory-main, followed by bare shard `src` only for a
non-relative path. Multiple existing forms are not ambiguous. Explicit nested `.cr` paths retain
their direct first candidate and still participate in shard expansion after the nested shard stem's
extension is stripped, exactly as Crystal 1.20.3 does.

The project-`lib/` precedence applies only to a physical project or shard forward traversal. The
entire traversal rooted at configured `prelude.cr` resolves bare exact and wildcard requires only
against that stdlib root. This provenance is inherited across every edge, including relative edges
that leave the stdlib directory; relative paths themselves still resolve from each requiring file's
directory. The same external support file may therefore have separate project and prelude graph
nodes with different bare-path results. A project `lib/string.cr`, `lib/int.cr`, or
`lib/indexable.cr` cannot shadow dependencies of `prelude.cr` or enter the globally shared prelude
foundation.

Top-level requires surrounded by macro-control directives are static graph edges regardless of the
active flags. Runtime, type-body, method, macro interpolation, and other dynamic requires are not.
Each entry's dependency closure is forward-only. Effective-source queries first select one
containing program entry as specified below; all files loaded by that entry share its declarations.
Independent programs are never merged through shared dependencies or previously visited files.

Terminal `/*` expands direct `.cr` children in stable path order. Terminal `/**` additionally walks
descendant directories in Crystal's sorted depth-first order: sorted direct files, then each sorted
directory recursively. Traversal is iterative and cancellation-aware. Dot-prefixed directories
are excluded before child enumeration, even for an explicitly named hidden wildcard target.
Dotfiles remain eligible; exact requires retain targeted file lookup. See
[Analysis Directory Scope](analysis-scope.md) for the project-wide indexing boundary. The project
root and every directory reached during traversal are canonicalized before safety checks or child enumeration;
canonical identities prevent duplicate alias and symbolic-link-cycle visits. A wildcard directory
whose canonical target equals or contains the canonical project root is skipped, including an initial
target symlink and a nested symlink inside an otherwise allowed target. Recursive `./**`, `../**`, and
deeper ancestor forms are therefore conservatively suppressed before any whole-project scan. Explicit descendant directories such as
`src/extensions/**` remain supported. Each resolved wildcard records both its lexical target/watch identity and
its safe canonical target identity. Structural create, copy, delete, rename, and move events match either identity,
so changes made through a symlink alias or directly through an allowed external target invalidate the same owner.
Unsafe canonical identities that equal or contain the project root are never recorded. For unresolved exact and
wildcard targets, the longest existing VFS prefix is canonicalized and the unresolved segments are appended.
Native canonical-path lookup is restricted to the `file` VFS protocol. Synthetic
or non-local VFS paths retain their own filesystem identity and are never looked
up in `LocalFileSystem`; a `temp://` path must not become an unrelated Windows
drive-relative path. Watch paths use IntelliJ's system-independent `/` separators.
Wildcard targets retain both their lexical nearest-existing-parent watch and this canonical intended target, while
exact candidates retain both lexical and canonical intended paths. Resolution and structural-event matching use
both identities, so creation, deletion, rename, or move through an external symlink target takes effect immediately
without weakening the recursive traversal boundary. Exact candidates also record missing
and higher-precedence alternatives for the same reason. Require PSI edits, relevant required-file
content changes, stdlib-root changes, source-root changes, shard metadata changes, and relevant
`lib/` structural changes invalidate the affected cache scope. The next query rebuilds lazily; a
new matching wildcard file is therefore visible without restarting the fixture or IDE.

Static double-quoted paths are decoded before fingerprinting and resolution. Named Crystal escapes,
escaped quote/backslash/hash and other pass-through characters, one-to-four-digit octal values below
256, exactly two-digit hex, exactly four-digit non-surrogate `\uFFFF`, and one-to-six-digit valid
`\u{...}` codepoints separated by one literal ASCII space contribute their runtime string value.
Escaped newline continuations consume following ASCII whitespace, including when that whitespace ends
at the collected content boundary immediately before a PSI-validated closing quote. Interpolation and
invalid escape/codepoint sequences are excluded conservatively. Consequently, invalidation watches the decoded candidate
paths rather than the source spelling.

## Go to Declaration

Go to Definition (Ctrl+Click / Ctrl+B) navigates from a `require` statement to the required
file(s). The navigation target is the resolved `PsiFile`; the IDE opens it. Every position of
the statement navigates: the `require` keyword itself and every leaf of the string expression
(string literals and string escapes).

Resolution is delegated to the shared require infrastructure — `CrystalRequireCollector.extractStaticPath`
for the static path and `CrystalRequirePathResolver` for compiler-faithful file resolution — so
navigation, completion, and the require graph share one resolution semantics. There is no
separate path-expansion implementation for navigation.

Behavioral rules:

- **Relative requires** (`./user`, `../models/user`, `.hidden`) resolve against the directory of
  the file containing the `require` and open that single file when it exists.
- **Non-relative requires** (`json`, `kemal`, `kemal/helpers`) search the project `lib/` root and
  then the configured stdlib root, stopping at the first compiler-ordered existing form.
- **Wildcards** (`./models/*`, `./models/**`) navigate to all matching files. The IDE presents
  them as a multiple-target popup; results are ordered like the compiler's traversal.
- **A bare directory is never expanded** — `require "./models"` with no `models.cr` /
  `models/models.cr` reports "Cannot find declaration", exactly like the compiler rejects it.
- **Dynamic paths** (interpolated strings) and malformed strings are unresolvable: the handler
  returns no targets and the IDE reports "Cannot find declaration to go to" instead of guessing.
- **Unresolved static paths** (e.g. `require "./missing"`) return no targets.
- **Stdlib requires** navigate into the installed Crystal distribution's source files (e.g.
  `require "json"` opens `json.cr`); this works for files outside the project content and is
  gated on a detectable Crystal compiler in tests.
- **Hover** over a require string never opens a documentation popup: the documentation
  provider excludes `PsiFile` targets when delegating to the declaration handler.

## Path Completion

Path completion is active only when the caret is inside the string expression of a `CrystalRequireStatement`. Other string literals retain normal string-completion suppression.

The typed path prefix is the document text between the opening quote and the caret.

### Mode Selection

The first path character selects the lookup mode:

| Prefix | Mode | Search roots |
|--------|------|--------------|
| Starts with `.` or `/` | Relative | Directory containing the current Crystal file |
| Empty or any other character | Shard/stdlib | Project `lib/` and configured Crystal stdlib roots |

### Relative Paths

Relative mode supports `./`, `../`, dot-prefixed filenames and directories, nested directories, and
partially typed path segments.

Candidates are:

- Directories whose names match the current segment.
- `.cr` files whose base names match the current segment. Once the segment contains an explicit
  extension prefix, completion retains and inserts the full `.cr` name.

The current file and non-Crystal files are excluded. Dotfiles and hidden directories are shown only
after the current segment starts with `.`, keeping ordinary listings uncluttered while allowing Crystal's
dot-prefixed relative paths. File lookup names normally omit the `.cr` extension; an explicitly typed
extension is preserved. Directory entries
display a trailing `/`.

Examples:

```crystal
require "./<caret>"
require "../models/<caret>"
require "./sr<caret>"
```

### Shard And Stdlib Paths

Shard/stdlib mode merges candidates from:

- `<project>/lib`, when present.
- Filtered source roots returned by `CrystalStdlibRoots` for the configured Crystal SDK.

Matching names are deduplicated across roots. Completion supports nested paths such as `json/parser`; each completed directory segment narrows the next lookup to that directory.

If a project library or stdlib root is unavailable, completion returns candidates from the remaining roots. Missing roots and unreadable directories do not fail the completion request.

### Shard Directory Presentation

Shard directories under project `lib/` complete differently from raw
directories, because a bare `require "kemal"` is the common case:

- A shard directory whose bare name resolves (`lib/<name>.cr`,
  `lib/<name>/<name>.cr`, or `lib/<name>/src/<name>.cr` — exactly the
  resolver's bare-name candidates) completes as the bare name with a
  file-style insert, so selecting it yields `require "kemal"` with no
  trailing slash. The user types `/` explicitly to descend further.
- A shard directory whose bare name does not resolve keeps the
  drill-down directory form.
- Below a shard (`require "kemal/<caret>"`), entries come from
  `lib/<shard>/src/<shard>/` plus flat `lib/<shard>/src/*.cr` files
  (minus the shard's own main file) — the namespaces a `kemal/...`
  require can actually address — instead of the raw layout (`src/`,
  `spec/`, `samples/`, …). Deeper segments walk `src/<shard>/` first,
  then flat `src/`, mirroring resolver candidate order. Shards without
  a `src/` directory keep the direct listing.

### Path Insertion

File selection replaces the currently typed path segment with the candidate's base name and leaves the caret after the completed path.

Directory selection:

1. Replaces the current path segment with the directory name.
2. Appends `/`.
3. Places the caret after `/`.
4. Opens completion again for the directory's children.

The insert handler preserves all path components before the current segment. It must not duplicate a selected segment:

```crystal
require ".<caret>"       # selecting src/ -> require "./src/<caret>"
require "./src/<caret>"  # selecting user -> require "./src/user<caret>"
require "json/pa<caret>" # selecting parser -> require "json/parser<caret>"
```

## Performance And Indexing

- Directory completion uses `VirtualFile` children and direct path resolution.
- Runtime completion never scans project files through `FileTypeIndex`.
- Stdlib resolution uses the project-scoped cached SDK path.
- Stdlib discovery captures a project-scoped generation, effective SDK path, and discovery-override
  frame before running outside the lock. Cache clears, SDK/root changes, and discovery-override ownership
  changes advance the generation. A result is published only if all captured identities remain current;
  stale, disposed, null, and failed discoveries cannot replace a newer SDK root.
- `CrystalRequireGraphService` reads remain strictly cache-only and never block read actions on
  `crystal env`. `CrystalStdlibResolver.scheduleBackgroundDiscovery` provides a coalesced, cancellable
  background discovery path (used during post-startup registration and after root refreshes) that
  publishes the discovered root and restarts `DaemonCodeAnalyzer` when transitioning from a cold cache,
  while cancelling stale in-flight attempts on SDK changes.
- `crystal env CRYSTAL_PATH` output is split with the current platform's `File.pathSeparatorChar`.
  Empty and relative entries are ignored. Absolute Unix, Windows drive-letter, UNC, and extended-length
  drive/UNC entries are recognized. Candidates remain compiler-ordered, but discovery selects the first candidate
  whose root or optional `src/` child contains `prelude.cr`; an earlier custom library root without the prelude
  cannot displace the stdlib foundation. Pure parser/selector tests inject file-existence checks and launch no process.
- Completion queries only the selected path roots and current directory level.
- The production require graph reuses every materialized node not marked dirty by
  a VFS content-change event without collecting its require fingerprint again.
  Cached closures maintain reverse ownership from each dependency node to exactly
   the closure roots that contain it. Cached forward closures and immutable entry
   snapshots are reused without recollecting requires. Entry membership uses those
   closures plus bounded ancestor companion lookups, not a project scan. Snapshot
   freshness is checked against contributing dependency versions. A content event
  marks only owning closures, plus the shared prelude foundation when applicable,
  as requiring validation; unrelated dirty nodes do not affect another root's
  fast path.
  Dirty nodes validate their fingerprint inside the query's existing read action.
  An unchanged fingerprint preserves node, closure, and effective-snapshot
  identity; a changed fingerprint publishes a replacement and invalidates reverse
  dependents before returning. Unsaved require edits remain covered by the PSI
  listener. Listenerless tests can explicitly select full validation instead of
  imposing unconditional PSI walks on production queries.

## Program Context (single-entry visibility)

Crystal gives every file of one compiled program the same global namespace:
`Reference.new(node, scope)` inside `Ameba::AST::Variable` sees the sibling
`Ameba::AST::Reference` declared in a file this file never requires — the
shared entry (or a glob require from an ancestor file) loads both. The
forward-only effective-source set under-included such program siblings and
starved type resolution of declarations living behind a shared entry.

Each query selects exactly one entry, deterministically and without using the
reverse-edge index to infer visibility:

1. Prefer the selected Crystal Run/Build/Spec configuration's existing `.cr`
   file if its forward closure contains the queried file. Files in the configured
   prelude foundation also belong to that program. Relative entry paths resolve
   against the configuration's working directory, just as execution does.
2. Otherwise infer a library entry from direct ancestor-directory companions,
   nearest first: `src/benchmark/ips.cr` tries `src/benchmark.cr`. A companion
   is accepted only if its actual forward require closure contains the queried
   file. Merely sharing a directory or namespace is insufficient. Lookup stops
   at the containing project content root or configured stdlib root; it never
   enumerates project files or scans possible callers.
3. If neither proves a containing program, use the queried file itself. Unselected
   run configurations, other shard targets, previously visited callers, and
   arbitrary sibling files are not added speculatively. Spec-directory runs and
   multi-entry builds are not inferred as one file-entry program.

The effective set is the selected entry's forward closure plus the configured
prelude closure. All consumers (inference, completion, navigation, documentation,
and inspections) use this shared immutable snapshot. Thus `Benchmark.memory`
inside `benchmark/ips.cr` sees the definition in its proven library entry even
on the first query; two executables sharing a helper never exchange declarations.
The library fallback is an inferred standalone library program, not a claim to
know which executable the user will compile. Select a matching Run configuration
to supply an explicit program context.

Entry selection and membership are rechecked on each query against cached forward
closures, independently of editor visitation order. Changing the selected
configuration or its file/working directory affects the next query and restarts
editor analysis. Require edits and relevant VFS changes use existing dependency
invalidation; removing a require also removes that branch from subsequent snapshots.
Old sessions retain their immutable snapshot. Reverse edges remain only for cache
invalidation. Cycles are traversed iteratively and remain bounded.

This does not evaluate compiler flags or macro expansion: the existing static
collector still includes file-scope requires under macro controls regardless of
the active branch. Custom preludes and custom compiler search paths are not
inferred from arbitrary command-line arguments or environment variables. Exact
single-entry membership is guaranteed within that documented static graph model,
not for every possible build configuration.

Two latent inspection gaps surfaced once kemal's program merged with its
dev-dependency shard (top-level `def public_folder(path)` / `def
logging(status)` / `def error(status_code, &block)` became visible from
config.cr):

- Arguments of macro invocations (`property app_name, … logging …`) are
  macro syntax. The argument-count inspection skips bare identifiers inside
  a call whose name matches a macro — macro existence is checked against the
  whole index because stdlib macros live outside the project content root.
- Proc-literal parameters (`->(context, error) { handler.call(context,
  error) }`) resolve as local declarations; the local-declaration walk
  checks the proc literal's parameter list before the enclosing
  method-boundary break.

## Verification Matrix

Automated coverage protects:

- Statement lookup discovery, lowercase matching, canonical deduplication, method presentation, and insertion.
- Valid statement contexts and invalid expression contexts.
- Exclusion from runtime control flow, blocks, type declarations, `def`, `fun`, and macro definitions.
- Structured PSI without `PsiErrorElement` for nested require expressions.
- Context-specific compiler diagnostics on the `require` keyword.
- Require tokenization and diagnostics in string and macro interpolation.
- Real methods named `require` after DOT.
- Multiline receiver and unfinished-argument recovery contexts.
- Relative files, directories, parent traversal, and current-file exclusion.
- Project shard and stdlib completion.
- Multi-segment filtering and insertion without duplicated path components.
- Graceful behavior when optional roots are unavailable.
- Direct and recursive wildcard invalidation through lexical aliases and canonical external targets.
- Missing direct and recursive wildcard-directory lifecycle through canonical external targets.
- Missing exact shard-file create, rename, move, and delete lifecycle through a canonical external target.
- Prelude-root selection across custom roots, blank entries, optional `src/`, absent preludes, and Unix/Windows path forms.
- Platform-neutral Unix and Windows `CRYSTAL_PATH` parsing without subprocesses in unit tests.
- Go to Declaration on the `require` keyword and the string literal: relative file, subdirectory
  file, wildcard multi-target popup, bare-directory and missing-path suppression, interpolated
  path suppression, project-`lib/` shard resolution, and stdlib navigation (gated on an installed
  Crystal compiler).
- Suite-wide stdlib VFS root allowance surviving Application recreation between test classes.
- Program context: cold selected-entry and proven-library membership, exclusion of unrelated
  callers and independent programs, immediate context switches, require-branch removal,
  library-entry creation, immutable snapshots, and bounded 5 000-file cycles.
- Macro-call arguments are not measured as runtime calls; proc-literal parameters resolve
  as local declarations.
- Bare calls' parenthesis-free arguments count: `extractArguments` handles BOTH forms of
  `CrystalBareMethodCallExpression` — the paren `call_args` form and the bare argument list,
  whose heredoc headers are ordinary marker arguments (ameba's `as_node <<-CRYSTAL` as
  `Scope.new`'s only argument stays one positional argument for the `source` parameter).
- Block bodies of macro invocations (`properties do bin_path nil, as: String? end`) are macro
  data: `CrystalMacroContext.isInsideMacroCallBlock` recognizes a block whose owner call resolves
  to a macro (whole-index lookup — stdlib macros sit outside the project scope); the argument-count
  and type-check inspections skip their ordinary diagnostics there. Blocks owned by real methods
  keep diagnostics.
- The tight bracket after a dot-call method name binds as the receiver's index postfix:
  `identity.headers["Etag"], "gzip"` inside a parenthesized argument list yields TWO
  arguments of the enclosing call (`Kemal::Utils.etag_with_coding(etag, coding)` with both
  `etag` and `coding` bound), while the whitespace-separated array-comma form keeps
  counting a leading array plus the tail as bare arguments of the dot-call.
