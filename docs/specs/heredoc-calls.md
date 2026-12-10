# Heredocs in Calls — Marker Representation (v12)

## Summary

How heredoc headers (`<<-ID`) as call arguments are represented in PSI, how the
string bodies bind, and why this shape was chosen. Applies to parenthesized
calls, bare calls, dot-calls and grouped expressions alike.

## Real Crystal semantics (verified with `/usr/bin/crystal`)

- The header line declares ALL arguments and closes the call: the `)` after the
  last delimiter belongs to the call — the string bodies start on the NEXT line.
- Multiple heredocs in one call are valid:
  `assert_diff(<<-FIRST, <<-SECOND)` with two sequential bodies.
- Mixed forms are valid: `process_data(<<-INPUT, 42, <<-EXPECTED, true)`.
- The terminator (e.g. `CRYSTAL`) must stand ALONE on its line. Postfix chains
  after a body (`TEXT).upcase`) are INVALID — the compiler reports
  "Unterminated heredoc".

## Lexer (v12)

1. On `<<-ID` (also `<<-'ID'`): emit a `HEREDOC_START` MARKER token spanning the
   delimiter, enqueue `{id, raw}` into `pendingHeredocs`, and CONTINUE in
   `YYINITIAL` — the remaining header line lexes as ordinary code (commas,
   numbers, strings, further delimiters, the real `RPAREN`).
2. On the next `YYINITIAL` newline: if the queue is non-empty, poll it, switch
   to `<HEREDOC_BODY>` and emit the BODY-OPENER token (also typed
   `HEREDOC_START`, spanning the newline). Otherwise the ordinary newline path
   (incl. macro-body handling) runs.
3. `<HEREDOC_BODY>` consumes content until the line-start terminator matches
   the polled id; on success, further queued entries chain via
   `<HEREDOC_PREAMBLE>` (the newline after the terminator opens the next body).
   When the queue is empty, `heredocId` and `heredocRaw` reset before returning
   to `YYINITIAL`.
4. **Incremental relexing (`CrystalLexerAdapter`):** `CrystalLexerAdapter`
   implements `RestartableLexer` (`isRestartableState(state) == (state == 0)`).
   Whenever `CrystalLexer.hasActiveContextState()` is true (including non-empty
   `pendingHeredocs` or active `heredocId`), `getState()` sets `AUX_CONTEXT_BIT`
   so IntelliJ's incremental highlighter walks back to the nearest clean `0`
   boundary before the first `<<-ID` header instead of restarting mid-chain with
   an empty queue. Starting at state `0` resets all auxiliary lexer fields.

The old greedy `.+` fold (single second-START token containing the tail) and
the `HEREDOC_TAIL_CLOSE`/`HEREDOC_TAIL_MISC` experiments are REMOVED. The
`HEREDOC_START_LINE` state no longer exists.

## Grammar (Crystal.bnf)

- **Marker inside argument lists:** `private heredoc_marker ::= HEREDOC_START`,
  referenced from `literal` (thus reachable through `argument`, bare arguments
  and grouped expressions). A marker argument's `argument` node contains ONLY
  the `HEREDOC_START` token.
- **Bodies:** `heredoc_literal ::= HEREDOC_START content* [HEREDOC_END]` — the
  class name is kept so existing consumers (type inference "String", hover)
  continue to see `CrystalHerdDocLiteral` for bodies.
- **Attachment points:**
  - Parenthesized calls: `call_args ::= LPAREN NLS argument_list heredoc_bodies? NLS RPAREN`
    — bodies tile BETWEEN the list and the closer (the body opener IS the
    newline after the header line).
  - Bare/assignment statements: `[heredoc_bodies]` suffix on
    `expression_statement` and `assignment`.
  - Bodies interrupting a comma-separated bare list (`assert_error <<-CRYSTAL,`
    with the body before the trailing argument): `interleaved_heredoc_bodies`
    inside `bare_argument_list`, aliased to the same `HEREDOC_BODIES`
    composite, so header pairing (document order) and injection keep working.
    Every literal is individually guarded, so a following marker still parses
    as an argument. A second comma after the body stays rejected exactly like
    the compiler, as do parenthesized mid-list bodies ("unterminated call").
  - `multi_assignment` and `yield_statement` carry the `[heredoc_bodies]` tail
    for bodies after the complete construct.
- The whole former closeless machinery (`heredoc_closeless_*`, guards,
  recursive pairs) is DELETED: with the real `RPAREN` present, every heredoc
  call parses through the strict paths.

## PSI contract

