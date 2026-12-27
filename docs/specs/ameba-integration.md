# Ameba Linter Integration

Behavioral specification for the optional Ameba integration: binary
resolution, diagnostics pipeline, overlap suppression, and build offer.
Rationale and research live in `docs/todos/ameba-integration.md` (local,
unversioned).

## Minimum Version

Ameba 1.7.0 or newer is required (`AmebaVersion.MINIMUM`). 1.7.0 rebuilt the
overlap-relevant rules on liveness analysis, improved issue locations, and
stabilized JSON output. Older binaries resolve to nothing: the integration
stays disabled (no diagnostics, no suppression, `--fix` reports the missing
binary) and the built-in inspections remain the fallback. Pre-releases sort
below their release (`1.7.0-dev` rejected); unparsable versions fail closed
with an "undetermined" warning.

Warnings surface in three places: a one-time project-open balloon (only when
linting is enabled), a shard.yml banner when the `version:` pin explicitly
excludes the minimum (`branch`/`commit`/`tag` pins cannot be judged and stay
silent), and a warning text in the settings next to the version label.

## Binary Resolution

`AmebaBinary.resolve(project)` returns the effective binary or null, using
only `java.io` stats and processes (safe off the read thread). Order:

1. Manual `amebaPath` from settings when set, valid (`ameba --version`
   exits 0 and mentions ameba), and meeting the minimum version. A
   set-but-invalid path resolves to nothing — no silent fallback, so
   misconfiguration surfaces.
2. Project-local `<project>/bin/ameba` when the project-root `shard.yml`
   declares an `ameba` dependency and the binary is executable, valid, and
   meets the minimum version (outdated project binaries fall through to
   system detection, mirroring broken binaries).
3. System `PATH` and known install locations (`AmebaDetector`), likewise
   gated on the minimum version.

There is no fallback executing `lib/ameba/bin/ameba.cr` through Crystal.
Results (including misses) cache per project, keyed by settings path,
candidate existence/mtime, and manifest mtime; settings apply clears the
cache.

## Settings

`CrystalSettings.State` carries `amebaEnabled` (default on with
auto-detect: whoever has a usable ≥1.7.0 binary or ≥0.2.1 `ameba-ls` gets
diagnostics, everyone else silently keeps the built-in fallback),
`amebaUseLanguageServer` (default on), `amebaLsPath` (empty = auto-resolve),
`amebaPath` (empty = auto-resolve), `amebaConfigPath` (empty = nearest
`.ameba.yml` walking up from the linted file to the project root), and
`amebaFixOnSave` (default off).
The "Ameba Linter" group in Settings | Languages & Frameworks | Crystal
edits all settings with Detect actions (checking project-local binaries,
`PATH`/known locations, and for `ameba-ls` the managed download directory),
a one-click "Download ameba-ls" action, an "Add as dev-dependency" /
"Build bin/ameba" action for the project manifest, and status/version labels.
Applying Ameba changes clears the binary caches, restarts the LSP client if
needed, and restarts highlighting without touching stdlib roots.

## Language Server Mode (`ameba-ls` >= 0.2.1)

When `com.intellij.modules.lsp` is present (optional fragment
`META-INF/crystal-ameba-lsp.xml`), `ameba-ls` (>= 0.2.1, `AmebaLsVersion.MINIMUM`)
handles live diagnostics and single-issue quick fixes (`Fix <Rule>`,
`Ignore <Rule>`) over `ameba-ls --stdio` whenever all of the following hold:

- `amebaEnabled` and `amebaUseLanguageServer` are both enabled.
- `amebaConfigPath` is blank (`ameba-ls 0.2.1` has no `--config` flag and
  always auto-discovers `.ameba.yml`).
- No explicit `amebaPath` CLI override is set without an explicit
  `amebaLsPath`.
- `AmebaLsBinary.resolve(project)` finds a valid binary meeting `>= 0.2.1`.

Binary resolution order for `ameba-ls`:
1. Manual `amebaLsPath` (fails closed — no silent fallback).
2. Project-local `<project>/bin/ameba-ls` (no `shard.yml` requirement).
3. System `PATH` and known installation locations (`AmebaLsDetector`).
4. Managed download under `<IDE-system-dir>/crystal/ameba-ls/<version>/`
   (`AmebaLsDownload`), installed only on explicit click of "Download ameba-ls"
   from official `crystal-ameba/ameba-ls` GitHub releases with SHA-256
   verification (when published) and binary validation before activation.

Because `ameba-ls --version` prints only the bare version string, identity is
verified via `--help` mentioning `"ameba"` whenever `--version` does not.

All non-diagnostic LSP features (completion, hover, navigation, formatting,
semantic tokens, symbols, rename, etc.) are explicitly disabled so the native
PSI stack stays authoritative. Standalone LSP intention actions
(`intentionActionsSupport = false`) are disabled so `LspIntention0..14` cannot
duplicate diagnostic quick fixes or bypass `.ecr` filtering.

