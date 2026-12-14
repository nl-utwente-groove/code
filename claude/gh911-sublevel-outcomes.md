# gh #911: indeterminate operators on quantified levels

Proposal of 2026-12-14. Written against master `011c246b4`; the classes it names were
read on `incremental-matching` `049c00978` as well (section 7 says where the two
differ). The four decisions of section 8 were taken the same day, all as recommended.
Step 1 of section 6 is built; it corrected one claim of the proposal, on what the
present reconstruction costs (sections 2 and 4, marked there). Step 2 is built as
well; section 4 says under "As built" where it differs from the proposal.

## 1. State of the issue

Of the four items of the issue, two half-steps are on master:

- `OperatorNodeRecord.find` trusts a seeded target of an indeterminate operator instead of
  invoking the operation again (`804629f84`, merged 2026-09).
- The compile-time ban is back (`5e4af758d`): `PatternBuilder.addOperator` throws on an
  indeterminate operator whose product node has a level node; `allRandom` of
  `junit/rules/userOps.gps` is disabled and its golden master records the error.

Open are item 1 (record sub-level outcomes), item 2 (seed sub-level anchors when a match
is reconstructed), item 3 (replace the brute-force reconstruction of composite events)
and the real lifting of the ban.

## 2. Facts the proposal builds on

Read from the code, none of it run.

- **Any quantified level can carry a rule**, universal ones included
  (`ConditionAssembler.computeFlatRule`, for a level with `isRule`). The subrules of a
  rule are the topmost rules below it in the condition tree
  (`Condition.addSubCondition`, through `getTopRules`). `isRule` is set by modifiers
  only (`PatternBuilder.Level.processNode`, `processEdge`).
- **An event is a bag of records, one per instance of a level that contributes**:
  `RuleEvent.collectEvents` walks the proof tree and makes a `BasicEvent` (subrule plus
  anchor images) for the top level and for every proof of a locally modifying subrule.
  The records are flat: a record does not say which instance of its parent level it
  belongs to, except through anchor images that the two share.
- **The natural use is already recorded.** In `allRandom` (`forall n: new: let x =
  randomInt(10)`) the universal level is a rule because of the creator edge, and its
  anchor holds `n` and `x`: `x` twice over, as a modifier end and as the target of an
  indeterminate operator (`DefaultAnchorFactory`). What fails there is only the
  reconstruction. Item 1 is about the levels that are *not* modifying: a draw that is
  only tested, or only handed down.
- **Such a draw is invisible today.** `Rule.getIndeterminates` looks at the operator
  nodes of the LHS of a rule; a level without a rule has none, so `Rule.isIndeterminate`
  is false for a rule whose only draw sits on a reading level. `MatchCollector` would
  then reuse the matches of the parent state (in the months without the ban it did).
- **Where a proof has a choice.** A universal level contributes all its matches under
  the match of its parent (`QuantifierRecord.find`, `findAll`), so it is a function of
  the graph and that parent match. The choices are the matches of existential levels:
  the top level beyond its anchor, and every existential level below a universal one,
  where the tree match keeps all alternatives and `TreeMatch.toProofSet` takes the
  product over the universal instances. Draws are a third kind of choice.
- **The reconstruction** (`AbstractRuleEvent.getMatch`) runs the event matcher seeded
  with the anchor map of the top level only (`CompositeEvent.getAnchorMap`) and, for a
  composite event, builds an event from every proof of every tree match until one
  equals the stored event (`CompositeEvent.extractProof`). With a fresh draw anywhere
  below the top no proof ever equals the event, and the result is `null` after the
  whole space. `RuleApplication.testEvent` (behind a debug flag) does the same
  enumeration again.
- **What that costs** (corrected by step 1; the first version of this note called it
  exponential). The proofs it goes through are matches of the rule in that graph, the
  ones that extend the top-level anchor, so one reconstruction is linear in the number
  of matches that the rule has there, and those were all found when the state was
  explored. Measured on the fixture of step 1 (2187 matches, an event of eight
  records each): 2.7 s for all 2187 reconstructions, so 1.2 ms for one and about 1 µs
  for a proof built and compared. For the match emphasis that is nothing. It counts
  where every event of a state is re-proved, which is quadratic in the matches of the
  rule: a Prolog query over all transitions, and the survivor test of step 2e.