```
METHOD_CALL_EXPRESSION(assert_diff)
  CALL_ARGS
    ARGUMENT_LIST
      ARGUMENT(rule_a)
      ARGUMENT → EXPRESSION → HEREDOC_START('<<-FIRST')   // marker arg
      ARGUMENT → EXPRESSION → HEREDOC_START('<<-SECOND')
      RPAREN
  HEREDOC_BODIES
    HEREDOC_LITERAL(opener '\n', content…, END 'FIRST')
    HEREDOC_LITERAL(opener '\n', content…, END 'SECOND')
```

**Consumer contract (`CrystalPsiCallArguments`):** read arguments via
`getArguments(callArgs)` — marker arguments are ordinary `CrystalArgument`
nodes, so counting, splat/named handling and type resolution work uniformly.
`CrystalTypeSetResolver` maps a raw `HEREDOC_START` expression to `String`.

## Highlighting (PSI-enforced, v12.2)

- `HEREDOC_CONTENT` → string color; `HEREDOC_START` / `HEREDOC_END` → key
  `CRYSTAL_HEREDOC_DELIMITER` (default: parameter-style; user chose
  "body=string color, delimiters variable-like"). Configurable via Settings
  color page entry "Heredoc delimiter".
- **Enforcement layer:** these colors are applied by `CrystalAnnotator` with
  `enforcedTextAttributes` resolved from the active scheme. The layer lexer's
  incremental restarts lose the expected terminator id (renames, structural
  edits), which previously left bodies/terminators painted as ordinary code
  until a full re-parse (file reopen). PSI-enforced attributes are immune:
  every reparse produces fresh nodes and the annotator re-asserts colors.
- Interpolations inside bodies keep their own colors: enforcement only covers
  `HEREDOC_CONTENT`/`STRING_ESCAPE` leaves whose parent is the
  `CrystalHerdDocLiteral`; interpolation internals (BEGIN/END + inner
  expression) are skipped by the annotator scanner.
- While a header/terminator pair is temporarily MISMATCHED (mid-rename), the
  region honestly renders as code until the pair is consistent again — after
  the second rename colors snap back without reopening the file.

## Embedded language injection (v14)

Heredoc bodies whose marker names a language get syntax highlighting of that
language injected via the platform's `MultiHostInjector` API
(`CrystalHeredocInjector`), mirroring RubyMine's heredoc injection where the
marker is "generally intuitive" language ID. String literals get the same
treatment through `# language=` comments (see below).

- **Marker resolution** (`CrystalHeredocInjection.resolveLanguage`): a curated
  alias table (case-insensitive) maps markers to candidate language IDs —
  `SQL`; `JS`/`JAVASCRIPT`/`ECMASCRIPT` → JavaScript; `TS`/`TYPESCRIPT`;
  `CSS`; `HTML`; `XML`; `JSON`; `YAML`/`YML` → yaml; `MD`/`MARKDOWN`;
  `SH`/`SHELL`/`BASH` → Shell Script; `REGEX`/`REGEXP` → RegExp;
  `CR`/`CRYSTAL` → Crystal (self, always available); `RUBY` → ruby;
  `HAML` → Haml. Beyond the table, the marker is matched case-insensitively
  against every registered language ID (e.g. `<<-KOTLIN` in IDEA,
  `<<-PYTHON` in PyCharm). Exact-case matches win; otherwise matches are
  ordered by ID. Languages that are not installed resolve to null — the
  heredoc keeps its ordinary string highlighting (no injection, no guessing).
- **Marker source:** the `<<-MARKER` header token lives in the owning
  statement/call expression; the body literal's own `HEREDOC_START` token is
  the newline body opener. Headers and body literals are paired by document
  order (`resolveBodyMarker`), one body per marker.
- **Injection host:** `heredoc_literal` now implements
  `PsiLanguageInjectionHost` (BNF `implements` + `CrystalHeredocLiteralMixin`):
  `isValidHost=true`, simple (identity) literal text escaper, and an
  `ElementManipulator` (`CrystalHeredocLiteralManipulator`) whose range is the
  body span between the delimiters.
- **Interpolation handling:** injection places are the consecutive
  `HEREDOC_CONTENT`/`STRING_ESCAPE` leaf runs; interpolation expressions cut
  the places apart. Each place after a gap gets a language-specific synthetic
  placeholder prefix (`NULL` for SQL, `null` for JavaScript/TypeScript/yaml,
  `0` for JSON/CSS, `<!-- -->` for HTML/XML, otherwise empty) so the injected
  document stays syntactically valid while the interpolation itself keeps its
  Crystal coloring.
- **Annotator interplay:** for bodies that will be injected, the PSI-enforced
  string coloring of `HEREDOC_CONTENT`/`STRING_ESCAPE` is skipped — the
  injected fragment supplies its own colors; delimiter enforcement is
  unaffected. Non-injectable heredocs keep the enforced string colors.
