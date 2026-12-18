# gh #945, user types and operations in the Simulator: handoff state

*State of 2026-12-18, after slice 5, which Arend has not reviewed yet. The design is
`claude/user-types-tab.md`; read that first. This file only says where the work stands.*

## Goal

All six slices of section 7 of the design note in release 8.1.0 (Arend, 2026-12-17).

## Done

- The design note, with Arend's decisions (section 8), his answers to the choices of
  the revision (section 9) and, per section, what was chosen while building.
- **Slice 1, the catalogue**: `algebra.UserCatalog`, reached through
  `UserSignature.getCatalog()`, with `UserCatalogTest`.
- **Slice 2, the tree and the tab**: `gui/tree/UserTypeTree`; the tab "User types" as
  the last tab of the upper info panel of the graph tabs, there only while there are
  user classes; the user operations out of `Algebras.getOpDocMap()` and so out of the
  Ops tab. Reviewed by Arend on 2026-12-18; his four changes to the tree are in
  (8ceedf5e3; the note has them at the end of 4.2).
- **Slice 3, the state display and the control display** (ac9fdc774): the reduced
  form of the tree (`new UserTypeTree(true)`, `isEmpty()`); `gui/display/UserTypePanel`,
  which has the coming and going of the tab for all three places; the info panels of
  the state display ("Labels", "User types") and of the control display ("Control
  syntax", "Ops", "User types") as `InfoTabbedPane`s. Tests:
  `UserTypeTreeTest.testReduced`, `UserTypeTabGuiTest.stateAndControlDisplays`.
- **Slice 4, the Ops list** (806f142ef): `gui/display/SyntaxList` out of
  `AspectEditorTab`; the tab "Ops" in the lower info panel of the rule view (after
  "Nesting levels" for a rule that has them) and of the host view, and in the control
  display. Tests: `SyntaxListTest`, `OpsTabGuiTest`.
- Sections 4.2 to 4.4 and 4.6 of the note say what was chosen in slices 3 and 4 where
  the design left a choice.
- **Slice 5, the operations at the point of use**: `UserCatalog.Entry.getSummary()`;
  that summary in the tool tip of a vertex that holds or declares a user value
  (`AspectVertexCell.appendUserOperations`, with `AspectEdge.getAssignedUserTypes()`
  for an assigned value) and of a label tree entry with a declared user type; the
  pop-up item "Show user type" of such an entry (`TypeTree.getShowUserTypeAction`),
  which reveals the type in the user types tree of the same info panel
  (`UserTypeTree.reveal`). Section 4.7 of the note has what was chosen while
  building, in its "as built" part: the wording of the summary, which values count,
  the emphasis that stands in for a selection, and that the state display offers the
  item for a user type only. Tests: `UserCatalogTest.testSummary`,
  `UserTypeTreeTest.testReveal` and `testRevealSelectsTab`, `UserOperationToolTipTest`
  (display-free), `UserTypeLinkGuiTest`. Not reviewed by Arend.

## Gates of slices 3 and 4

- The suite with the slow tests and without the GUI tests, run with
  `groove.samples.dir` and `groove.grammars.dir` (so `GrammarsTest` had its corpus,
  the changed sample `C:/Groove/samples/user-types.gps` included): 1316 tests in 206
  classes, no failures, one skip (`UpdateCheckTest.testSaveLink`, which assumes that
  a symbolic link can be made).
- The null check of the whole project: at its baseline of 13 task-tag warnings.
- The GUI tests, which also cover the review changes of slice 2: 28 tests in 10
  classes without failures or skips (`EditorCancelGuiTest` 2, `DisplaySwitchGuiTest`
  5, `LabelCountGuiTest` 2, `LTSBackgroundGuiTest` 1, `OpsTabGuiTest` 3,
  `SaveGrammarAsGuiTest` 3, `SimulatorGuiTest` 6, `UserDisplayGuiTest` 2,
  `UserTypeTabGuiTest` 2, `WarningDisplayGuiTest` 2).
- The first GUI run had two failures, both repaired before the run above. One was
  in a new test (it took the colour of a field line, `rgb(...)`, for the bracket of
  an operation). The other was real: `RuleLevelTree` brought itself up to date with
  the canvas only when the visibility of a cell was asked, which does not happen for
  a rule that was shown before, so after a nested rule a flat one kept the tab
  "Nesting levels". `RuleLevelTree.hasLevels()` now does the update when the info
  panel asks. The code before slice 4 went by the same stale enabling, so master
  very likely has this too (not checked there).
- The suite and the whole-project null check ran before that repair; after it, the
  GUI tests and the null check of the three files it touched (`RuleLevelTree`,
  `AspectTab`, `UserTypeTabGuiTest`).
- The yFiles backend gate does not apply: nothing under `gui/view`, `gui/view/cell`,
  `gui/layout` or `gui/look` changed.

## Gates of slice 5

- The suite with the slow tests and without the GUI tests, with `groove.samples.dir`
  and `groove.grammars.dir`, after a clean build: 1326 tests in 207 classes, no
  failures, the one known skip (`UpdateCheckTest.testSaveLink`); `GrammarsTest` ran.
- The null check of the whole project: at its baseline of 13 task-tag warnings.
- The GUI tests and the yFiles backend tests were not run when the slice was
  committed (they open Simulator windows on Arend's session). Run on 2026-12-18 after
  his go-ahead, on the slice with the new icons on top (`gh945-icon-review`):
  - GUI tests: 31 tests in 11 classes without failures or skips
    (`EditorCancelGuiTest` 2, `DisplaySwitchGuiTest` 5, `LabelCountGuiTest` 2,
    `LTSBackgroundGuiTest` 1, `OpsTabGuiTest` 3, `SaveGrammarAsGuiTest` 3,
    `SimulatorGuiTest` 6, `UserDisplayGuiTest` 2, `UserTypeLinkGuiTest` 2,
    `UserTypeTabGuiTest` 3, `WarningDisplayGuiTest` 2). `UserTypeLinkGuiTest` passed
    on its first run: the synthetic pop-up trigger opens the menu of the label tree.
  - yFiles backend: 76 tests without failures, with the 6 known skips (the
    Robot-driven tests of `YFilesSimulatorTest`).
- The new icons: `UserTypeTreeTest` (8) and the null check of `UserTypeTree`. The
  suite with the slow tests and the whole-project null check were not repeated for
  them (one class of `gui/tree` changed, in its painting only).
- The underline dropped: `UserTypeTreeTest` (8), the null check of the tree and its
  test, and the GUI tests once more (31 in 11 classes, no failures or skips).

## Arend's review of slices 3 and 4 (2026-12-18)

"The layout looks good." The handle of an expanded node shows properly in the
Simulator, so that point of the review of slice 2 is closed. Applied at once
(91c0d539a, 56a060da1):

- The tool tip of a field starts with "Field x contains int-typed value" (it had
  "yields"), that of a constructor with "Constructor Name" (it had "Operation").
- Icons in front of the fields and operations: `UserTypeTree.getIcon(OpForm)`, a
  first cut for him to see (square for a field, circle for an operation, diamond
  for a constructor; filled for what a value has, open for what is called without
  one). He proposed icons and left open whether constructors and statics get one.
- The user types tree of the state display is hatched for an absent state, as the
  label tree.

He then decided on the three points on which he had asked for advice, all as advised:

1. **No user interfaces in the state display** (97e976f48): the reduced form of the
   tree has the user types only.
2. **The properties are the last tab of a rule tab** (dc706a623): "Labels", "User
   types", "Properties". The selected tab is remembered by the name of its component
   (`ResourceDisplay.getInfoTabName`) instead of its index.
3. **`@UserField` in place of `@UserOperation(field = true)`**: to be done on a branch
   of its own off master, see "Next". Not started.

He asked what the choice of the icons was based on. The answer given: the shapes
loosely on the outline views of Java development environments (a square for a field,
a circle for a method), the rule for filled and open made up for this tree, nothing
of it taken from GROOVE's own icons but the size. He has not said whether the icons
stay as they are.

Gates of all review changes: the default suite, the null check of the touched files,
and the GUI tests: 29 tests in 10 classes without failures or skips
(`EditorCancelGuiTest` 2, `DisplaySwitchGuiTest` 5, `LabelCountGuiTest` 2,
`LTSBackgroundGuiTest` 1, `OpsTabGuiTest` 3, `SaveGrammarAsGuiTest` 3,
`SimulatorGuiTest` 6, `UserDisplayGuiTest` 2, `UserTypeTabGuiTest` 3,
`WarningDisplayGuiTest` 2). Not run after them: the slow tests and the whole-project
null check (last run on slices 3 and 4 as first built).

Decided by him on 2026-12-18, after slice 5:

- **The icons are those of the outline of a Java class in Eclipse**: an open square
  for a field, an open circle for every operation and for the constructor, with a
  superscript C for a constructor and S for a static operation. Built
  (`UserTypeTree.MemberIcon`); the filled shapes and the diamond are gone.
- **No line is underlined.** The constructor line was not to be underlined as long
  as the order of the lines stays as it is ("that will create a display that is too
  busy"), and he asked for advice on the order of constructor, instance operations
  and static operations. The advice given: keep the order (fields, constructor,
  operations on a value, interfaces, static operations), and drop the underline of a
  static operation now that the S says the same. He chose to drop the underline
  (built); he did not object to keeping the order, which therefore stands.
- **The branch is merged as a whole**, not before slice 6.

The choices of slices 3 and 4 that he did not comment on stand: the split info
panel of every rule and host view, the single-tab panes, the selection rule of the
tab "Nesting levels", tabs that can be selected in a disabled display, and the
background of an active or inactive resource on the tree and the Ops list of a
view tab.

## Branches

Slices 1 to 5 are on `gh945-user-types-tab`, which the main checkout holds since
2026-12-18 (Arend reviews there). What was done after that, the new icons and the
record of the gates of slice 5, is on the side branch `gh945-icon-review` on top of
it, for him to fast-forward `gh945-user-types-tab` to. Nothing is pushed. The branch
is merged into master as a whole, after slice 6.

## Next

- Arend's review of slice 5 and of the new icons.
- Slice 6: CHANGES and the list of web manual updates.
- `@UserField`, below: built, waiting for his review and merge.

### `@UserField`, on branch `user-field-annotation` off master

Built and committed on 2026-12-18 (7a60eea24, not pushed), with the reference gh #951:
Arend decided that it gets no issue of its own. Gates: the suite with the slow tests
(1299 tests, the one known skip) against a changed copy of the samples, and the null
check of the whole project. **The sample itself is not changed yet**: it has to be
changed and compiled again (from `<grammar>.gps/classes`: `javac --release 21 -cp
<checkout>/target/classes -d . user/Container.java user/Queue.java user/Stack.java`,
the class path being one that has `UserField`) at the moment the branch reaches
master, since a class file with an annotation that the running code does not know
loses it silently, on either side.

Not gh #945 but a repair of gh #951, which is on master and not released: the flag
`field` of `@UserOperation` becomes an annotation `@UserField` for a method of a user
interface, and the flag goes (no deprecation, nothing public has it yet). Touches the
`annotation` package, `UserSignature` (five uses of `annotation.field()`, and the
errors "is declared a field ..."; "is declared a field but is indeterminate" cannot
occur any more), six fixture classes under `test/algebra/user`, the design note of
gh #951 if it names the flag, and the sample `C:/Groove/samples/user-types.gps`
(`classes/user/Container.java`, compiled with `--release 21`; untracked in the samples
repository). This branch touches `UserSignature` too (slices 1 and 2), so expect a
small merge conflict with whichever lands second. The catalogue and the tree ask
`UserSignature.isField` only and do not see the annotation.

## Key files

- `src/main/java/nl/utwente/groove/algebra/UserCatalog.java`.
- `src/main/java/nl/utwente/groove/gui/tree/UserTypeTree.java`.
- `src/main/java/nl/utwente/groove/gui/display/`: `UserTypePanel.java`,
  `InfoTabbedPane.java`, `SyntaxList.java`; `AspectTab.java` (`getUpperInfoPanel`,
  `getUserTypePanel`, `getLowerInfoPanel`, `updateLevelPanel`), `StateDisplay.java`
  and `ControlDisplay.java` (`createInfoPanel`, `update`).
- Tests under `src/test/java/nl/utwente/groove/test/`: `algebra/UserCatalogTest`,
  `gui/UserTypeTreeTest`, `gui/SyntaxListTest`, `gui/UserTypeTabGuiTest`,
  `gui/OpsTabGuiTest`.
- Slice 5: `gui/tree/TypeTree.java` and `LabelTree.java` (the two hooks),
  `gui/view/cell/AspectVertexCell.java`, `grammar/aspect/AspectEdge.java`
  (`getAssignedUserTypes`); tests `grammar/UserOperationToolTipTest`,
  `gui/UserTypeLinkGuiTest`.