- **Who asks for a reconstruction.** On master: `RuleTransition.getProof` and
  `RuleApplication.getMatch`, for the match emphasis of the Simulator and the Prolog
  predicates `transition_match` and `ruleevent_match`. Nothing on the exploration path.
  On `incremental-matching` also `MatchCollector.survives`, for basic events of rules
  with a dangling edge check; composite events are not re-proved there, their calls
  are searched anew (`Loss.REMATCH`).
- **Seen in passing**: `CompositeEvent.equalsEvent` compares the two event arrays by
  length and by containment of one in the set of the other, so `[e1, e2]` equals
  `[e1, e1]` but not the other way round. The hash (a sum) differs, so a hash
  collection will hardly ever ask. Event arrays do hold duplicates: two instances of a
  subrule with the same anchor images. (Repaired in step 2: a bag comparison, with
  `CompositeEventTest`.)

## 3. The proposal in one paragraph

Give every level with an indeterminate operator a record of its own, so that a draw is
part of the event wherever it is made; let the reconstruction of a composite event be
*guided* by the records of that event instead of enumerating proofs and comparing; and
lift the ban once both are there. The guide does two things. For a draw it supplies the
recorded outcome, which is item 2 of the issue. For everything else it only prunes: a
match of a sub-level that the event has no record for ends that branch of the search at
once, and an existential level is matched from its records, not from all its
alternatives. The test that the events of the proof equal the stored event stays as the
last step, once per proof that gets there, so correctness does not rest on the pruning.

## 4. Part A: guided reconstruction of composite events (items 2 and 3)

Needed for part B, where a draw can only be supplied and never found by comparing.
Without draws it is an optimisation of modest value on master (see "what that costs"
in section 2): a reconstruction no longer goes through the matches of the rule that
come before its own. The pruning for levels without a draw (left column of the table
below) costs little once the guide exists, and is what step 2e would use.

**The guide.** An interface in `match` (the package cannot see `transform`), something
like `MatchGuide` with one method from a subrule to the anchor image arrays of its
records; implemented from the event array of a `CompositeEvent`, grouped by rule, kept
in the event's cache. `getMatch` hands it to the event matcher; the plan search carries
it in its `Search` and `ConditionSearchItem.QuantifierRecord` passes it down to the
matcher of each sub-condition.

**What a quantifier record does with it**, for a sub-condition C under a context map:

| C is | without a draw | with a draw (part B) |
|---|---|---|
| universal, with records | `findAll` as now; fail unless the anchor images of every match found are among the records that agree with the context | one seeded search per record that agrees with the context |
| existential, with records | one seeded search per record that agrees with the context, in place of all alternatives | the same |
| without records | as now | does not occur: part B gives such a level records |

"Agrees with the context" is equality on the anchor keys that lie in the root of C. A
seeded search is a search of C from its root *and* the anchor of its rule; that is a
second matcher per condition, made lazily by `MatcherFactory.createMatcher(condition,
seed)` as the event matcher of the top level is now, and needed only for the levels
that seed.

**The result** is the first proof of the first tree match whose events equal the
stored event, as now, but the tree matches that reach that test are few: a top-level
match with a wrong universal sub-match is given up at that sub-level, and an
existential level has one alternative per record, so the product over universal
instances has one factor per instance in the ordinary case. `extractProof` of
`CompositeEvent` keeps its shape and loses its cost; `testEvent` becomes
`getMatch(source) != null`.

**What stays expensive**: a rule whose top-level anchor is weak (a Petri-net firing
rule whose transition node is in no anchor). The event matcher still visits every
top-level match that extends the anchor, now at the price of one failed sub-level each
instead of a full proof set. The remedy would be to seed the top level from the roots
of the recorded sub-matches (bottom-up); not proposed here, see section 7.