- **Semantic inspection boundary:** non-ECR injected Crystal fragments
  (`<<-CRYSTAL`, `<<-CR`, `# language=crystal` strings/percent literals/symbols —
  any injected non-local `VirtualFileWindow` whose host is not
  `EmbeddedCrystalFile`) receive syntax highlighting only and are excluded
  from `CrystalUnresolvedName` and `CrystalUnusedVariable` inspections
  (`CrystalInspectionScope.isNonEcrInjectedFragment`). Embedded Crystal
  (`.ecr`) injections remain inspected under `embedded-crystal.md`.
- **Write-back:** single-place bodies (raw heredocs, interpolation-free) map
  the injected fragment 1:1, so fragment-editor edits are written back exactly.
  Multi-place (interpolated) bodies are not reconstructed from the flat
  fragment text — edits are ignored rather than corrupting interpolations.
  The flat `updateText` input cannot be mapped back onto per-place ranges, so
  this no-op policy is the established behavior.

## `# language=` comment injection (v14.1)

A whole-line comment `# language=<id>` on the line immediately above the line
containing a heredoc header or a string literal injects that language into the
body/content — the RubyMine persistent-injection convention:

```crystal
# language=sql prefix="select "
query = <<-QUERY        # marker QUERY itself resolves to nothing
user_id
from relationships
QUERY

# language=SQL
sql = "SELECT * FROM users"
```

- **Syntax** (`CrystalLanguageComment`): `language=<id>` plus optional
  `prefix="…"` / `suffix="…"`. Values are double-quoted (with `\"` / `\\` and
  control escapes) or bare non-space tokens — the platform IntelliLang comment
  attribute syntax. `language=` must carry a non-empty value.
- **Adjacency:** the comment must be a whole-line Crystal line comment on the
  line directly above the target line; only whitespace may precede the `#`.
  A comment further up, a statement between comment and target, or a trailing
  comment on another statement does not apply.
- **Scope of one comment:** every heredoc marker and every string literal on
  the adjacent line below is injected.
- **Resolution:** the same alias table and generic language-ID fallback as
  markers (`resolveLanguage`), so `# language=JS` and `# language=sql` work.
- **Precedence:** a resolvable comment wins over the heredoc marker (it is the
  more explicit intent and may carry prefix/suffix). An UNRESOLVABLE comment
  language falls back to the marker injection for heredocs; strings have no
  marker and simply stay uninjected. Malformed comments (no/empty
  `language=`) count as absent.
- **Prefix/suffix:** synthetic injection-document text. The prefix is
  prepended once at the very start (first place), the suffix appended once at
  the very end (last place); interpolation gaps still get their placeholders
  in between. This is the documented remedy for partial statements
  (`prefix="select "`).
- **String hosts:** `string_expression` implements
  `PsiLanguageInjectionHost` (`CrystalStringExpressionMixin`): the injectable
  range is the content between the quotes; the escaper decodes Crystal escapes
  (`\n`, `\t`, `\u{…}`, octal, …) so the injected language sees the runtime
  value and maps decoded offsets back for highlighting; fragment-editor edits
  are re-encoded on write-back (quotes, backslashes, control characters and
  `#{` are escaped). Interpolated strings are multi-place and not written
  back (same policy as heredocs).
- **Percent and symbol hosts:** string-like `percent_literal`
  (`CrystalPercentLiteralMixin`: `%q`, `%Q`, bare `%()`; `%r`/`%x` content
  and `%w`/`%W`/`%i`/`%I` arrays are excluded by the host gate) and quoted
  `symbol_string_expression` (`CrystalSymbolStringExpressionMixin`: only the
  `:"…"` form, not macro-generated `:{{…}}`) implement
  `PsiLanguageInjectionHost` with the same comment-driven injection, escape
  decoding (raw `%q` passes through verbatim), and single-place write-back
  policy as strings. Raw `%q` writes back verbatim; `%Q` and symbols
  re-encode. The grammar's `require_statement` accepts only
  `string_expression`, so percent/symbol forms never form require statements;
  the injector still guards nested require parents.
- **No double injection:** a minimal `CrystalLanguageInjectionSupport`
  (`useDefaultCommentInjector=false`) registers Crystal with IntelliLang so
  the generic comment contributor stays silent — comment-driven injection is
  fully owned by `CrystalHeredocInjector`.
- **Not covered:** `require "…"` paths (deliberately excluded). There is
  deliberately no Language-Injections-style settings page: the platform
  "Inject language or reference" intention applies to Crystal hosts, and
  `# language=` comment completion offers installed language IDs and heredoc
  marker aliases while the caret is in the bare `language=` value — no
  configurable behavior exists beyond these mechanisms.

## Chained bodies (multi-heredoc)

