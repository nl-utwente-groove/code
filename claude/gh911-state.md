# gh #911: hand-over state

State of 2026-12-14, after step 1. Transient: delete when the work is on master. The
design is in [gh911-sublevel-outcomes.md](gh911-sublevel-outcomes.md); read that first,
it is the specification, and this file only says where the work stands and what the
session that wrote the design knows beyond it. Check the code before relying on a
claim below: it was read, not all of it run.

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
  `junit/transform/witnessChoice.gps`. All pass on master's code; fast suite 1239
  tests, 3 skips; null check clean.

## Next: step 2, the guided reconstruction (part A, section 4 of the note)

No draws yet: step 2 changes how a composite event without draws is reconstructed,
and builds the machinery that step 3 uses to supply a draw.

**Where the code is.** `AbstractRuleEvent.getMatch` calls
`prover.getEventMatcher(simple).traverse(source, getAnchorMap(), visitor)` and the
visitor calls `extractProof` on each tree match. `Matcher.traverse` ends in
`PlanSearchStrategy`, whose `Search` holds the images and seeds
(`getNodeSeed` is what `OperatorNodeRecord` reads). A sub-condition is a
`ConditionSearchItem` with a matcher of its own, made by
`MatcherFactory.createMatcher(condition)`; its `QuantifierRecord.find` calls
`matcher.findAll(host, contextMap)` and wraps the result in a `TreeMatch`.
`TreeMatch.traverseProofs` and `toProofSet` turn a tree match into proofs;
`RuleEvent.collectEvents` turns a proof into the records of an event.

**Sketch**, to be checked against the code and changed where it does not fit:

1. An interface in `match` (say `MatchGuide`): from a subrule to its records, as
   anchor image arrays, or as the `BasicEvent`s behind an interface that `match` can
   see. `CompositeEvent` implements or supplies it from its event array, grouped by
   rule, in its cache.
2. A way in: `traverse` and `findAll` with a guide, down to `Search`, so that a
   `QuantifierRecord` can ask for it and hand it to the matcher of its sub-condition.
3. In `QuantifierRecord.find`, when there is a guide and the rule of the condition
   has records:
   - universal: `findAll` as now, then fail (return `false`, which makes the parent
     search backtrack) unless the anchor images of every match found are among the
     records that agree with the context map on the anchor keys in the root;
   - existential: the alternatives are the matches that extend the context map *and*
     the anchor images of an agreeing record. Take all of them per record, not the
     first: two extensions give the same record for this level but may differ in the
     levels below, where the guide then rejects the wrong one. This needs a second
     matcher for the condition, seeded with its root and the anchor of its rule
     (`MatcherFactory.createMatcher(condition, seed)`), made lazily.
4. `CompositeEvent.extractProof` keeps the final test (the events of the proof equal
   the stored event). The guide only prunes; nothing is correct because of it.
5. `RuleApplication.testEvent` becomes `getMatch(source) != null`.
6. `CompositeEvent.equalsEvent` compares as multisets. First a test that shows the
   asymmetry (`[e1, e2]` equals `[e1, e1]` but not the reverse; an event array holds
   duplicates when two instances of a subrule have the same anchor images). The
   method is on the exploration path, through the normalisation of events in
   `Record`: keep the common case (same order) as cheap as it is now.

**Facts that are easy to get wrong:**

- A universal level can be a rule; its instances give records as those of an
  existential level do. The subrules of a rule are the topmost rules below it,
  whatever their depth.
- In a tree match, the sub-matches of an existential instance are conjunctive (one
  per universal sub-condition), those of a universal *instance* are disjunctive (the
  alternatives of its existential children), and the group of all instances of a
  universal sub-condition is conjunctive again (`TreeMatch.getOp` differs from the
  operator of the condition for the groups).
- Records are flat. Under nested universal levels the records of a subrule come from
  several instances of its parent; "agrees with the context" filters them only as
  far as the anchor of the subrule reaches into its root. So the universal test is
  containment, not equality, and the final test decides.
- The present reconstruction is linear in the matches of the rule, about 1 µs a
  proof (2.7 s for all 2187 events of `start-large` of the fixture). The gain of
  step 2 on master is that, no more.

**Gate of step 2:**

- `EventProofTest` with `LARGE_SAMPLE_STEP` at 1, so all events of `start-large`, in
  a fraction of the 2.7 s; the test for `equalsEvent`.
- Null check of the touched files (`null-check` skill), fast suite.
- Events are on the exploration path: the `determinism-check` and `grammar-smoke`
  skills.
- GUI tests (`gui/` is not touched, but the match emphasis of the Simulator is the
  user of the reconstruction): ask Arend before running them, they open windows on
  his machine.
- `AIGenerated` on new types and members, with the model that wrote them.

## After that

Step 3 (part B, section 5 of the note): a level with an indeterminate operator
becomes a rule with a record, its anchor holds the nodes of the level, the guide
supplies the outcome, the ban goes, `allRandom` is enabled again. Before building
it, check two things the note marks as not verified: that `Rule.setParent` gets a
co-root for a subrule that does not modify, and which callers of `getSubRules`
assume that a subrule modifies.

Later, on `incremental-matching` and not here: the survivor test for composite
events through the guided reconstruction (step 2e there).

## Open with Arend

Nothing on the design. At the gate of step 2: his go-ahead for the GUI tests.
