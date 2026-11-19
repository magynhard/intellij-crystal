# Analysis Directory Scope

Directories whose names start with `.` are excluded from automatic project discovery at every
depth, including `.cache`, `.git`, `.github`, and nested shard caches. A dot elsewhere in a name
does not exclude a directory. Individual dotfiles, including `.ameba.yml` and `.hidden.cr`, remain
eligible. This is a directory traversal policy, not parser error suppression.

## IDE Indexing and Inspection

Descriptor-registered `WorkspaceFileIndexContributor` implementations install exclusion conditions
on content roots and source roots. Source-root conditions also check the path back to their content
root, preventing a separately configured source folder from exposing a hidden subtree. Registering
the conditions does not enumerate project directories. The platform prunes excluded directories
before project indexing and project inspection; this is a project-wide exclusion across languages.
Ancestors outside the content root do not exclude the project merely because its parent path
contains a hidden directory.

## Explicit Traversals

- Wildcard require discovery (`/*`, `/**`) does not enter dot-prefixed directories, including
  explicitly named wildcard targets. Exact requires still perform targeted file lookup, including
  dotfile paths; they do not recursively discover directory contents. Index-backed declarations in
  an excluded directory are unavailable.
- Recursive spec-location discovery and its cache validation prune hidden subtrees on entry.
- The parse audit prunes hidden subtrees before obtaining their children and still skips symlinks.
- The headless audit's before/after content snapshots omit hidden directory subtrees, including
  hidden directory symlinks. Their contents do not participate in target-change detection. Visible
  symlinks retain the existing escape/cycle checks; the `.git` metadata entry remains omitted.

The headless snapshot regression can be run independently of RubyMine:

```bash
python3 scripts/test_crystal_inspect_audit.py
```
