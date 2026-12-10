# Headless Programmatic Diagnostic Audit (external projects)

How the plugin's full editor diagnostics are run autonomously — without opening a GUI IDE,
RubyMine installation, or commercial `rubymine.key` license — against arbitrary external Crystal
projects (kemal, shards, crystalline, stdlib trees) to find false positives, resolution gaps,
annotator issues, and parse errors in bulk.

## Commands & Options

```bash
scripts/crystal-inspect-audit.sh <project-dir> \
  [--subdir <relpath>] \
  [--output <dir>] \
  [--crystal <path>] \
  [--no-ameba] \
  [--include-platform] \
  [--include-parse-inspection] \
  [--fail-on none|error|warning|any]
```

Or invoke the underlying Gradle task directly:

```bash
./gradlew diagnosticAudit -PcrystalAuditRoot=/path/to/project \
  [-PcrystalAuditSubdir=src] \
  [-PcrystalAuditReportDir=/path/to/out] \
  [-PcrystalAuditCrystalPath=/path/to/crystal] \
  [-PcrystalAuditAmeba=true|false] \
  [-PcrystalAuditIncludePlatform=true|false] \
  [-PcrystalAuditIncludeParseInspection=true|false] \
  [-PcrystalAuditFailOn=none|error|warning|any]
```

### Exit Codes (`scripts/crystal-inspect-audit.sh`)

- `0`: Audit completed cleanly and `--fail-on` threshold was not exceeded.
- `1`: `--fail-on` threshold exceeded or the underlying `diagnosticAudit` runner failed.
- `2`: Invalid CLI arguments, missing/invalid `<project-dir>`, or an explicit `--crystal <path>`
  that does not exist or is not executable. (When `--crystal` is omitted and no `crystal` binary is
  found on `PATH`, the runner logs `crystal: not found (stdlib skipped)` and runs a stdlib-free
  audit rather than failing.)

## Mechanism

- **Headless IntelliJ Platform `DaemonCodeAnalyzer` runner (`CrystalDiagnosticAuditTest`)**:
  - Backed by the `diagnosticAudit` `intellijPlatformTesting.testIde` task in `build.gradle.kts`,
    running against the provisioned `intellijIdea` distribution (`NO_FS_ROOTS_ACCESS_CHECK="true"`,
    `maxParallelForks = 1`, `maxHeapSize = "4g"`).
  - The external audit method `testRunExternalProjectAudit` is gated strictly on
    `crystal.diagnostic.audit.enabled=true` (set only by `diagnosticAudit`), so ordinary
    `./gradlew test` runs execute only the synthetic self-tests in `CrystalDiagnosticAuditTest` and
    never touch external projects.
- **Project opening, roots, and settings lifecycle**:
  - `scripts/crystal-inspect-audit.sh` resolves `<project-dir>`, `--output <dir>`, and
    `--crystal <path>` to canonical/absolute paths before `cd` into the repository root.
  - `CrystalDiagnosticAuditTest` opens the canonicalized `targetRoot` via `ProjectManagerEx.openProject`
    so `project.basePath` matches `VfsUtil.isAncestor` and `CrystalInspectionScope.isUnderShardLibDir`.
  - Pre-existing `.idea/` directories are preserved (`hadIdeaDir`); newly created `.idea/` directories
    in writable targets without prior `.idea/` are cleaned up in `finally`.
  - If the opened project has no modules/content roots, a temporary `.iml` module is created and
    `targetRoot` is attached as its content root (plus `spec/` as a test source root when `shard.yml`
    is present) so `ProjectFileIndex.isInContent` and `StubIndex` behave identically to a real IDE session.
  - `CrystalSettings` (`crystalPath`, `amebaEnabled`) is applied **before** clearing
    `CrystalStdlibResolver` and `AmebaBinary` caches, attaching missing stdlib roots via
    `CrystalStdlibLibraryRegistrationActivity` + `CrystalStdlibIndexRefresher`, and waiting for smart mode.