When `ameba-ls` is active for a file, `AmebaExternalAnnotator` returns early
so diagnostics are never doubled. `AmebaInspection` (batch *Inspect Code*),
`AmebaFixOnSaveListener`, `AmebaFix` (`ameba --fix`), and `diagnosticAudit`
continue to use the `ameba` CLI unchanged.

### LSP Quick Fix Rules

- Messages are formatted as `<message> [Ameba: <rule>]` (matching CLI output).
- On `.cr` files, all `ameba-ls` quick fixes (`Fix <Rule>`, `Ignore <Rule>`)
  are preserved, and local `Lint/Syntax` fixes (`SingleQuoteToDoubleQuoteFix`,
  `EmptyCollectionTypeFix`) are appended where `ameba-ls` provides none.
  File-wide `AmebaFileFix` and duplicate `CrystalPrefixUnusedVariableFix` are
  omitted.
- On `.ecr` templates, all `ameba-ls` quick fixes (`Fix` and `Ignore`) are
  dropped because 0.2.1 applies edits unsafely on template offsets and would
  insert `# ameba:disable` comments into template output. Only the local
  `SingleQuoteToDoubleQuoteFix` is kept when anchored on an invalid quote.
- The `Ameba` inspection profile toggle gates both `shouldAskServerForDiagnostics`
  and `createAnnotation`.

### Optional Module Isolation

Core packages never import `com.intellij.platform.lsp.*` or
`org.eclipse.lsp4j.*`. All LSP code lives in `de.magynhard.crystal.ameba.lsp`
and communicates with core through the optional
`de.magynhard.crystal.amebaLspBridge` extension point registered solely in
`META-INF/crystal-ameba-lsp.xml`. In IDEs without `com.intellij.modules.lsp`,
the plugin stays fully operational on the CLI pipeline.

## Diagnostics Pipeline

- Live: `AmebaExternalAnnotator` (`language="Crystal"`). `collectInformation`
  snapshots the switch, scope gates, binary, config, and document text;
  `doAnnotate` runs `ameba --format json --stdin-filename <relative-path>
  [--config …] <absolute-path>` with the buffer on STDIN (30 s timeout);
  `apply` maps issues to ranges, dropping stale stamps and out-of-range
  positions. Files outside project sources, non-local, or non-Crystal files
  never run. Runner failures balloon at most once per project and error text
  (linking settings); findings (non-zero exit with issues) are success.
- Batch: `AmebaInspection` (short name `Ameba`, on by default, `WARNING`)
  implements `ExternalAnnotatorBatchInspection`; its `checkFile` runs the
  same pipeline synchronously. Disabling it in the profile stops live
  highlighting via the platform `ExternalToolPass` contract.
- Old binaries that reject `--format json` get one `flycheck` retry
  (range-less issues highlight one character).

## ECR Templates

`.ecr` files lint through the same pipeline with their raw text: Ameba
1.7.0+ translates them itself (`ECR.process_string`) and reports template
coordinates for code-tag findings (verified: `greeting` in
`<% greeting = "hi" %>` reports line 2, columns 4–11 — end columns are
inclusive, like TextRange conversion expects). Findings inside string
chunks may carry generated-code positions (no `#<loc>` markers there);
`--fix` stays disabled for `.ecr`. Injected Crystal fragments step aside
together with their host file (`AmebaSuppression` judges the top-level
`.ecr`), so tag findings are never doubled.
- Severity mapping is fixed: Convention → Weak Warning, Warning → Warning,
  Error → Error (mirroring RuboCop defaults; deliberately no IDE mapping
  table). Per-finding strength is controlled via `.ameba.yml` per-rule
  `Severity`, which flows through the JSON output into this mapping and
  stays consistent across IDE, terminal, and CI. Rule selection as well is
  `.ameba.yml`-only (deliberately no per-group or per-rule IDE toggles:
  single source of truth; muting via inline `ameba:disable` or `Excluded`).
  Annotations read
  `<message> [Ameba: <rule>]` and carry the
  explicit `ameba --fix` file action (saves the buffer, background task,
  refresh; never on typing).

## Fix on Save

Opt-in via "Run ameba --fix on save" in the Crystal settings (default off).
A `FileDocumentManagerListener.afterDocumentSaved` hook fires after the save
landed: gated on both switches, local `.cr` files, clean buffers (dirty
buffers are skipped — the next save retries), and project-source scope,
then reuses the explicit file fix (background task, refresh). `.ecr` is
excluded: `--fix` through generated-code positions proved unreliable on
templates (verified against 1.7.0), while read-only diagnostics still flow
for them. No loops: disk writes refresh without save events, and a second
run finds nothing to correct.

## Fix Outcome

Success is judged by file change, not exit code: `ameba --fix` re-reports
corrected issues and exits non-zero even when it fixed everything
(verified: `[Corrected]` plus "1 failure"). File changed means applied
corrections (remaining issues reappear as diagnostics); non-zero exit
without change and with error output means real failure; non-zero exit
without change and empty stderr means the run worked but had nothing
correctable (e.g. syntax errors) and surfaces a general info instead of a
progress dump. Balloon output is stripped of ANSI
color escapes (Ameba colorizes even piped output).