**As built (step 2, 2026-12-14).** The table's left column and the "without records"
row, as proposed. Where the code asked for something else or something more:

- *The guide is a class*, `match.MatchGuide` (rule to the set of its anchor image
  lists, insertion-ordered, duplicates dropped), which the composite event fills from
  its event array and keeps in its cache. No interface: `match` can see everything
  the guide needs, and there is one implementation.
- *A search with a guide tests its seed map* (`Search.isValidSeed`). The plan search
  takes seeded elements as found (`SeedSearchItem` has a dummy record): no seeded
  element is tested against the graph or against another seeded one. That is sound
  for the anchor map of the top level, which is a restriction of a match. The seed
  map of a seeded sub-level search is a context map plus a record, and since records
  are flat the two may come from different instances of the level above. "Agrees
  with the context" (equality on the shared keys, tested when the two maps are
  merged) does not cover the pairs of one root-only and one anchor-only key: such a
  seed map can be extended to a match that is not injective or that lets an eraser
  edge share its image. So with a guide the search tests, for the seeded elements,
  what it tests for found ones: presence in the graph, edge ends, injectivity, eraser
  conflicts. Presence was only an assertion so far (`isCorrectFor`); with the test,
  a guided reconstruction on a graph that lost an anchor image gives `null`, which is
  what step 2e needs.
- *An optional existential level (`existsx`) that the guide empties counts as failed,
  not as vacuous.* Such a level gives a `TRUE` match if it has no match. If it has
  matches but none with a record (or none left by the guide further down), a `TRUE`
  match would stand for a proof in which the level is skipped, which is not a proof
  of the rule; and under another match of the top level than the stored one, its
  events can equal the stored event. So the record then looks for one match without
  the guide, and makes the match `FALSE` if there is one.
- *The failure of a universal level may not remove an instance of a universal level
  above it*, since every instance is part of every proof. The test against the
  records is left out where the search plan is that of a universal condition. With
  alternating quantifiers this never applies; nothing in the search depends on the
  alternation, and I did not find where the rule format enforces it.
- With these two, the guided search is sound by induction over the condition tree
  and not only because of the final test: every proof of a guided tree match is a
  proof of the tree match that the search without a guide finds for the same
  pattern map. The guide takes away matches of existential levels and of the top
  level (alternatives), and never an instance of a universal level. It is complete
  for the stored proof: nothing on the path of that proof is taken away.
- *An existential level without a recorded match* gives a `FALSE` match and the
  search of the level above goes on, as it does without a guide; the tree match then
  has no proof. Failing at once would be cheaper. Not done: a `FALSE` match is right
  where a universal level has more than one existential child.
- *The bag comparison of `equalsEvent` is needed by the guide*, not only tidier: with
  an anchor that does not reach into the root, the guided search offers exactly the
  proofs whose events are the stored records in other numbers (rule `share` of the
  fixture).
- *Measured*: `testWitnessChoice` (all 243 and all 2187 events, and the enumeration
  of the matches) 2.2 s without the guide and 0.2 s with it, same machine, same day.

**Not chosen:**

- *Widening the top-level anchor by the roots of all subrules*, which would make the
  context of every sub-level known. It changes event identity for existing grammars
  (two firings that differ only in an unanchored reader node become two transitions).
- *A tree-shaped composite event* that links each record to that of its parent
  instance. Exact, but reading levels have no record to link through, and event
  equality, hashing and ordering would all change.

## 5. Part B: recording and replaying sub-level draws (items 1, 2 and 4)

**B1. A level with an indeterminate operator is a rule.** `PatternBuilder.Level.isRule`
is also set in `addOperator` for an indeterminate operator; the level then gets a rule
with equal sides, `getIndeterminates` finds its operators, and `Rule.isIndeterminate`
is true for the rule as a whole, which is what `MatchCollector` asks.

