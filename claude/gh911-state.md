# gh #911: hand-over state

State of 2026-12-14, after step 2. Transient: delete when the work is on master. The
design is in [gh911-sublevel-outcomes.md](gh911-sublevel-outcomes.md); read that first,
it is the specification, and this file only says where the work stands and what the
sessions that built steps 1 and 2 know beyond it. Check the code before relying on a
claim below.

## Goal

Lift the ban on indeterminate operators on quantified levels (gh #911) by recording
their outcomes in the rule event and replaying them when a proof is reconstructed.
Three steps (section 6 of the note); branch `gh911-sublevel-outcomes` off master,
merge target master, not pushed. All four decisions of section 8 are taken as
recommended.

## Done

- The proposal (`ec3f5cd0d`).
- Step 1 (`ad59f694e`, notes `19d413024`): the oracle in `EventProofTest`
  (`testRuleFixtures`, `testSampleTransitions`, `testWitnessChoice`) and the fixture
  `junit/transform/witnessChoice.gps`.
- Step 2, the guided reconstruction (part A), in four commits:
  `3e6389102` bag comparison of composite events with `CompositeEventTest`;
  `94b8aa13e` `MatchGuide`, the guided `traverse` and `findAll`, the seed test;
  `00e58ae66` the quantifier record and the events use the guide, with rules `share`
  and `adopt` and their start graphs in the fixture and two tests for them;
  `57db66706` `RuleApplication.testEvent` through `getMatch`.
  What differs from the proposal is in section 4 of the note, under "As built".
  Gate: see the end of this file.

## Next: step 3, recording and replaying draws (part B, section 5 of the note)

Not started. B1 to B5 are one series: nothing of B1 to B3 can be reached while the
ban stands.

**Where the code is after step 2.**

- `match.MatchGuide`: rule to the set of its anchor image lists. Filled in
  `CompositeEvent.CompositeEventCache.getMatchGuide`, handed to the event matcher in
  `AbstractRuleEvent.getMatch`, carried by `PlanSearchStrategy.Search` (`getGuide`).
- `ConditionSearchItem.QuantifierRecord.find`: `recorded` (the rule of the condition
  is locally modifying), `findRecorded` (an existential level: one seeded search per
  record that agrees with the context map), `allRecorded` (a universal level: fail if
  an instance has no record), `excluded` (an optional level emptied by the guide),
  `parentUniversal`. `ConditionSearchItem.getRecordMatcher` makes the second matcher
  of a condition, seeded with its root and the anchor of its rule.
- `PlanSearchStrategy.Search.isValidSeed`: the test of the seed map in a search with
  a guide.
- `OperatorNodeRecord.find` trusts a seeded target of an indeterminate operator. For
  a sub-level that seed comes from the record matcher, so once the target is in the
  anchor of the level (B3), `findRecorded` is what supplies the draw.

**What step 3 has to do, beyond the text of section 5:**

1. The predicate "contributes a record" on `Rule` (B2) replaces the test in four
   places, the fourth being `recorded` in `QuantifierRecord.find`. It and
   `RuleEvent.collectEvents` must agree, or the guide prunes what the event never
   recorded.
2. A universal level with a draw goes through `findRecorded` (B4). Its instances are
   then the records, not what a search finds: look at what `positive`, `preCounted`
   and the count node do with that list, and at the soundness argument under "As
   built", which assumed that the instances of a universal level are recomputed.
3. Twins (B3): `MatchGuide` drops duplicate records. Dealing records out one per
   instance needs their number.
4. Before building, the two checks that the note marks as not verified: that
   `Rule.setParent` gets a co-root for a subrule that does not modify, and which
   callers of `getSubRules` assume that a subrule modifies.
5. B5: the exception in `PatternBuilder.addOperator`, `allRandom` of
   `junit/rules/userOps.gps` and its golden master, change log, syntax help, the list
   of pending web-manual texts.

**Facts that are easy to get wrong:**

- A universal level can be a rule; its instances give records as those of an
  existential level do. The subrules of a rule are the topmost rules below it,
  whatever their depth.
- In a tree match, the sub-matches of an existential instance are conjunctive (one
  per universal sub-condition), those of a universal *instance* are disjunctive (the
  alternatives of its existential children), and the group of all instances of a
  universal sub-condition is conjunctive again (`TreeMatch.getOp` differs from the
  operator of the condition for the groups).
- `positive` means two things: for a universal level, that it needs an instance
  (`forallx`); for an existential one, that it is not optional (`exists` is positive,
  `existsx` is not, and the implicit existential child of a childless universal
  level is). An existential level without a match gives a `FALSE` or `TRUE` match
  and its record still succeeds: the search of the level above goes on.
- Seeded elements are taken as found, by every search without a guide. A seed map
  that is not a restriction of one match must go through a search with a guide, or
  be tested by whoever makes it.
- Records are flat. Under nested universal levels the records of a subrule come from
  several instances of its parent; "agrees with the context" filters them only as
  far as the anchor of the subrule reaches into its root (rule `share` of the
  fixture: not at all).
- `Anchor.addAll` is that of `ArrayList`: no closure under edge ends and no test for
  duplicates. `add` and the constructor from a collection do both.
- A reconstruction with a weak top-level anchor (rule `adopt`: empty) still visits
  every match of the top level; the guide makes each wrong one fail at a sub-level.

**Gate of step 3:** as for step 2 (below), plus `ExplorationTest`, which the
`grammar-smoke` skill runs.

## After that

Later, on `incremental-matching` and not here: the survivor test for composite
events through the guided reconstruction (step 2e there). The guided search already
gives no match on a graph that lost an anchor image of a sub-level record; for the
anchor of the top level, `getMatch` still asserts `isCorrectFor`.

## Gate of step 2, as run

On `57db66706`, 2026-12-14:

- `EventProofTest` (6 tests) and `CompositeEventTest` (1) pass; `testWitnessChoice`
  with all 2187 events of `start-large` 0.2 s, against 2.2 s with the guide switched
  off. Each of the three new mechanisms was switched off once to see its test fail:
  the seed test (`testSharedWitness`), the failed optional level
  (`testOptionalWitness`), the bag comparison (`CompositeEventTest`).
- Null check: the ten touched files clean; whole project 13 problems, the baseline.
- Fast suite: 1242 tests, no failures, 5 skips. Three are the usual ones (`GrammarsTest`
  twice, for the worktree; `UpdateCheckTest.testSaveLink`). The other two
  (`GraphPreviewDialogTest`, `UserDisplayViewTest.viewerPanelShowsDisplayString`)
  need a display, and the JVM of the session that ran the gate was headless.
- `determinism-check`: `DeterminismTest` 3, `CacheReconstructionTest` 5, all pass;
  the checklist gave nothing (the new collections are either never iterated or
  insertion-ordered, and no search without a guide reaches them).
- `grammar-smoke`: `ExplorationTest` 26, all counts as expected.
- With the debug flag of `RuleApplication` on, which runs the reconstruction for
  every application: `RuleApplicationTest`, `EventProofTest`, `DeterminismTest` pass.
- Afterwards, at Arend's request, `@NonNullByDefault` on the event classes
  (`RuleEvent`, `AbstractRuleEvent`, `CompositeEvent`, `BasicEvent`), with the null
  check, the fast suite (1242, 5 skips) and the determinism classes run again on the
  result. Still without it: `PlanSearchStrategy` and `ConditionSearchItem`, whose web
  is the whole of `match.plan` (`SearchItem`, its records, every search item class).
- The GUI tests (`*GuiTest`), on the annotated tree (b87b13678), in Arend's Terminal
  panel: 23 tests in eight classes, no failures, no skips (`EditorCancelGuiTest` 2,
  `DisplaySwitchGuiTest` 5, `LTSBackgroundGuiTest` 1, `LabelCountGuiTest` 2,
  `SaveGrammarAsGuiTest` 3, `SimulatorGuiTest` 6, `UserDisplayGuiTest` 2,
  `WarningDisplayGuiTest` 2). A first run skipped every class: Arend's Windows
  session was then a disconnected Remote Desktop session, in which Java is headless
  everywhere on the machine, the Terminal panel included (`query session` shows the
  state). A session's own shell is headless in any case, so the run goes through the
  Terminal panel.

## Open with Arend

Nothing on the design, and nothing left of the gate. The review of step 2, and
whether it goes to master before step 3 or with it.