- **Dynamic inspection profile configuration**:
  - Iterates `ProjectInspectionProfileManager.getInstance(project).currentProfile.getAllTools()`
    dynamically (no hardcoded tool list).
  - All Crystal-owned inspections (`groupDisplayName == "Crystal"`, `shortName.startsWith("Crystal")`,
    or `shortName == "Ameba"`) retain their `enabledByDefault` state (`CrystalParseError` stays
    disabled by default unless `--include-parse-inspection` / `-PcrystalAuditIncludeParseInspection=true`
    is passed, because `DaemonCodeAnalyzer` already captures filtered `PsiErrorElement`s directly).
  - Non-Crystal platform inspections (SpellChecker, Grazie, RegExp, YAML, etc.) are disabled unless
    `--include-platform` / `-PcrystalAuditIncludePlatform=true` is passed.
- **Full editor pass execution**:
  - Opens a real headless `Editor` for each eligible file (`*.cr`, `*.ecr`, and project-root `shard.yml`),
    runs `DaemonCodeAnalyzer` (`GeneralHighlightingPass`, `LocalInspectionsPass`, injected-language
    passes for `<<-CRYSTAL` / ECR / RegExp, and `ExternalToolPass` for `AmebaExternalAnnotator`),
    waits for external annotators (`waitForExternalAnnotators`), and collects all `HighlightInfo`s at
    `HighlightSeverity.WEAK_WARNING` and above (capturing `ERROR`, `WARNING`, `WEAK_WARNING` while
    excluding `INFORMATION` syntax coloring).
  - Captures `SyntaxError` (`PsiErrorElement` filtered by `CrystalHighlightErrorFilter`),
    `CrystalAnnotator`, `CrystalUnionContinuationAnnotator`, `AmebaExternalAnnotator`, all 15
    default-enabled Crystal inspections (including `CrystalUnresolvedName`, `CrystalArgumentCount`,
    `CrystalTypeMismatch`, `CrystalUnusedVariable`, `CrystalShardDependency`), and injected Crystal
    findings (`injected=true`).
- **Deterministic outputs in `<report-dir>`** (default `build/reports/diagnostic-audit/<sanitized-name>`):
  - `report.txt`: metadata header (target path, git revision or `not-a-git-worktree`, plugin version,
    Crystal version, stdlib path, files audited, counts by severity and category, elapsed ms) and
    sorted findings (`<path>:<line>:<col>: [<SEVERITY>] [<category>] <message>`).
  - `diagnostics.tsv`: tab-separated `path`, `line`, `column`, `severity`, `category`, `injected`, `message`.
  - `diagnostics.json`: structured JSON `{ "metadata": ..., "summary": ..., "diagnostics": [...] }`.

## Target preparation and trust boundary

- Use a trusted, disposable checkout. Install its locked runtime and development dependencies
  (`shards install`) before starting; dependency installation can execute third-party hooks and must
  not happen for an untrusted target or in an environment exposing unrelated credentials.
- Both Git worktrees and non-Git directories are supported.
- Run the external parse preflight before interpreting diagnostic output when checking raw parser health:

  ```bash
  ./gradlew stdlibParseAudit -PcrystalCorpus=external -PcrystalStdlibRoot=/path/to/project
  ```

  Require zero `PsiErrorElement`, or record an explicit known baseline when zero is not yet achievable.
- File traversal skips symlinks (`VFileProperty.SYMLINK`, preventing cycles on `shards install`
  `lib/<shard>/lib -> ..` links), skips dot-prefixed directories at every depth, and excludes
  `<root>/lib/` when a root `shard.yml` is present (mirroring `CrystalInspectionScope` while keeping
  `lib/` indexed for require/type resolution).

## Semantics and limits

- Gradle's `testIde` task shares `build/idea-sandbox` as a single-instance directory; `diagnosticAudit`,
  `stdlibParseAudit`, and `runIde` must not run concurrently against the same checkout.
- `report.txt`, `diagnostics.tsv`, and `diagnostics.json` are deduplicated by
  `(path, line, column, severity, category, injected, message)` and sorted deterministically.
- `CrystalUnusedVariable` and `CrystalColonSpacing` / `CrystalSingleQuoteString` / `CrystalEmptyCollection`
  suppress themselves automatically when Ameba (`>= 1.7.0`) is enabled and resolved, matching live
  editor behavior; pass `--no-ameba` to audit strictly with built-in inspections.