## Single-Site Local Quick Fixes (vs. File-Wide `--fix`)

Ameba's CLI `--fix` operates on an entire file rather than a single diagnostic
location. Whenever the plugin provides a dedicated single-site local quick fix
for a finding, `AmebaExternalAnnotator` and `AmebaInspection` attach **only**
that local fix and omit `AmebaFileFix` so `Alt+Enter` modifies only the targeted
construct (undoable in one step, without touching unrelated lines). Findings
without a dedicated local fix continue to offer `AmebaFileFix`.

### Single-Quote Quickfix

Ameba offers no correction for char-literal syntax errors, so annotations
with a syntax rule (`Lint/Syntax`, any prefix) anchored on a `'`
carry "Convert single quotes to double quotes" (same popup,
Alt+Enter, plus batch quickfix). Only *invalid* literals convert — a valid
single char (`'a'`, `'\n'`) is left alone (type change, not a fix).
Escapes pass through, `"` becomes `\"`, `#{` becomes `\#`, a trailing lone
backslash is dropped; unterminated literals close at end of line only when
nothing but whitespace follows (code is never swallowed into a string).

### Empty-Collection Quickfix

Empty `[]`/`{}` findings likewise carry no correction, so syntax-rule
annotations on an empty, untyped literal offer "Add collection
type annotation": inserts ` of `, places the caret, and opens completion
restricted to classes (same candidate set as type annotations — no locals,
no `require`, no constant scan). In the hash chain, confirming a class
inserts ` => ` and immediately reopens completion for the value type.
Verified against the literal PSI shape (blocks never qualify); `.ecr`
excluded like `--fix`.

### Unused-Variable Prefix Quickfix

`Lint/UselessAssign`, `Lint/UnusedArgument`, and `Lint/UnusedBlockArgument`
findings whose exact highlighted range is a plain lowercase Crystal identifier
not already starting with `_` carry the plugin's local
"Prefix `<name>` with `_`" fix (`CrystalPrefixUnusedVariableFix`), matching
the identical fix offered on `CrystalUnusedVariableInspection` when Ameba is
inactive. This preserves any RHS side effects while silencing the warning at
that single location without invoking file-wide `ameba --fix`.

## Overlap Suppression

`AmebaSuppression.isActiveFor(file)` (enabled + active `ameba-ls` or resolvable CLI binary + Crystal
project source, ECR judged by host) gates four inspections to empty
visitors: `CrystalUnusedVariableInspection` (owned by `Lint/UselessAssign`
et al.), `CrystalColonSpacingInspection` (owned by `Lint/Formatting`),
`CrystalSingleQuoteStringInspection` and `CrystalEmptyCollectionInspection`
(both owned by `Lint/Syntax`, verified against compiler 1.21 and Ameba
1.7.0: same rule, message, and position). Suppressed diagnostics lose
their ranges (Ameba reports points) and the "Add type annotation"
quickfixes while Ameba is active. Everything else (types, arity, resolution,
requires, shards) has no Ameba counterpart and always runs.

## Build Offer

When `shard.yml` declares Ameba but `bin/ameba` is missing/unusable, an
editor banner over the project-root manifest and a one-time project-open
balloon offer the explicit opt-in build — never silently. `shards build
ameba` with a declared `ameba` target, otherwise
`crystal build -o bin/ameba lib/ameba/bin/ameba.cr`; once per project,
cancellable, tree refresh on success. The build ensures `bin/` exists first
(neither `shards build` nor the linker creates the output directory).

A failed build keeps the compiler output in the balloon and additionally
offers "Update Ameba and rebuild" whenever the manifest declares an `ameba`
dependency and `shards` is available: the locked revision may predate an
upstream fix, so `shards update ameba` (only that pin, nothing else) runs
and rebuilds automatically once on success. A chained failure only re-offers
the action — no retry loop. The hint promises no fix; direct crystal builds
without a shards binary keep the plain error balloon.

## Install Offer

When linting is enabled but no usable binary resolves anywhere and no
version problem owns the case, a project-open balloon and a shard.yml
banner (`NotDeclared` state) offer one-click installation as a dev
dependency: minimal textual manifest additions (`development_dependencies`
entry pinned `~> 1.7.0` plus `ameba` build target, undoable, never a
re-dump), then `shards install`, then the build above — per step reported,
cancellable, tree refresh. Without any `shard.yml` only the global-install
docs link is offered (no `shards init` automation). Both surfaces respect a
per-project dismissal flag and require a Crystal project; the banner path
uses settings, file stats, and dismissal only (no processes on the EDT).

## Deliberately Deferred

- One-shot manual action ("Run Ameba, Lint only, on file") without
  persistent divergent state, if focused runs are ever requested.
- File size as an extra binary-cache signal, if same-mtime swaps ever bite.
