# gh #945, user types and operations in the Simulator: handoff state

*State of 2026-12-18, after slices 3 and 4. The design is `claude/user-types-tab.md`;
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

## Chosen without asking in slices 3 and 4, for Arend to see

- A rule view always has a split info panel now (the price of section 4.5), and a
  host view too. The state display without user types has a tabbed pane with the one
  tab "Labels" where it had a panel titled "Labels".
- The tab "Nesting levels" is selected when it comes, until the user selects "Ops"
  while it is there; then "Ops" stays in front until the user selects the nesting
  levels again.
- The info panels of the state display and the control display let a tab be selected
  while the display is disabled (no state, no control program).
- The user types tree of the state display is not hatched for an absent state.
- In a view tab, the user types tree and the Ops list have the background of an
  active or inactive resource, as the label tree has. This also changes the tree of
  slice 2, which had the default background there.

## Open with Arend from the review of slice 2

- Whether the constructor line should be underlined after all (it is not, though it
  is called without a receiver as a static operation is).
- In an offscreen rendering of the tree the handle of an expanded top-level node did
  not show, while that of a collapsed one did. The handles are those of the label
  tree (`BasicTreeUI`), so this is an artefact of the rendering or something the
  Labels panel has as well; he can tell from the running Simulator.

## Branches

The main checkout holds `gh945-user-types-tab` at 420e6619f (the state before the
review changes), so all commits since are on the side branch `gh945-review-points`.
When the main checkout has let go of the work branch: attach it, fast-forward it to
`gh945-review-points` and delete the side branch. Nothing is pushed.

## Next: slice 5, then slice 6

Section 4.7 of the note; not started, and Arend has not said to go on.

- **Cell tool tips**: one summary line per distinct user type of a node, from a new
  `UserCatalog.Entry.getSummary()`, in `AspectVertexCell.getNodeDescription` next to
  `appendUserValues`. This is under `gui/view/cell`, so the yFiles backend gate
  applies (`claude/CLAUDE.md`, and read `claude/yfiles-backend.md` first).
- **Labels panel**: the same summary in the tool tip of an entry `stack: user<Stack>`
  of `TypeTree`, and a pop-up item "Show user type" that selects the tab "User types"
  and the node of the type. The tab is reached through `AspectTab.getUserTypePanel()`
  (protected); the label tree of the state display would go to the reduced tree,
  which has no operations to show: to decide there whether the item is offered.
  `UserTypeTree` has no method yet that selects or reveals the node of a class (it
  has no selection model on purpose, so "selects" would be: expand and scroll to).
- Slice 6: CHANGES and the list of web manual updates.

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