**B2. Such a level contributes a record.** Three places test "modifying" where they
mean "contributes a record", and get one predicate on `Rule` instead (locally
modifying or with an indeterminate operator of its own; a name like `hasRecord`):
`RuleEvent.collectEvents`; `DefaultAnchorFactory.newAnchor`, where the anchor of a
subrule is merged into that of its parent; `ConditionSearchItem.setRelevant`, which
would otherwise let the search stop at the first match of a reading level. Since
step 2 there is a fourth, which must say the same as the first:
`ConditionSearchItem.QuantifierRecord.find`, where a level counts as recorded.

**B3. The anchor of such a level identifies the instance.** This is the one point
where the issue's text is not enough. With the target alone in the anchor, the records
of a reading universal level are bare values: for `forall x: test randomInt(10) <
x.val` the event would say "3 and 7" and not for which `x`, and a replay could give 7
to a node it does not pass for. So: the anchor of a level below the top that has an
indeterminate operator also holds the non-value nodes of its LHS, root nodes included,
in a canonical order. Then a record is (instance, outcome) and the seeded search of
part A replays it. This concerns only rules that are errors today, so no existing
event changes. The top level keeps its anchor: it has one instance.

What is left open by B3 are *twins*: two instances of a level with the same images for
all its nodes. They exist when a level does not refer to what tells the instances of
its parent apart, and on multigraphs through parallel edges. Twins are interchangeable
for everything the level can test, so the guide deals their records out in order, one
per instance. That needs a fixture; it is the least certain piece of the design.

**B4. Replay, not re-validation.** A universal level with a draw is rebuilt from its
records alone (right column of the table): whether an instance exists may depend on
its draw, and an instance whose draw failed left no record, so "all matches" cannot be
recomputed. The levels below it are functions of its matches again and are checked as
in part A. In the code of step 2 that is `findRecorded` for a universal level too.
Two things then need a second look. The soundness argument of part A rests on the
instances of a universal level being recomputed, which is given up here by design:
what replaces it is that the records of such a level say all there is. And
`MatchGuide` drops duplicate records, which is right for seeding in part A and wrong
for twins (B3), where the number of equal records is the number of instances.

**B5. Lifting the ban.** The exception in `addOperator` goes; `allRandom` is enabled
again (its fixtures are still there; the expected values of rule `random` shift back,
as the commit that disabled it describes); golden master, change log of 8.1.0 or
later, syntax help if it mentions the restriction, and an entry on the list of pending
web-manual texts.

**Consequence for state spaces**: two matches that differ only in a draw on a reading
sub-level become two events, hence two transitions, as they already are on the top
level. Only for rules that are errors today.

**Not chosen:**

- *A trace of the outcomes in the order of invocation.* The match is found by the rule
  matcher and reconstructed by the event matcher, with different plans, and the order
  of a graph's elements is not stable across the reconstruction of a state.
- *Keeping the proof with the event.* Events are kept minimal on purpose; a proof per
  stored transition is what the anchors avoid.
- *Pushing the operators of a universal level down to its existential child*, as
  happens with nothing else: a test on the draw would then fail the rule instead of
  leaving out the instance.
- *Allowing draws on modifying levels only* (no B1 to B3, just part A and the seeding).
  It covers `allRandom` and little else, and the rule that separates allowed from
  forbidden is hard to explain to a user.

## 6. Steps and tests

Each step is a commit series that can go to master by itself.

1. **The oracle: built 2026-12-14**, three tests in `EventProofTest`, test code and a
   fixture only. `testRuleFixtures`: every rule of every grammar under `junit/rules`
   that compiles, on every start graph of it (the graphs named after a rule, as in
   `RuleApplicationTest`), every match: the proof reconstructed from its event is
   there and gives the event back. `testSampleTransitions`: the same for every rule
   transition of seven explored samples with quantified rules, whose events come from
   the record of the state space. Together 2970 events, 441 of them composite, all
   reconstructed on master; 4.5 s. `testWitnessChoice` on the new fixture
   `junit/transform/witnessChoice.gps`: every `A`-node chooses one of its three
   `B`-nodes, so 243 matches for five nodes and 2187 for seven, each with its own
   event; all events of the smaller graph and every fiftieth of the larger. The
   larger one in full is the measurement of section 2, and becomes the test once part
   A is there.