- Historical audit logs below predate the replacement of the legacy RubyMine offline `inspect` script
  and are retained for reference.

## Findings from the first kemal audit (0.2.8-dev build, 2026-08-31)

- `spec/event_stream_spec.cr` (the reported `Response.new(io)` case) is clean
  — the type-shaped macro argument fix works in the real IDE.
- New false-positive classes (tracked in `TODO.md` for follow-up work):
  1. `spec/run_spec.cr:54` — "Too many arguments: expected at most 0, got 1"
     on `(Time.monotonic - start).total_milliseconds`.
  2. `src/kemal/helpers/exception_page.cr:16-23` — `new(...)` with 10
     arguments inside `def self.new` checked against a ≤2-argument pool; the
     real target is the ExceptionPage shard's macro-generated constructor.
  3. Eight × `Missing required argument(s): 'status_code'` on
     `env.status(:not_found).json(...)` chains (response_helpers/helpers
     specs) — the argument likely binds to the chain tail instead of
     `status`, or the wrong overload wins.
  4. `spec/static_file_handler_spec.cr:143` — a regular call resolved against
     lib-fun parameters (`'pointer', 'closure_data'`).

The 2026-09-05 audit after the pointer-shaped macro-argument and indexed-value
flow repairs reports 18 Crystal findings: 17 argument-count findings and one
type mismatch. The former `static_file_handler_spec.cr` lib-fun false positive
no longer reproduces; the other three classes above remain.

## Findings from the kemal re-audit (0.2.8 build, 2026-09-17)

