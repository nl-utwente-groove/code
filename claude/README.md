# Index of Claude notes

Notes written during Claude sessions: plans, design records, investigations and handoff
state. `CLAUDE.md` is the instruction file loaded into every session; everything else is
read only when pointed at. Live notes sit at this level; notes whose work is finished
move to `archive/`, each with a `*Status (date)*` block under its title that records what
landed where and what, if anything, was explicitly deferred. When work described by a live
note completes, add that block and `git mv` the note to `archive/` (fix links; repo-relative
`claude/<name>.md` references become `claude/archive/<name>.md`).

Status lines below are as of 2026-09-11.

## Live

| Note | Status |
|---|---|
| [yfiles-migration.md](yfiles-migration.md) | gh #909. Authoritative plan and state of the visualization-backend decoupling; license ground rules. In progress on `yworks-migration`. |
| [yfiles-spike-findings.md](yfiles-spike-findings.md) | Phase 0 of gh #909: what the rendering spike showed and what it implied for the facade. Done; kept live as part of the initiative record. |
| [jgraph-controller-split.md](jgraph-controller-split.md) | Phase 1a of gh #909: `JGraph` component/controller split, slice by slice. Done; kept live as part of the initiative record. |
| [view-facade.md](view-facade.md) | Phase 1b of gh #909: the graph-view facade behind which the backend is swappable. Done; kept live as part of the initiative record. |
| [phase-2-model-and-ownership.md](phase-2-model-and-ownership.md) | Phase 2 of gh #909: the model layer and the ownership inversion. Design record, phase closed. |
| [phase-3-editor.md](phase-3-editor.md) | Phase 3 of gh #909: the editor. Design and slice record, in progress. |
| [yfiles-distribution-options.md](yfiles-distribution-options.md) | What a release consists of now that a license-restricted yFiles edition exists: facts, options, decision. The decision (option B, the add-on) was rejected by yWorks on 2026-10-28; see `yfiles-restructure.md`. |
| [yfiles-restructure.md](yfiles-restructure.md) | yWorks' rejection of the yFiles add-on (2026-10-28/30) and the shape that replaces it (backend source public, obfuscated jars inside academic-restricted binaries, no add-on), confirmed by yWorks on 2026-11-13. Holds the eight-step path to 8.0.0; steps 1 (source back in `yfiles/`), 2 (add-on machinery removed, yGuard renames the backend too) and 3 (the zip with yFiles, its checks, the installer option) built 2026-11-16, step 4 (licence texts) drafted the same day and awaiting Arend's review of the wording, step 5 (the installers job takes the yFiles zip from the release) built the same day and unverified until a tagged run; all on master; also on master since 2026-11-16: the About-box notice on the restriction (the backend states its own terms) and the backend as the named module `nl.utwente.groove.yfiles` with qualified exports from the core (the Eclipse side of the module is unverified by a session); step 6 (website) written 2026-11-16 on the website branch `yfiles-distribution-docs`, awaiting Arend's review of the wording; step 7 (the pre-release for yWorks) was approved by them, and step 8 was release 8.0.0 on 2026-11-24. Done; kept live because `release/README.md`, `yfiles/README.md` and `module-info.java` refer to it for the required shape. |
| [yfiles-backend.md](yfiles-backend.md) | Session guidance for work on the yFiles backend unit in `yfiles/` (licence rules, test and null-check caveats), imported by `yfiles/CLAUDE.md`. Standing instructions, not a work record. |
| [module-split-plan.md](module-split-plan.md) | gh #887, Maven module split. Phases 1–4 (preparatory decoupling) on master; phase 5, the split itself, not started. The yFiles add-on built the service-discovery and second-artifact machinery along a different seam; rescope proposed on the issue. |
| [cow-edge-stores.md](cow-edge-stores.md) | Finding 4.3.2 of the exploration-performance review: forkable (copy-on-write) edge stores in copy mode (the Simulator), behind a `HostEdgeStore` interface. Implemented on `cow-edge-stores` 2026-09-24, awaiting review. |
| [confluent-diamond-state.md](confluent-diamond-state.md) | Finding 2.1 of the exploration-performance review: the confluent-diamond shortcut revived, with content-based event conflicts. Handoff state for branch `confluent-diamond`, in progress. |
| [io-refactor-plan.md](io-refactor-plan.md) | Four-phase `io` plan of 2026-07-26. Phases 1–3 (conceptual layer removed, io simplified, Ecore porter) on master; phase 4 (constraint rules) not started. gh #907, #558 open. |
| [gh763-810-plan.md](gh763-810-plan.md) | Composite-graph error tracing, gh #763 (gh #810 closed as duplicate). Plan only, none of its six commits done. |
| [priority-symmetric-choice.md](priority-symmetric-choice.md) | gh #880, priority-aware symmetric choice in control. Design points only, not started; interim gh #756 guard is on master. |
| [critical-pair-review.md](critical-pair-review.md) | gh #886, revival of the critical-pair package. Review and plan only, nothing implemented. |
| [fixable-builder-survey.md](fixable-builder-survey.md) | Which `Fixable` implementors should become builders. Step 1 (`AspectLabel`) done 2026-09-06; the rest open, no `Buildable` type. |
| [tab-merge.md](tab-merge.md) | gh #921. Merging the resource view tab (`AspectViewTab`, `TextTab` view mode) into the editor tab, with a display-level preview slot replacing the singleton main tab. Proposal with inventory and policy points; decided for after 8.0.0. |
| [download-stats.md](download-stats.md) | Download statistics from GitHub releases, SourceForge-style: daily counter snapshots differenced at render time. Repository and collector live since 2026-09-13 (`nl-utwente-groove/download-stats`); SourceForge import and website page open. |
| [iso-refinement-state.md](iso-refinement-state.md) | Handoff state for branch `iso-refinement` (findings 2.4 and 2.3 of the exploration performance review): commits, A/B verdicts, harness location. Transient: delete when merged. |
| [user-value-typing.md](user-value-typing.md) | gh #944, typing of user values by their Java class. Design note of 2026-11-15, revised 2026-11-16 for the user interfaces of gh #933: what can be inferred without new syntax, how a user type or user interface can be declared in rules, type graphs and control, four slices, decided 2026-11-24 (all four, as recommended). Section 8: overloading of user operations as a later extension, and what the slices do to keep it possible. Slices 1 (rule inference), 2 (declared rule nodes `user=Name:`, grammar version 3.13) and 3 (declared attributes `user=Name:field` in type graphs, checked on host graphs and on what rules read and write) and 4 (declared control variables and parameters `user<Name> s`, checked at every call in the direction of the flow) on branch `sequence-sorts`, recorded in section 9. Decided 2026-11-25 for slice 3: a declared rule node read from an attribute needs a declared attribute, hence a type graph. Decided 2026-11-25: a declaration is checked against what is known of a value, not what is inferred from its uses; section 10 has the widening (guarded uses as knowledge) as a later option. |
| [sequence-sorts-user-typing-plan.md](sequence-sorts-user-typing-plan.md) | gh #942 and gh #944 together. Plan of 2026-11-24: order (user value typing first, taken; then sequence sorts with system elements; `userseq` last), slices, where the two touch. Phase A, slices A1 to A4, is built (branch `sequence-sorts`); of gh #942, slices B1 (`intseq`) and B2 (`realseq`, `stringseq`, `boolseq`) are built, and so are user operations in all four algebra families (all on `sequence-sorts` since 2026-12-07) and slice B3, user operations with sequence types in any position (all on `sequence-sorts` since 2026-12-08), slice B4, the enumerator `elems` (branch `sequence-elems-enumerator`), and slice B5, bracket expressions with elements that are not constants (branch `sequence-bracket-expressions`), which completes phase B (all merged into `sequence-sorts` on 2026-12-09). Phase C, `userseq`, is designed in section 5 (2026-12-09, decision 8 taken: element types can be declared and need not be); slice C1, the sort without declarations, is built on branch `userseq-sort` (2026-12-10), and slice C2, user operations on it, on branch `userseq-user-ops` off that (2026-12-10); section 5.6 has the slices C1 to C4 and the five points that Arend took as recommended the same day. C1, C2 and the removal of the generated accessors are merged into `sequence-sorts` (2026-12-12); slice C3, declared element types, is built and merged the same day, with one deviation from section 5.5 that Arend confirmed. Decision 2 is taken (2026-12-12): release 8.1.0 with everything on `sequence-sorts`. Slice C4, documentation, is written (2026-12-13) on branch `sequence-sorts-documentation` and the website branch `prepare-release-8_1_0`, awaiting review; with it the plan is carried out. |
| [sequence-sorts-state.md](sequence-sorts-state.md) | gh #942, state of 2026-12-13 after slice C4 and the merge of master (branch `sequence-sorts-merge-master`), compacted (the record per slice is in the version of 315547c05), all on `sequence-sorts`: the sort `intseq` as built (element type variable on `GSignature`, thin signature per sort, generic algebras per family, constants `[1, 2, 3]`), the three other sequence sorts, the decisions taken while building (a user operator hides the sequence operators of its name, `[]` needs a context or a prefix, the sort prefix on control arguments, equality on `realseq` with tolerance), the user algebras per family (instances of user types under default and big, one value under point, terms under term), and slice B3 (sequence types in any position of a user operation or user type, a tail that also takes one sequence, the accessor `coeffs(p)`), the constant `AnyU` for the user value of the point family, and slice B4 (the enumerator `elems`, replaced in normalisation by `at` over a `range` of positions), and slice B5 (bracket expressions `[x, y + 1]` in rules, control arguments and arguments of user operations, as one call of a built-in operator with listed arguments, the bracket operator; a call in a host graph is an error instead of a crash). Phase B is complete with it. Since 2026-12-10 also slice C1 (the sort `userseq` without declarations, branch `userseq-sort`) and slice C2 (`UserSeq` in any position of a user operation, branch `userseq-user-ops`); since 2026-12-12 the accessors `cAt` and `cSize` are removed (Arend's decision, branch `seq-accessor-removal`), all three merged; slice C3 (declared element types, `userseq=Stack:` and `userseq<Stack>`) with a repair from the review of C2 and node labels that need no second sort prefix, merged too. Slice C4, documentation (change log, syntax help, web manual on the website branch `prepare-release-8_1_0`), is written on branch `sequence-sorts-documentation`, awaiting review; its section also says what the check of the texts against the code corrected in this note. "Next" lists what is left for release 8.1.0. |
| [user-types-tab.md](user-types-tab.md) | gh #945, user types and operations in the Simulator. Proposal of 2026-12-14, revised 2026-12-17 for Arend's decisions and for gh #951: a catalogue of the user classes in `algebra`; a tree over it as a tab "User types" in the graph tabs and the control display and, reduced to names and fields, in the state display, with a type shown as a node type is (name, fields first, then the operations); the user operations out of the Ops tab, which is then also shown for a viewed rule and in the control display; a summary of the operations in cell and label tree tool tips. Six slices, all for 8.1.0; the choices of the revision are settled (section 9), the Ops tab stays in the lower panel (section 4.5). Slices 1 to 5 are built: the catalogue `algebra.UserCatalog`, the tree `gui/tree/UserTypeTree` as a tab of the graph tabs with the user operations out of the Ops tab, the tree in the state display (reduced) and the control display, the Ops list `gui/display/SyntaxList` in the rule view, the host view and the control display, and the summary of the operations in the tool tips with the pop-up item "Show user type". |
| [user-types-tab-state.md](user-types-tab-state.md) | gh #945, handoff state of 2026-12-18: design settled, slices 1 to 4 done and reviewed, slice 5 (the summary of the operations in cell and label tree tool tips, "Show user type") built on `gh945-user-types-tab` with all its gates run, and the Eclipse-like icons of the review on the side branch `gh945-icon-review`, neither reviewed; `@UserField` in place of `@UserOperation(field = true)` built on branch `user-field-annotation` (the sample grammar changes when it reaches master); next are the reviews and slice 6 (CHANGES, web manual list). |