2. **Part A: built 2026-12-14.** Guide, seeded sub-level matchers,
   `QuantifierRecord`; section 4 says under "As built" what differs from the
   proposal. `testWitnessChoice` now tests all events of the larger graph, and that
   the guided search leaves one proof where the other finds 2187. Two rules were
   added to the fixture for what the proposal did not foresee: `share` (an anchor
   that does not reach into the root: `testSharedWitness`) and `adopt` (an optional
   level under an empty top-level anchor: `testOptionalWitness`); the oracle also
   tests that a reconstructed proof is a proof of the rule. `CompositeEventTest`
   for the bag comparison. Gate run: null check, fast suite, determinism and
   grammar-smoke skills; the GUI tests (the match emphasis is the user) were still
   to be run when this was written, see the state file.
3. **Part B.** B1 to B5 in one series, since nothing of B1 to B3 can be reached while
   the ban stands. Fixtures next to `allRandom`: a draw that is only tested on a
   universal level, a draw on an existential level below a universal one, a draw
   handed to a deeper modifying level, a sum over draws (a set operator whose argument
   is drawn), a pair of twins. Gate as for step 2, plus `ExplorationTest`.

Estimate: step 1 small, steps 2 and 3 a session each.

## 7. Which branch

**Recommended: off master, as this branch is**, with the performance use left to
`incremental-matching`.

- The issue is a user-facing restriction and a defect of the match display. Nothing in
  parts A and B needs what `incremental-matching` adds, and on master no consumer is
  on the exploration path, so the steps are gated by tests, not by A/B runs.
- On `incremental-matching` it would reach master only with that branch as a whole,
  at a date nobody knows, and miss 8.1.0. Step 2e, the consumer there, is gated on
  measurements and may never be built for the universal level (the note on that branch
  says the nested rule of linear leader election is not a case for it).
- The decision of 2026-12-04 ("items 2 and 3 of gh #911 open step 2e, not pulled
  forward") was about the order inside that branch: not before the survivor test. It
  is met either way, since master is merged into that branch regularly.
- Overlap, from `git diff master incremental-matching`: `CompositeEvent`,
  `AbstractRuleEvent`, `ConditionSearchItem`, `TreeMatch`, `DefaultAnchorFactory`,
  `PatternBuilder` and `OperatorNodeSearchItem` are equal on both. The steps also
  touch `PlanSearchStrategy` (its `Search`), `Matcher`, `Rule` and `RuleEvent`, which
  that branch changed elsewhere in the file; I expect a small merge, and have not
  tried one.

**What then belongs on `incremental-matching`, later, as the opening of 2e**: the
survivor test for composite events through the guided reconstruction (it is exactly
"does this event still have a proof here"); the search for sub-matches that an
application *added*, which no reconstruction finds; seeding without a map, as
`SeedTest` does for basic events, once the reconstruction is on the hot path; and the
bottom-up seeding of weak top-level anchors if rows show it.

**The case for `incremental-matching` instead**: the guide would be designed with its
demanding consumer at hand and measured by the harness there, and there is no merge.
I would take that road only if gh #911 is wanted for 2e and not for a release before
that branch lands.

## 8. For Arend to decide

Decided 2026-12-14: all four as recommended ("go ahead with step 1, with the decisions
taken according to your recommendations").

1. **Base**: master (recommended) or `incremental-matching` (section 7).
2. **Instance identity in the anchor** (B3): the nodes of the level in the anchor of a
   sub-level with a draw (recommended), or the target alone with a replay that may put
   an outcome at another instance than exploration did.
3. **Scope of what is allowed** after the ban: every quantified level (recommended),
   or modifying levels only.
4. **`equalsEvent`** as a multiset comparison: in step 2 (recommended, with a test
   first that shows the asymmetry), or left alone.