Target `kemalcr/kemal @ be453d6` with locked shard deps installed, parse
preflight green (458 files, 0 errors). Result: 418 Crystal problems in `.cr`
files plus 26 filtered non-`.cr` noise — a count jump explained entirely by
scope, not regressions: this run covers `lib/` dependency specs (notably
ameba's), whose `<<-CRYSTAL` samples intentionally contain invalid code.

- All four previously documented false-positive classes are gone: no
  `run_spec` monotonic finding, no `status_code` chains, no
  `static_file_handler` lib-fun case, no `exception_page` constructor case,
  and no type-mismatch findings at all.
- `CrystalUnusedVariable` (334): all inside `lib/ameba/spec` sample code
  (specs for lint rules intentionally declare unused vars, e.g. `a = 1` in a
  `<<-CRYSTAL` sample) plus 5 in `exception_page.ecr` (see below). Zero in
  kemal's own `src/` and `spec/`.
- `CrystalParseError` in `.cr` files (~86): all inside ameba spec samples —
  intentionally invalid fragments (`if (); end`, `()`), non-ASCII identifiers
  under test (`space_👾`), `# ^^^ error:` annotations, and `%`-fragments.
  Zero in kemal's own `.cr` code.
- `CrystalArgumentCount` (1): the already-tracked
  `excessive_allocations_spec.cr:10` (`"Alice".chars.each(arg)` in a sample
  with undefined `arg`; `each` takes no positional args, so the finding is
  arguably correct). Traced, not actionable — TODO item closed accordingly.
- `CrystalColonSpacing` (2): true positives per `crystal tool format`
  ("space required before colon in type restriction" on `&on_message:
  Callback`), but inside abstract-def samples — validates the inspection,
  no action.
- Genuine follow-up family: `lib/exception_page/.../exception_page.ecr`
  (17 parse + 5 unused-var) and kemal's `spec/asset/hello_with_content_for.ecr`
  (1 parse) — block-form `content_for ... do` and HTML/code interleave exceed
  current ECR support. Real shipped/spec-asset templates, tracked in TODO.md.

Note on running the audit at all: the `lib/<shard>/lib -> ..` symlinks that
`shards install` leaves behind trip the target snapshotter's directory-cycle
guard; they were moved aside for the run (nothing requires through them) and
restored afterwards with a clean worktree.

## Finished-hook declaration audit (2026-10-29)

Target: `elbywan/crystalline @ a5f6f1bb9d55decf507138da7b2c47628ee15328`,
with locked runtime and development dependencies (`lsp 0.1.3`, `sentry 0.5.0`).
RubyMine `RM-262.9437.192`, plugin dev version `0.3.1`. Inspection used an isolated
disposable checkout and IDE state; only the dependency installer's redundant
`lib/lsp/lib -> ..` and `lib/sentry/lib -> ..` links were temporarily moved aside
for the documented snapshot-cycle guard, then restored. No target source changed.

The parse preflight retained the previously established baseline: 151 files,
six files with one parse error each. The offline audit completed with:

| Inspection | `.cr` findings |
|---|---:|
| CrystalArgumentCount | 1 |
| CrystalParseError | 91 |
| CrystalTypeMismatch | 1 |
| CrystalUnresolvedName | 429 |
| CrystalUnusedVariable | 42 |
| Total | 564 |

Two findings in non-Crystal files were filtered. Offline parse findings include
injected Crystal samples in specs and are not comparable to the whole-file parse
preflight count. This is not a clean-project claim or a full triage of those findings.

`src/crystalline/controller.cr` has **zero findings**, including the formerly
reported `params` readers and the inherited `id` accessors. Separate focused tests
verify typed completion, hover, original-source navigation, and chained accessors;
the inspection audit does not exercise those UI actions.

An intermediate audit exposed non-idempotent cached-value results from comparing
newly parsed nonphysical PSI by object identity. Declaration views now compare by
source revision and have a parallel-computation regression. The final audit has no
such error. The bundled IDE still logs unrelated RegExp initialization and missing
non-Crystal inspection-description errors.

## Responds-to guard re-audit (2026-10-29)

Re-audited the same crystalline revision
`a5f6f1bb9d55decf507138da7b2c47628ee15328`, with the same locked runtime and
development dependencies and RubyMine `RM-262.9437.192`, after adding binding-scoped
`responds_to?` member guarantees on top of plugin source revision `0840e980`.
The disposable checkout, isolated IDE, and temporary dependency-symlink handling
followed the procedure above; target source remained unchanged.

The preflight baseline is unchanged: six parse errors in six of 151 files.
The target-content fingerprint also matches the preceding run.
The offline audit reports **563** Crystal findings in `.cr` files and two filtered
non-Crystal findings. Comparing inspection/file/line/description records with the
preceding 564-finding run, independent of output ordering, shows exactly one removal:

```text
CrystalUnresolvedName: src/crystalline/diagnostics.cr:28: Cannot find 'inner'
```

There are no added findings. Both `diagnostics.cr` and `controller.cr` have zero
findings. This validates the guarded exception-unwrapping case, not a clean-project
claim; the other findings and bundled-IDE log issues remain outside this change.

## Guarded-navigation index audit (2026-10-29)

The same target revision, locked dependencies, RubyMine build, and target-content
fingerprint were re-audited with stub version 23 and `CrystalTypeInheritorIndex`.
The parse preflight remains at six errors in six of 151 files. The inspection
record multiset is identical to the responds-to re-audit: 563 `.cr` findings,
two filtered non-Crystal findings, no additions and no removals. Both
`diagnostics.cr` and `controller.cr` remain free of findings.

The audit log contains no stub/PSI mirror mismatch, hierarchy-index failure, or
non-idempotent cache computation. The known RegExp text-attribute fallback-key
collision remains; depending on initialization order it can blame Crystal or the
bundled RegExp initializer. Missing bundled non-Crystal inspection descriptions
are also still logged. These pre-existing issues are not a clean-log claim.

Focused tests separately verify possible-target reference flags, exact-resolution
and rename/usage isolation, source/namespace constraints, and platform stub
serialization. A read-only reproduction using crystalline's actual call site and
the real compiler error-class hierarchy finds `TypeException`'s
`property inner : CodeError?`. The offline inspection audit does not exercise that
interactive navigation action.

The ordinary package build initially encountered an occupied development-sandbox
lock (`Only one instance of IDEA can be run at a time`). Packaging, including
`buildSearchableOptions`, succeeded using a temporary isolated `sandboxContainer`
set by an external Gradle init script; no build task was excluded and the running
development IDE was not stopped.

## Cross-file record index audit (2026-10-29)

Re-audited crystalline revision `a5f6f1bb9d55decf507138da7b2c47628ee15328`
with the same locked dependencies, RubyMine `RM-262.9437.192`, and target-content
fingerprint `3d1852b6314ac1858aa63995b6ec79be85ba5a9c5193346f8eb1b4612048b390`,
using stub version 24 and `CrystalRecordIndex`. The disposable target remained
unchanged. The external parse preflight retains its known baseline: six errors
in six of 151 files, including `lightweight/index.cr`'s recovered record field list.

The final offline audit reports **506** Crystal findings in `.cr` files and two
filtered non-Crystal findings. A multiset comparison by inspection/file/line/description
against the preceding 563-finding guarded-navigation audit finds **57 removals, all
`CrystalUnresolvedName`, and zero additions**. In particular, both reported cases
are gone:

```text
src/crystalline/lightweight/contracts.cr:45: Cannot find 'MethodInfo'
src/crystalline/lightweight/contracts.cr:178: Cannot find 'MethodInfo'
```

A separate read-only fixture reproduction used the actual `contracts.cr`, `index.cr`,
and `type_utils.cr` contents and verified that both references resolve to the real
record declaration at `index.cr:23`. The temporary machine-specific reproduction
was removed after validation; portable regressions cover cross-file annotations,
namespace boundaries, unavailable records, duplicate declarations, constructor
completion, and platform stub serialization.

Recovered record headers remain usable for type navigation, but a declaration file
with parse errors cannot certify its complete constructor field list. The audit
exposed truncated-signature false argument warnings during development; the final
parse-completeness gate and its edit-invalidation regression eliminate those warnings
without dropping the type-name binding. The 506 remaining findings and six preflight
errors are not a clean-project claim.

The final complete suite passes **2,979 tests**, with no failures, errors, or skipped
tests. Parser goldens are unchanged. Packaging, including searchable options, passed
in an isolated temporary development sandbox. The final IDE log has no stub/PSI
mirror, record-index, or cached-value idempotence failure. The previously documented
RegExp initialization/fallback-key and missing bundled inspection-description errors
remain; this is not a clean-log claim.

## Guarded assignment flow audit (2026-10-30)

Re-audited the same crystalline revision and locked dependencies with target
fingerprint `3d1852b6314ac1858aa63995b6ec79be85ba5a9c5193346f8eb1b4612048b390`.
`shards check` confirms dependency availability. The external parse preflight
retains the known six errors in six of 151 files; no parser sources changed.
The disposable checkout remained unchanged.

The offline audit reports **496** Crystal findings in `.cr` files and two
filtered non-Crystal findings. Compared by inspection/file/line/description with
the preceding 506-finding record-index audit, there are **ten removals, all
`CrystalUnresolvedName`, and no additions**. All three reported false
`Cannot find 'name'` warnings at `lightweight/definitions.cr:220`, `:230`, and
`:237` are gone, together with seven analogous warnings in `lightweight/inference.cr`.

Portable regression tests reproduce the three shapes with resolvable AST class
hierarchies. They cover `is_a?` refinement in later `&&` operands, assigned
`case` subjects, multiple type patterns, exact member navigation, genuinely
missing members, non-type patterns, reassignment, and expression/branch lifetime.
The complete suite passes **2,992 tests**, without failures, errors, or skips.

The first offline attempt exceeded the terminal's two-minute timeout; a fresh
run with a longer timeout completed successfully. The known bundled RegExp
initialization/fallback-key errors remain in its log. Neither the remaining
findings nor the parser baseline is a clean-project claim.

The follow-up completion reproduction inserts a new `target.` line directly after
`definitions.cr:219` in a fixture copy of the real project, with copies of the real
compiler syntax sources. It confirms that a duplicate `ASTNode#accept(visitor)`
between `ext/compiler.cr` and stdlib `syntax/visitor.cr` emptied the all-method
collection even though the receiver type was known. After signature-local
exclusion, actual IntelliJ completion offers `location`, `clone`, `at`, and
`at_end` again. Portable completion and hierarchy regressions retain this case,
including ancestor shadowing and strict named-resolution checks; the temporary
machine-specific reproduction was removed. The subsequent full suite passes
**2,994 tests**, without failures or skips. This interactive completion check is
separate from the 496-finding offline inspection result above.

## Grouped local bindings and read-site types (2026-10-30)

Compared commit `96337d33` with the grouped-binding/type-flow fixes against the
same crystalline revision `a5f6f1bb9d55decf507138da7b2c47628ee15328` in a disposable
checkout. Locked dependencies were copied from the installed checkout and
verified with `shards check`. The two shard convenience links `lib/lsp/lib -> ..`
and `lib/sentry/lib -> ..` were omitted from that copy because they form directory
cycles; source files and the original checkout were not changed. Both audit runs
confirm the same target fingerprint
`3d1852b6314ac1858aa63995b6ec79be85ba5a9c5193346f8eb1b4612048b390`.

The raw parse preflight retains **three errors in three of 151 files**. The
offline result improves from **477 to 472** Crystal findings in `.cr` files,
with two filtered non-Crystal findings in each run. Comparing inspection, file,
line, and description as multisets yields **five removals and no additions**:
`base_name` at `lightweight/query.cr:156` and `:498`, `existing` at
`lightweight/completion.cr:243`, and `first_indent`/`ind` at
`broken_source_fixer.cr:480`/`:597`. All are `CrystalUnresolvedName`.
The offline parser inspection also includes injected test snippets; its count
must not be equated with the raw source parse preflight.

A separate fixture copy of the real `query.cr` and relevant real stdlib sources
verifies **String** at both right-hand `base_name` reads, including the complete
documentation-provider hover path. The portable regressions retain the
`split(...).first?` chain, generic include/superclass substitution, grouped
truthiness, read-site hover, unrelated destructuring, reassignment, block-call
conservatism, and conflicting generic paths. The complete suite passes
**3,016 tests**, without failures or skips. The temporary machine-specific test
was removed. This is not a clean-project or clean-IDE-log claim.

The follow-up covers the grouped assignment target itself and the successful
`if` body, not only the next operand. Fixture copies of the same real sources
verify all six hover positions: assignment targets at `query.cr:156` and `:498`
show `String | Nil`; the right-hand operands at those lines and body reads at
`:160` and `:502` show `String`. The positive branch of a pure `&&` condition
inherits its source-ordered operand facts, while false/mixed branches and
shadowing remain conservative. Seven additional portable regressions bring the
complete suite to **3,023 passing tests**, with no failures or skips. Repeating
the external audit with the same fingerprint retains **exactly the same 472
findings** (multiset comparison: zero removals and zero additions), two filtered
non-Crystal findings, and the same three-error raw parse baseline.

## Predicate accessor completion and hover (2026-10-30)

Re-audited crystalline revision `a5f6f1bb9d55decf507138da7b2c47628ee15328`
in a disposable checkout with its installed locked dependencies (`shards check`
passes). This run includes the intervening equals-leading regex lexer fix and
keyword-named predicate accessor resolution, plus typed `getter?` / `property?`
signature views for completion and hover. It reports **452 Crystal findings**
and two filtered non-Crystal findings, compared with the earlier 472 total;
this is a combined-change result, not an isolated accessor-fix comparison.
There are no reported findings in `lightweight/semantic_tokens.cr`.

The raw parse preflight still fails on two existing dependency-source errors
in `lib/lsp/src/base/completion_item.cr` and `lib/lsp/src/ext/enum.cr`
(151 files parsed). The former third error in `semantic_tokens.cr` is gone
after the regex fix. The project is therefore not parser-clean overall.
Portable tests separately exercise actual IntelliJ completion immediately
after a `node.struct?` condition, predicate hover with `Bool` and nilable
`String?` return types, absence of plain readers, and instance/static mode.
The complete suite passes **3,034 tests**, with no failures or skips.

## Record field reader audit (2026-10-30)

Re-audited the same crystalline revision `a5f6f1bb9d55decf507138da7b2c47628ee15328`
and locked dependencies in a clean disposable checkout; `shards check` passes.
Record field-reader views now preserve the nested identity of
`Crystal::Token::DelimiterState#kind` across its separately written struct
reopening and through `token.delimiter_state.kind`.

The offline inspection result drops from **452 to 450 Crystal findings**, with
two filtered non-Crystal findings. A multiset comparison of inspection, file,
line, and description confirms exactly two removals and no additions: the
`Cannot find 'kind'` warnings at `signature_help.cr:296` and `:353` are gone.
The raw parse preflight retains the two known LSP dependency errors in
`completion_item.cr` and `ext/enum.cr` across 151 files; no parser sources changed.

Portable regressions additionally cover completion, typed hover, original-field
navigation, standalone and same-file records, require visibility, exact receiver
identity, static/instance mode, duplicate and macro-controlled records, and
unknown results for untyped readers. The complete suite passes **3,046 tests**
without failures or skips. The first full run exposed a stale record PSI captured
by a file-level cached-value provider; capturing the containing file instead
fixes it, and both the affected test class and subsequent full run pass.

The follow-up models `DelimiterKind` as an actual enum rather than a class with
a hand-written `heredoc?` method. Written enum members now supply compiler-style
predicate views. A separate integration test copies the installed real
`syntax/token.cr`, `enum.cr`, and their relevant base declarations unchanged
into a fixture. It verifies completion after `token.delimiter_state.kind.` in
both the `if` condition and postfix-`unless` forms, plus `heredoc?` resolution
and `Bool` hover. This test exposed inherited `Enum#to_{{name.id}}` methods
incorrectly suppressing the proven nearer predicate; fixed nonmatching prefixes
now preserve that target while matching and unrestricted names remain conservative.

The complete suite passes **3,058 tests**, with no failures or skips, including
the real-stdlib integration test on this machine. Repeating the external audit
on the same target revision retains **exactly the same 450 findings** (multiset
comparison: zero removals, zero additions) and two filtered non-Crystal findings.
The two known raw dependency parse errors are unchanged. Interactive completion
and hover are validated by the fixtures, not by offline inspection counts.

## Inspection performance regression audit (2026-11-01)

Investigated Inspect Code stalling at `crystalline.cr` on the same crystalline
revision `a5f6f1bb9d55decf507138da7b2c47628ee15328`. Thread snapshots from the
running development IDE showed inspection workers scanning the effective require
closure in `forgedClassDeclarations`, with multiple workers waiting on a parser
lock. Forge-index misses now remain misses; both positive and negative index
results are cached within the resolution session. A regression unloads dependency
ASTs after capturing the require closure and verifies that ordinary and missing
type queries do not load those unrelated trees again.

An intermediate audit also exposed a variable-flow `StackOverflowError` in
`lightweight/resolver.cr`: `elsif` condition analysis assumed its own successful
guard and re-entered flow resolution. Refinement now applies only on body entry
or after a proven earlier `&&` operand. The reentrancy guard uses PSI-position
identity and variable-name values rather than identity comparisons of fresh pairs.

The final isolated RubyMine audit completed in 456 seconds including plugin build,
scratch inspection enumeration, fresh indexing, and the entire project/spec sweep.
It retained **432 Crystal findings** and two filtered non-Crystal findings, with no
`StackOverflowError` in the IDE log. The raw parse preflight retains the two known
LSP dependency errors (`completion_item.cr` and `ext/enum.cr`) across 151 files.
This is a cold whole-project timing, not a measured interactive `src`-only timing.

## Bare predicate accessor reopening audit (2026-11-01)

Re-audited crystalline revision `a5f6f1bb9d55decf507138da7b2c47628ee15328`
in a new disposable copy with its locked dependencies installed. Bare accessor
references now use the shared exact hierarchy across require-visible reopenings,
and boolean defaults contribute `::Bool` reader views. Portable regressions cover
navigation, the full hover-provider pipeline, result inference, inheritance,
instance/static mode, unrelated namespaces, unrequired files, unknown initializers,
and duplicate declarations. The complete test suite passes.

The isolated audit reports **431 Crystal findings**, with two filtered non-Crystal
findings. A multiset comparison by inspection, file, line, and description against
the preceding 432-finding audit proves exactly one removal and no additions:
`Cannot find 'no_cleanup?'` at `src/crystalline/ext/compiler.cr:94` is gone.
Hover's `Bool` signature is verified by the portable fixture, not by audit counts.
The raw parse preflight retains the same two known LSP dependency errors across
151 files. The first inspection attempt reached the ten-minute tool timeout while
the full test suite was running concurrently; a standalone rerun completed.
The final log has no stack overflow or inspection execution exception; existing
RegExp/highlighter startup diagnostics and missing bundled SQL tool descriptions
remain platform noise.

## CompletionItem declaration preservation audit (2026-11-01)

Re-audited crystalline revision `a5f6f1bb9d55decf507138da7b2c47628ee15328`
and its locked dependencies in a disposable copy. The LSP source declares
`CompletionItem` after an `Enum.number` call block containing `def to_json`.
Supporting method declarations in call-block statement lists preserves the
following struct instead of losing it to the parser's error tail. These block
methods remain PSI input rather than indexed methods of the surrounding module;
stub version 26 rebuilds the affected indexes.

The pure parse preflight improves from two errors to **one error across 151 files**:
`lib/lsp/src/base/completion_item.cr` is clean, while the existing error at the
end of `lib/lsp/src/ext/enum.cr` remains. The isolated inspection audit improves
from **431 to 422 Crystal findings**, with two filtered non-Crystal findings.
A non-parser finding multiset comparison proves exactly nine removals and no
additions: all five `Cannot find 'CompletionItem'` warnings in
`lightweight/completion.cr` and all four in `workspace.cr` are gone. Parser-finding
locations are unchanged; some expected-token messages now also list method
declarations because the grammar accepts them in blocks. The final IDE log has
no stack overflow or inspection execution exception; the existing platform
RegExp startup and bundled SQL description diagnostics remain.

The parser golden has no `PsiErrorElement`, and portable tests verify indexing
of the following struct, exact navigation, the full struct-hover pipeline, and
absence of leaked block-method index entries. The first complete test run exposed
an old record-boundary test that incorrectly required every `def` in an ordinary
call block to be a parser error. A declaration-macro reproduction compiles with
Crystal 1.21.1; the corrected test instead verifies that the construct remains a
call block rather than a class body. The focused rerun and final **3,097-test**
suite pass.

The constructor-hover follow-up adds twelve full-provider regressions, including
`LSP::CompletionItem.new` with an `Initializer` hook. It presents the exact
constructor owner rather than `Any (Variable)`; macro-hidden parameters and return
types remain explicitly unproven. Ordinary struct/class/record constructors show
their known signatures and results. The full suite and plugin build pass. This
presentation-only follow-up does not alter constructor classification or inspection
execution, so the 422-finding audit above was not repeated and is not a hover test.

## Macro constructor result inference audit (2026-11-02)

Re-audited crystalline revision `a5f6f1bb9d55decf507138da7b2c47628ee15328`
with its locked dependencies in a disposable copy after adding constructor result
evidence from fixed hook headers. The complete LSP Initializer fixture retains
its inline conditional defaults and is tested together with the installed, real
JSON::Serializable source and core type declarations. Its `self.new(**args)` and
JSON's delegated allocation constructor both yield the exact constructed type.

An earlier simplified initializer fixture missed the need to keep the generated
private initializer body opaque. The complete fixture exposed that gap; the
lexer-guided projection now preserves source offsets and avoids evaluating the
field-generation controls. Positive and negative tests cover constructor and
variable hovers, member completion, direct chains, namespace binding, explicit
factory results, allocation/helper overrides, additional writes, opaque controls,
unrequired declarations, inherited-hook boundaries, source mapping, and edits.
The final suite passes **3,132 tests**, with no failures or skips.

The final isolated report (`20261102T062142Z-1578543`) retains **422 Crystal
findings** and two filtered non-Crystal findings. A full multiset comparison of
inspection, file, line, and description against the parser-fix baseline finds
zero removals and zero additions. The final log has no stack overflow or Crystal
inspection execution exception; existing RegExp startup and missing bundled SQL
description diagnostics remain platform noise. The pure parse preflight still
reports exactly the known `lib/lsp/src/ext/enum.cr:88` error across 151 files.
Argument/field checking for generated initializers remains deliberately incomplete;
the proven result type is shared without promoting that incomplete signature pool.
