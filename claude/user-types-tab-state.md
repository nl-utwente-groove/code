# gh #945, user types and operations in the Simulator: handoff state

*State of 2026-12-18, after slices 3 and 4 and Arend's review of them. The design is `claude/user-types-tab.md`;
read that first. This file only says where the work stands.*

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

Still open from the review of slice 2: whether the constructor line should be
underlined (it is not; it now has an icon of its own).

The choices of slices 3 and 4 that he did not comment on stand: the split info
panel of every rule and host view, the single-tab panes, the selection rule of the
tab "Nesting levels", tabs that can be selected in a disabled display, and the
background of an active or inactive resource on the tree and the Ops list of a
view tab.

## Branches

All of it is on `gh945-user-types-tab` (Arend moved the main checkout to master on
2026-12-18 and had fast-forwarded the branch himself; the side branch is gone).
Nothing is pushed. He has not said that the branch is to be merged before slice 5.

## Next

Arend, 2026-12-18: "Run the GUI tests, then proceed with slice 5", and `@UserField` on
a separate branch.

### Slice 5, on this branch

Section 4.7 of the note.

- **Cell tool tips**: one summary line per distinct user type of a node, from a new
  `UserCatalog.Entry.getSummary()`, in `AspectVertexCell.getNodeDescription` next to
  `appendUserValues`. This is under `gui/view/cell`, so the yFiles backend gate
  applies (`claude/CLAUDE.md`, and read `claude/yfiles-backend.md` first).
- **Labels panel**: the same summary in the tool tip of an entry `stack: user<Stack>`
  of `TypeTree`, and a pop-up item "Show user type" that selects the tab "User types"
  and the node of the type. The tab is reached through `AspectTab.getUserTypePanel()`
  (protected). In the state display the tree is reduced and has no user interfaces,
  so there the item can only be offered for a user type, if at all: to decide.
  `UserTypeTree` has no method yet that reveals the node of a class (it has no
  selection model on purpose, so "selects" would be: expand and scroll to).
- Gates: the suite with the slow tests (with `groove.samples.dir` and
  `groove.grammars.dir`), the null check, the GUI tests (ask Arend first if his
  session is active), the yFiles backend.
- Then slice 6: CHANGES and the list of web manual updates.

### `@UserField`, on a branch of its own off master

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
- For slice 5: `gui/tree/TypeTree.java`, `gui/view/cell/AspectVertexCell.java`.