Each queued delimiter opens its own body: at every body's terminator the lexer
polls the next entry, sets `heredocId`/`heredocRaw`, and enters
`HEREDOC_PREAMBLE`; the following newline emits the next body opener.
`heredoc_bodies` (a `heredoc_literal+` run) therefore contains one
`CrystalHerdDocLiteral` per header, in argument order — verified up to four
bodies (`MultiHeredocBodies` fixture mirrors the original report).

## Root registration (v13.2)

`CrystalStdlibRoots.enumerate` registers `compiler/crystal/macros.cr` as a
single-file stdlib root (the rest of the compiler tree stays excluded). The
compiler/ subtree is excluded everywhere else, so the enumeration falls back
to a synchronous `refreshAndFindFileByIoFile` when the subtree was never
refreshed into the VFS. Test suite: the VFS persistence remembers the
compiler/ subtree across tests, so the suite registers `/usr/lib/crystal`
once for the whole test application
(`CrystalTestVfsRoots.ensureStdlibRootAllowed`, called from the stdlib-gated
setups) — per-test registrations die with each test and cannot cover
background indexing.

## Known limitations

- Fragment-editor edits of INTERPOLATED injected heredocs are not written back
  (single-place bodies are); the flat `updateText` input cannot be mapped back
  onto per-place ranges, so the no-op policy is the established behavior.
- IDE incremental relexes inside/below a multi-heredoc header chain currently
  restart with an EMPTY delimiter queue (queue state is not encoded in the
  int lexer state), so remaining bodies can be lexed as ordinary code until a
  full re-parse. Batch/parser behavior is correct; tracked in TODO.md.

- Postfix chains after a heredoc body are impossible in Crystal itself; the
  completion coverage therefore uses a variable holding the heredoc
  (see `CrystalCompletionTest.testDirectAndGroupedScalarLiteralCompletion`).
- A queued body opener never starts a bare argument list: `other = <<-OTHER
  if enabled` leaves the opener for the assignment's `[heredoc_bodies]`
  instead of binding it as an empty argument of `enabled` (which stranded the
  body content). Header markers carry delimiter text and keep binding as
  ordinary bare arguments (`fail <<-MSG, file, line`).
- `compute(x = 5, y = 6)` (two comma-separated assignments inside parens) is
  repaired via `assignment_argument` — tracked as done in TODO.md.
- Mixed flows (one body interrupting the list plus another body after the
  complete call) parse without errors, but header pairing stays positional:
  flow analysis may miss the statement-level body. No corpus case needs more;
  identifier-based pairing is deferred work.

## Tests

- `HeredocClosingParenCalls.cr/.txt` — matrix incl. MULTI (two same-line
  delimiters) and MIXED (heredoc + normal args + closer) rows; zero
  `PsiErrorElement`.
- `HeredocInterleavedBodies.cr/.txt` — bodies interrupting bare argument lists
  (bare and assignment), multi-assignment and yield tails, plus same-line
  controls that keep statement-level attachment; zero `PsiErrorElement`.
- `HeredocModifierBodies.cr/.txt` — heredoc assignments under `rescue`/`if`
  postfix modifiers; bodies attach to the assignment, the modifier condition
  keeps no call arguments; zero `PsiErrorElement`.
- `SpecModulesWithHeredocs.cr/.txt` — real spec-file layout regression.
- `GroupedAssignmentParens.cr/.txt` — grouped-expression route for assignments.
- `CrystalArgumentCountInspectionTest` — complete closeless-style call unflagged;
  missing arg still reported; MULTI heredoc counted.
- `CrystalTypeCheckInspectionTest` — heredoc marker matches `String`; mismatch
  highlights the marker token with "got 'String'".
- `CrystalLexerTest` — EOL-heredoc state hygiene regression.
- `CrystalHeredocInjectionTest` — marker resolution, place layout, EP
  registration, annotator skip agreement (see injection section above).
- `CrystalHeredocInjectionMarkerTest` — marker extraction regex cases.
- `CrystalLanguageCommentParseTest` — `# language=` attribute parsing:
  quoted/bare values, escapes, malformed comments.
- `CrystalLanguageCommentInjectionTest` — comment precedence over markers,
  marker fallback for unresolvable comment languages, adjacency rules,
  prefix/suffix wiring, string-literal injection, require exclusion.
- `CrystalInjectionHostTest` — escaper decode + offset mapping, heredoc
  multi-line escaper, single-place write-back (re-encoding), multi-place
  no-op policy, escaped-`#{` handling.

## Hover resolution order (v13.1)

`CrystalDocumentationProvider.resolveTarget` resolves the PSI reference
BEFORE the variable-fallback: definition-typed resolutions (methods,
classes, modules, structs, enums) render their real signature — this is
what makes `{{ run("…") }}` show the builtin macro-method signature.
Variable usages (reference resolving to an assignment) keep the
type-inference rendering with the muted "(Variable)" suffix.