## Archive

Finished work, kept for the design rationale and rejected alternatives. Grouped by theme.

**Multigraph semantics and matching**

| Note | Status |
|---|---|
| [aspect-parallel-edges.md](archive/aspect-parallel-edges.md) | Parallel edges at the aspect level (`MULT` aspect). Merged 2026-08-02. Rule-side use of `MULT` deferred by decision. Vocabulary predates the `parallelEdges`→`semantics` rename. |
| [eraser-injectivity.md](archive/eraser-injectivity.md) | DPO identification condition: injective matching of eraser edges and nodes. Merged 2026-08-02; its deferral became gh #900. |
| [multigraph-spo-vs-dpo.md](archive/multigraph-spo-vs-dpo.md) | SPO versus DPO for multigraphs. Decided and implemented 2026-08-24/26 (three-mode `semantics` property, SPO-multi default). gh #901, #904, #906 closed. |
| [regexpr-censored-match.md](archive/regexpr-censored-match.md) | Dynamic censored re-match of regular expressions, gh #900. Merged 2026-08-31. |
| [parallel-edge-serialisation.md](archive/parallel-edge-serialisation.md) | Parallel-edge-preserving GXL serialisation. Implemented 2026-07-18; the writer has since moved to the streaming `GxlListener`. |
| [edge-store-refactoring.md](archive/edge-store-refactoring.md) | `StoreFactory` edge store and per-factory perfect hash, gh #895. All seven steps on master; issue closed 2026-08-29. |
| [iso-edge-bundles.md](archive/iso-edge-bundles.md) | Edge bundles in the isomorphism checker, gh #906. Merged 2026-08-30. Carry-over tracked as gh #886. |
| [created-edge-pooling.md](archive/created-edge-pooling.md) | Cross-event pooling of content-equal created edges, gh #905. Merged 2026-08-31. |
| [coanchor-edge-leak.md](archive/coanchor-edge-leak.md) | Stray parallel edge copies minted by the coanchor map in multigraph mode, found as the copy-mode edge surplus of the hub benchmark row. Fixed and merged 2026-09-24. |
| [rete-retirement.md](archive/rete-retirement.md) | RETE matching engine removed 2026-07-20; tag `rete-final` marks the last tree with it. |
| [module-exports-state.md](archive/module-exports-state.md) | Hand-over state for the export work (three branches, merge order, session B). All landed by 2026-09-22; superseded by `module-exports.md`. |
| [module-exports.md](archive/module-exports.md) | What `module-info` exports now that 8.0.0 keeps it, the reasoning per package, and the four restructurings that trimmed it (controller context, `cli` package, `control.term` split, `util.collect` unexported). All merged by 2026-09-22. |

**Exploration**

| Note | Status |
|---|---|
| [exploration-feature-model-plan.md](archive/exploration-feature-model-plan.md) | Feature-model-based exploration configuration: the model, phase plan, decision log. All phases merged 2026-08-11 except the heuristic dimension, deferred (design first). |
| [exploration-feature-model-state.md](archive/exploration-feature-model-state.md) | As-built state and invariants of the same programme. Merged 2026-08-11. |
| [randomness-seeding.md](archive/randomness-seeding.md) | Seedable randomness (`util.Randomness`, `-seed`, gh #897). Merged 2026-08-11, seed recording 2026-08-31, issue closed. |
| [determinism-ferryman-flake.md](archive/determinism-ferryman-flake.md) | Investigation of a `DeterminismTest` flake: cache collapse reorders reconstruction. Fixed by canonical match order, 2026-07-14/17. Explains the test's cache-clearing design. |
| [parout-liveness.md](archive/parout-liveness.md) | Liveness-based control location variables, gh #561. Merged 2026-08-31, issue closed. |
| [recipe-outpar-deletion.md](archive/recipe-outpar-deletion.md) | Recipe out-parameters vs. deletion: a reachable assert in `StateCache`. Option 1 merged 2026-08-29, repaired 2026-08-31; the assert is gone. |
| [factory-user-leak.md](archive/factory-user-leak.md) | Memory leak in `util.Factory` dependency tracking: rule applications retained by the grammar, gh #919. Weak user sets plus plain fields in `RuleApplication`, merged 2026-09-21, issue closed; resettable versus frozen factories = gh #920. |
| [sts-retirement.md](archive/sts-retirement.md) | STS package and remote exploration removed 2026-08-02; tag `sts-final`. |

**Structure and dependencies**

| Note | Status |
|---|---|
| [dependency-analysis.md](archive/dependency-analysis.md) | jdeps-based dependency cleanup plan, P1–P3. All merged 2026-08-18; `LayeringTest` whitelist down to one entry. |
| [package-structure-analysis.md](archive/package-structure-analysis.md) | Post-cleanup package survey. Its `RuleModel` recommendation done; gui figures have drifted under the yFiles migration. |
| [formaterror-design.md](archive/formaterror-design.md) | `FormatError` context genericisation and severity, gh #885, #904. Merged 2026-08-18 and 2026-08-31. |
| [rulemodel-split-plan.md](archive/rulemodel-split-plan.md) | `RuleModel` split into eight classes. Merged 2026-08-18; follow-up test coverage gh #893 closed. |

**I/O and settings**

| Note | Status |
|---|---|
| [ecore-porter-design.md](archive/ecore-porter-design.md) | The Ecore importer/exporter (phase 3 of the io plan). Implemented as designed; principle 4 contested by gh #907. |
| [settings-resource-design.md](archive/settings-resource-design.md) | The SETTINGS resource kind and the Ecore mapping schema. Landed 2026-07-31 to 08-05; schema registry since inverted to `ServiceLoader`. Deferred items filed as gh #898. |
| [ecore-metadata-settings.md](archive/ecore-metadata-settings.md) | gh #898 item 1: the Ecore round-trip metadata moved from type-graph properties into the `ecore` settings resource, fixing the hand-added-type export trap. Merged to master 2026-09-15; a stale-entry prune is item 5 of gh #898. |

**Release and installers**

| Note | Status |
|---|---|
| [installer-files-in-use.md](archive/installer-files-in-use.md) | Windows MSI with GROOVE running: why `DisableShutdown` failed with the real app (jars not renameable, per-user, `RemoveExistingProducts` outside the transaction) and the close-GROOVE prompt that replaced it. Verified with the real installer 2026-09-14; on `installer-files-in-use`. |
| [website-manual-8_0_0.md](archive/website-manual-8_0_0.md) | gh #896 and release 8.0.0: what the web user manual needed, change by change, with the maintainer's answers. Carried out on the website; live with release 8.0.0 on 2026-11-24. |

**Data and user operations**

| Note | Status |
|---|---|
| [sequence-components.md](archive/sequence-components.md) | gh #931, first part: sequences as the last component of a user type or the last parameter of a user operation. Proposal, decisions and slice record; released as 7.7.0 and merged into master 2026-11-13. Holds the compatibility rules for sequences as sorts (gh #942). |
| [multi-valued-operators-state.md](archive/multi-valued-operators-state.md) | gh #931, second part: enumerators, operators matched once per value (`range`). Phase record, including the user operations with `Set` results that were withdrawn before release. Released as 7.7.0 and merged into master 2026-11-13. |
