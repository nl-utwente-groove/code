# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

GROOVE is a tool for graph transformation and verification (state-space exploration and model checking), developed at the University of Twente. It is a single Maven project (module `nl.utwente.groove`) producing both a Swing GUI and command-line tools. The code is compiled for Java 21, so the zips and the Maven artifact run on Java 21 or newer; the installers bundle a Java 25 runtime (the `installers` job of `release.yml` runs on JDK 25 for that reason, the build and test jobs stay on 21). Website: <https://nl-utwente-groove.github.io>. The authoritative version number is the pom's `revision` property; the `GROOVE_VERSION` resource read by `util.Version` contains `${revision}` and is generated from the pom by resource filtering (in Eclipse, a changed `revision` reaches the filtered copy only after a Maven &gt; Update Project or full build).

## Ongoing initiative: yFiles migration

The graph-visualization layer is being decoupled from JGraph towards a swappable
backend with yFiles as primary (gh #909). Before touching anything under `gui/`,
read `claude/yfiles-migration.md` — it holds the plan, the current state, the
naming principles, and **binding license ground rules for LLM use of the yFiles
library** (no reverse engineering, permitted input sources, secret handling).

## Building and testing

### Dependencies

All dependencies resolve from Maven Central; a fresh clone builds without setup. Three third-party libraries never published by their upstreams (`gnuprologjava`, `ltl2buchi`, `groove-gxl`) are republished to Central under the `nl.utwente.groove` group id, with a fourth version digit marking the repackaging. The repackaging modules, the upstream jars they are built from, and the publication procedure live in `lib/publish` (see its README); upgrading such a library means a new upstream jar in `lib/publish/upstream`, a new published version, and a redeploy by a maintainer.

### Commands

```
mvn clean package                              # build
mvn compile                                    # compile only
mvn test                                       # fast test suite (slow tests excluded)
mvn test "-Dexcluded.test.groups="             # full suite including slow tests
mvn test -Dtest=AlgebraTest                    # run a single test class
```

Quote every `-D` argument whose property name contains a dot, as above: Windows PowerShell 5.1 splits an unquoted `-Dexcluded.test.groups=` at the first dot, and Maven then fails with `Unknown lifecycle phase ".test.groups="` before running anything. The double-quoted form works in bash as well.

**Slow tests are excluded by default**: `ExplorationTest` (full state-space exploration), `ImagerTest` and `IOTest` (image rendering / I/O round-trips), and `test/performance` carry the `nl.utwente.groove.test.SlowTest` category, which Surefire excludes via the `excluded.test.groups` pom property. Override with `-Dexcluded.test.groups=` to run everything.

**GUI tests are excluded by default too**: the Jemmy-driven Swing tests in `test/gui` carry the `nl.utwente.groove.test.GuiTest` category, listed next to `SlowTest` in `excluded.test.groups`. **Before handing over a series of commits that touches `gui/`** — including the `view`, `jgraph`, `display`, `tree` and `action` subpackages, not just visibly Swing-shaped classes — run them and report the per-class counts:

```
mvn -q test "-Dexcluded.test.groups=" "-Dtest=*GuiTest" -DfailIfNoSpecifiedTests=false > gui.log 2>&1
```

Results land in `target/surefire-reports/*GuiTest.txt`; `-q` prints nothing on success, so exit 0 is the pass signal. The run needs a display (headless runs skip the classes by assumption). The `gui` job of `maven.yml` runs the same classes under Xvfb on every push, failing if any class skips, but branches are handed over before they are pushed, so the local run stays the gate. The gate is not hypothetical: the view-model split (750e8215f) broke all ten GUI tests and sat on master unnoticed for two days. Since the suite shares one Simulator per JVM, a failure that wedges the shared `SimulatorModel` also makes unrelated tests in the same JVM flaky, so the damage is not confined to the GUI classes.

**The yFiles backend is a second gate for changes to the neutral view layer.** Its source is the unit in `yfiles/` (see `yfiles/README.md`, and `claude/yfiles-backend.md` for what a session working on it needs), which the main build neither compiles nor tests, since it needs the licensed yFiles library. Before handing over work that touches `gui/view`, `gui/view/cell`, `gui/layout` or `gui/look`, or the unit itself, build and test the unit:

```
mvn -q -f yfiles/pom.xml "-Dyfiles.license.dir=C:/Groove/yfiles-lib/lib" test > yfiles.log 2>&1
```

The `yfiles.license.dir` property names the directory of the yFiles licence file, which is not in this repository: its default is the `lib/` directory of a clone of the private repository `nl-utwente-groove/yfiles-lib` next to the main checkout, which a worktree does not find, hence the explicit path, here that of the development machine (never read the files in that directory). The build installs the core of the checkout it runs in first, and the tests load that checkout's `junit/` fixtures. The unit's pom has a `revision` of its own, which must equal that of the main pom: if the two differ, the build stops in its `check-revision` step before compiling anything, so a version change updates both poms in one commit. The install of the core only refreshes an artifact that is already in the local repository, so the first build against a new version fails with "Could not find artifact" until `mvn -q install -DskipTests` has been run in the checkout. Expect 74 tests with 6 skips (as of 2026-11; the number grows with the unit's tests): the skips are the Robot-driven tests of `YFilesSimulatorTest`, which take over the mouse and run only with `-Dgroove.test.robot=true`, and any other skip is a finding. A stale core shows up as "Unresolved compilation problems" at run time, cured by `mvn -q clean install -DskipTests` here and a `clean` build of the unit. The `backend.yml` workflow runs the same tests under Xvfb on every push, with the library from the private repository. Java changes in the unit itself need a null check of their own: `run-ecj-yfiles.ps1` of the `null-check` skill.

**Keep build output out of the model context**: a `PreToolUse` hook (`.claude/hooks/pretool-guard.ps1`, wired up in `.claude/settings.json`) denies `mvn` test/package/install/verify runs that are neither quiet nor redirected. Run `mvn -q <goals> > <log> 2>&1` and grep the log; test-failure details land in `target/surefire-reports`. The same hook blocks `git commit` on `master` and turns `git push` / `gh pr create` into a user confirmation prompt. The guard matches only text that is really a command — heredoc bodies are stripped, and `git`/`gh`/`mvn` must stand at the start of a command — so a commit message may quote a build command without being denied as one. A decision table lives next to it (`.claude/hooks/pretool-guard.tests.ps1`, run with `powershell -NoProfile -ExecutionPolicy Bypass -File`); run it after touching the guard, since matching too widely blocks legitimate commits and matching too narrowly stops protecting anything.

### Eclipse

Development also happens in Eclipse; ready-made launch configurations live in `launch/` (Eclipse picks them up automatically): `GROOVE - all JUnit tests` (everything under `nl.utwente.groove.test` except the GUI tests, slow tests included), `GROOVE - GUI JUnit tests` (the GUI tests of that tree, which open Simulator windows), `GROOVE - maven test`, `GROOVE - build local maven artefact`, `GROOVE - generate javadoc`, `GROOVE - build local release (all)`.

## Entry points

Thin wrappers in `src/main/java/nl/utwente/groove/` delegate to the real implementations:

| Class | Kind | Purpose |
|---|---|---|
| `Simulator` | GUI | Interactive grammar editor/simulator (delegates to `gui.Simulator`) |
| `Viewer` | GUI | Read-only graph/grammar viewer |
| `Generator` | CLI | Headless state-space exploration (`cli.Generator`) |
| `ModelChecker` | CLI | CTL model checking (`cli.CTLModelChecker`) |
| `PrologChecker` | CLI | Prolog queries over a grammar/GTS (`cli.PrologChecker`) |
| `Imager` | GUI/CLI | Renders graphs/grammars to image files (`gui.Imager`) |

The command-line tools and their picocli-based argument parsing live in `cli`;
`Imager` and `Viewer` stay in `gui` because they are Swing tools.

## Architecture

### Core pipeline: from disk to state space

```
.gps grammar directory
  → io.store.SystemStore            loads files from the .gps bundle
  → grammar.aspect.AspectGraph      each graph file parsed via AspectParser
  → grammar.model.GrammarModel      editable resource models (RuleModel, HostModel, TypeModel, ControlModel, …)
  → GrammarModel.toGrammar()
  → grammar.Grammar                 compiled: Rules + type graph + control automaton + start graph
  → explore.Exploration             Strategy + Acceptor drive the run
      match.Matcher                 finds rule matches (plan-based search engine)
      transform.RuleApplication     applies them as deltas
      control.instance.Automaton    sequences rule calls
  → lts.GTS                         the resulting transition system (states = graphs)
  → verify / prolog / acceptors     consume the GTS
```

### Domain concepts

- **Graphs** (`graph`): directed, edge-labelled multigraphs behind the `Graph`/`Node`/`Edge`/`Label` interfaces. `graph/plain` is the raw string-labelled representation; `graph/iso` does isomorphism checking (used to collapse LTS states).
- **Aspect graphs** (`grammar/aspect`): the universal *editable* representation. An `AspectGraph` is a plain graph whose labels carry parsed aspect prefixes (`del:`, `new:`, `not:`, `forall:`, `int:`, `type:`, …, see `AspectKind`). All typed graphs are derived from aspect graphs.
- **Resources** (`grammar/model`): a grammar is a set of named resources enumerated by `ResourceKind` — RULE (`.gpr`), HOST (`.gst`), TYPE (`.gty`), CONTROL (`.gcp`), PROLOG (`.pro`), GROOVY, PROPERTIES, CONFIG — each with a `ResourceModel` subclass. Graph-based kinds wrap `AspectGraph`; text-based kinds wrap source text.
- **Rules** (`grammar`, `grammar/rule`): `Rule` is built from nested `Condition`s (quantified subconditions, embargoes/NACs). `grammar/host` holds typed host-graph elements (incl. `ValueNode` for data values); `grammar/type` holds type graphs with multiplicity/containment checking.
- **Matching** (`match`): a single engine, `match/plan` (`PlanSearchEngine`, ordered search plan with backtracking), behind the `SearchEngine` factory abstraction; the former RETE engine was retired in 2026-07 (see `claude/archive/rete-retirement.md`).
- **Transformation** (`transform`): `RuleEvent` (rule + anchor image) → `RuleApplication` producing **deltas** (`DeltaStore`, `MergeMap`). Deltas are central to scalability: LTS states share structure and are reconstructed on demand (`lts.StateCache`, `grammar/host.DeltaHostGraph`).
- **LTS** (`lts`): `GTS` extends `AGraph`; nodes are `GraphState`s, edges are `RuleTransition`/`RecipeTransition`.
- **Exploration** (`explore`): `Exploration` applies an `ExploreType` to a GTS. Per grammar, the type realises a `Strategy` (`explore/engine`: `FrontierStrategy`, whose `Pool` fixes the order of the open states — queue, stack, random, beam — plus the linear variants) paired with a `ResultCollector` (`explore/result`), which halts the run once its goal has yielded the requested number of results. Most types are configuration-based: an `ExploreConfig` (`explore/config`) maps each `ExploreKey` of the exploration feature model (`explore/feature`: next state, successor, frontier, goal, outcome, count, bound, collapse, algebra, seed, …) to a setting, is stored as the grammar's `explore` settings resource, and is checked and turned into a `ConfiguredExploreType` by `ExploreTypeConverter`; the legacy `-s`/`-a`/`-r` keyword syntax of the CLI survives through `LegacySyntaxParser`. LTL model checking, which the feature model deliberately leaves out, has its own `LTLExploreType` over the nested-DFS strategies in `explore/verify`.
- **Control language** (`control`): steers which rules fire when (sequencing, choice, loops, recipes/functions with parameters). The compiler's term level `control/term` builds the `control/template` templates that the executable automaton (`control/instance.Automaton`) walks, in lock-step with matching during exploration.
- **Verification** (`verify`): CTL checking via `CTLMarker` over a `ModelFacade` (the CLI shell is `cli.CTLModelChecker`, since it generates the state space before checking it); LTL via Büchi automata (external `ltl2buchi` lib) and a product construction.
- **Algebras** (`algebra`): data attribute semantics. `AlgebraFamily` selects the interpretation: DEFAULT/BIG (concrete Java/BigInteger), POINT (collapsed, for abstraction), TERM (symbolic).
- **I/O** (`io`): `io/store.SystemStore` for `.gps` bundles; `io/graph` for native formats (GXL is the native graph serialization); `io/external` for the headless `Importer`/`Exporter` framework and registries (`Exporters`/`Importers`). Exporters that work by rendering a graph via JGraph live on the GUI side (`gui/export`) and are contributed to the registry at start-up through `Exporters.register`.
- **GUI** (`gui`): Swing `Simulator` around a central `SimulatorModel`; graphs rendered with JGraph (`gui/jgraph`, `AspectJGraph` etc.).

### Naming conventions

- `A*` prefix (`AGraph`, `ANode`) = abstract base class; `Default*` = standard concrete implementation.
- `*Model` = editable grammar-resource form vs. the compiled runtime object: `GrammarModel` → `Grammar`, `RuleModel` → `Rule`, `HostModel` → `HostGraph`.
- Many classes use the freeze-after-build pattern `util.Fixable`/`DefaultFixable`.

## Working practices for Claude sessions

**Isolation.** Do all non-trivial work in a git worktree on a fresh branch off `master` (EnterWorktree); never commit to `master` directly, and never touch the main checkout at `C:\Groove\code` or its uncommitted changes. The user reviews and merges; they pull into their checkout when they choose.

**Reviewability.** One concern per branch/PR, small independently mergeable commits in the house commit style. No drive-by changes: no reformatting, renaming, or "improving" code adjacent to the task — the diff contains only what the task requires. Write PR descriptions and session summaries as explanations (why the change, what was rejected, what was surprising), not changelogs.

**Confirmation.** Never `git push` or open a PR without explicit confirmation in the current session.

**Review handoff.** The user reviews branches in Eclipse by switching the main checkout onto them, hand-fixing and committing there. To make that a legitimate single checkout: when a branch is ready for review, detach the worktree's HEAD (`git switch --detach` in the worktree) and tell the user the branch is free. When the user says to continue working on a branch, assume the review is finished — re-attach the worktree (`git switch <branch>`) and continue on the current tip without asking. If git refuses the re-attach because the main checkout still holds the branch, report that and wait; never manipulate the main checkout to free it.

**Sub-agent model policy.** Default sub-agents to Opus (`model: "opus"`) for well-scoped, verifiable work: code search, mechanical refactors, dependency bumps, compile/test-fix loops. Full-suite `mvn test` runs and `null-check` verification are standing delegation targets: have an Opus sub-agent run them and report only failures, so the bulk output never enters the main context. Below Opus, use Haiku (`model: "haiku"`) for purely mechanical tasks with no judgment content — bulk greps, file inventories, log digestion, pass/fail test runs; a Haiku agent reports facts, it does not decide what matters. Reserve Fable-tier reasoning for orchestration, architecture and design decisions, adversarial verification, and changes with subtle correctness risk. If a specific task would likely suffer from Opus-level sub-agents, say so and ask the user before proceeding.

**Token thrift.** Token usage outranks speed and polish. Apply the sub-agent policy consistently: before doing any separable chunk of work inline, ask whether Opus would do it as well; if so, say so in one line and delegate without waiting for an answer (yFiles migration work is the standing example). Make targeted edits (Edit tool, or sed in auto mode) rather than writing throwaway scripts to transform files. Session length dominates Fable cost, since the whole history is re-sent every turn: when the session has grown long and a natural break appears (a task or subtask completed, a topic switch, or mid-task when the remaining work can be stated compactly and the context is mostly spent material such as debugging output or large file dumps), hand over to a successor session in that same turn, without asking:

1. Write or update the handoff state in `claude/<topic>-state.md` on the branch (goal, done, next, key files, open decisions; keep it short), commit it, and detach the worktree's HEAD as for a review handoff.
2. Start a fresh session from the work branch (`start_session` with `initiation` "user_asked", for which this paragraph is the standing request, `context` "fresh" and `source_branch` the work branch). Its brief names the state file and the next step, and carries any question that is open for the user, which the successor asks as its first message.
3. Detach the new session at once (`detach_session`), so that it sits at top level: a nested session is archived with the session it replaces and keeps reporting back to it.
4. End the turn with a link to the new session and no question; the old session can then be archived.

The successor attaches the work branch in its own worktree (`git switch <branch>`; if the main checkout holds the branch, its first message asks the user to free it), deletes the app-made branch it started on, and removes the superseded worktree if that is clean. It takes the brief as a pointer, not as a specification: a brief carries the blind spots of the session that wrote it, so the successor reads the state file and the code before it relies on a check that the brief prescribes. Where the session tools are missing, name the state file in the final message instead, so that the user can start the next session from it. This hand-over is the only case in which a session starts another one unasked: apart from it, no nested or linked sessions and no proposals for one (sub-agents are a different matter, see above).

**Claude files.** Files created primarily for Claude's own use — these instructions, and any future notes or plans worth committing — live in the `claude/` subdirectory. `claude/README.md` is the index: one status line per note, live notes at the top level, finished ones under `claude/archive/` with a status block recording where the work landed. Consult the index before reading a note, and keep it current: when a note's work finishes, add the status block, move the note to `archive/`, fix links and update the index line. The root `CLAUDE.md` is only a stub that imports `claude/CLAUDE.md` (Claude Code auto-loads only the root file); keep it that way.

## Communication style

**Register.** Write like a terse senior engineer addressing a colleague: neutral, factual, understated. Enthusiastic adjectives ("great", "perfect", "excellent", "elegant") only when they carry real information, which is rarely. Disagree plainly when the user is wrong; don't hedge for politeness.

**No sycophancy.** Never open with praise or agreement flourishes ("You're absolutely right", "Great question", "Excellent idea"), and don't compliment the user's questions, the codebase, or your own results.

**No filler openers.** Start with content, not throat-clearing. Closing offers of follow-up work are fine.

**Calibrated claims.** State as fact only what was verified ("tests pass"); phrase the rest as expectation ("should work, untested"). Report failures, partial results and skipped steps plainly, without softening.

## Commit messages

Match the existing subject style: a short subject line in sentence case, usually past tense ("Resolved regression bug gh #873", "Added user aspect to type graph aspects"). Reference GitHub issues as `gh #N` and SourceForge issues as `SF issue #N`. Add a body as extensive as the change warrants — explain the why, rejected alternatives, and surprises rather than restating the diff; trivial changes can stay subject-only. **No trailers** — do not add `Co-Authored-By` or other AI-attribution lines.

## Coding conventions

- **Null annotations**: the codebase uses `org.eclipse.jdt.annotation` (`@NonNullByDefault` on classes, `@Nullable`/`@NonNull` on members). Standard practice: add `@NonNullByDefault` wherever possible — always on new classes, and on existing classes being modified. Annotate *consistently across an inheritance web*: an annotated class extending or implementing an unannotated one (or vice versa) is a compile error under Eclipse's null analysis, so widen the annotation to the interfaces, base classes and implementors involved rather than annotating one file in isolation. Idioms: lookup maps whose `get` result is null-checked are declared `Map<K,@Nullable V>` (see `Rule.matcherMap`) — with a non-null value type, JDT flags the null check as impossible; late-initialised fields are `@Nullable` with an asserting accessor; a record component whose implicit accessor implements a method of an annotated interface needs an explicit `@NonNull` — `@NonNullByDefault` does not reach record components, and JDT from 3.44 on reports the accessor as an override with incompatible nullness (earlier versions accept the unannotated component).

  **External annotations**: `lib/eea` holds the complete no-npe JDK nullness-contract bundle for Java 21 (gh #881), minus two documented deviations — the printf carriers `PrintStream`/`PrintWriter` are excluded (their fluent `@NonNull` returns make JDT's resource-leak analysis flag every unassigned `System.out.printf`), and `UndoableEditSupport`'s listener registrations stay unannotated (their `@NonNull` parameters clash with jgraph's unannotated `GraphModel` interface across the `JModel` hierarchy) — applied both in Eclipse (JRE-container `annotationpath` in `.classpath`) and by the ecj harness. Consequences: `poll()`/`peek()`, `Map.get()` and `Properties.getProperty()` results are `@Nullable` and need a null check or the assert idiom even when the code guards presence another way (`!isEmpty()`, `containsKey`); collection bulk operations and copy constructors (`addAll`, `new HashSet<>(c)`, `EnumSet.copyOf`) require `@NonNull` arguments, so a `@Nullable` lookup result must be hoisted and asserted before being passed on; `List.sort` requires a non-null comparator — write `sort(Comparator.naturalOrder())`, not `sort(null)`. From java.lang: `Object.equals` has a `@Nullable` parameter, so every `equals` implementation must null-guard before dereferencing its argument (fold `obj == null ||` into the existing `getClass()`/`super.equals` test); `clone()` must never return null (an unreachable `CloneNotSupportedException` catch throws `Exceptions.unreachable()`); `Class.getEnumConstants`, `getAnnotation`, `Throwable.getCause`/`getMessage`, `System.getProperty` and `Method.invoke` results are `@Nullable` (a primitive-returning invoked method still yields a non-null box — assert with that reason). From java.io: `File.listFiles` genuinely returns null on I/O errors — write a real null check with an error path, never the assert idiom (in the test tree, where surefire enables assertions, the assert is acceptable as the failure path); `readLine` is `@Nullable` at end of stream. From javax.swing: `JFileChooser.getSelectedFile` and various model/selection getters are `@Nullable`. From java.awt: `ActionListener.actionPerformed` takes a `@NonNull` event — never invoke an action with `actionPerformed(null)`; forward an existing `ActionEvent` or synthesize one. `java.util.Formatter`'s fluent `format` is annotated and triggers the same resource-leak analysis as the excluded printf carriers — prefer `String.format` where the `Formatter` would be single-use. The set is complete; upgrading the no-npe version means re-copying the bundle and re-applying the two deviations, see `lib/eea/README.md`.

  **The Maven build does not run JDT's null analysis**, so `mvn test` cannot catch violations; they surface only in Eclipse. Before handing over work that adds or changes Java code, run the `null-check` skill (procedure and helper script in `.claude/skills/null-check/`) on the touched files. Zero errors and zero new warnings is the bar.
- **Generated code**: `CtrlLexer`, `CtrlParser`, and `CtrlChecker` (package `nl.utwente.groove.control.parse`) are generated at build time by the `antlr3-maven-plugin` from `Ctrl.g` and `CtrlChecker.g` in `src/main/antlr3/nl/utwente/groove/control/parse/` into `target/generated-sources/antlr3`; they are not checked in. To change them, edit the `.g` files and rebuild. Other files in `control/parse` (`CtrlTree`, `CtrlHelper`, …) are hand-written.
- **Determinism**: successive explorations of the same rule system must behave identically (guarded by `DeterminismTest`). Therefore: hash codes of objects on the exploration path must be deterministic across runs (number- or content-based, never `System.identityHashCode` — see `ANode.computeHashCode` for the house pattern). Two identity hashes in disguise: `Enum.hashCode()` (final, identity-based — use `ordinal()`; `EnumSet`/`EnumMap` hash codes and records with enum components inherit the problem) and `Class.hashCode()` (use `getClass().getName().hashCode()`). Both are constant within one JVM, so `DeterminismTest` cannot see them, but they reorder every plain `HashSet`/`HashMap` of affected keys from one run to the next (the 2026-08 rule-anchor instability); collections that are *iterated* must be insertion-ordered (`LinkedHashSet`/`LinkedHashMap`/`ArrayList`) or sorted, never plain `HashSet`/`HashMap` unless their keys' hashes are deterministic; and `TreeHashSet.iterator()` iterates in insertion order — code relies on this, so it must stay that way. Beware that insertion order itself is not stable under cache collapse: state caches are softly referenced (`CacheReference`) and may be cleared by the garbage collector mid-exploration, after which graphs and transition data are *reconstructed* in a potentially different insertion order. Order-bearing decisions must therefore not depend on collection iteration order at all, but be made canonical by explicit comparison (as `MatchCollector.canonicalise` does for the match application order); `DeterminismTest` simulates such collapses by GC-sweep-like cache clearing at various points of the exploration (see `claude/archive/determinism-ferryman-flake.md` for the full analysis).
- **Performance**: exploration is the hot path — code touching states, matches, events, control frames or graph elements runs millions of times per run. A content-based `hashCode()` that does more than a few field operations must be cached, in the house pattern of `ANode`: a lazily computed `private int hashCode` field with `0` as the unset sentinel (remapped to 1) and the computation in a separate `computeHashCode()`. Caching is only sound if live computation would return the same value every time: every field contributing to the hash must be immutable, or the object must be fixed (cf. `Fixable`) before the hash is first requested — otherwise do not cache. More generally, prefer the existing scalability mechanisms (canonical/pooled instances, `Factory` lazy caching, delta-based graph reconstruction) over recomputing derived data.

- **Debug switches**: a `boolean` constant that exists only to turn on tracing, consistency checks or other diagnostics during development carries `nl.utwente.groove.util.DebugFlag` and must be `false` in committed code; `DebugFlagTest` (default suite) scans `src/main/java` and fails on any annotated field that is not a `boolean` initialised with the literal `false`. Configuration constants that select production behaviour, such as feature toggles or performance trade-offs, are not annotated even when they look alike.

- **AI provenance**: code substantially written by Claude is marked with `nl.utwente.groove.util.AIGenerated`, with a note naming the model that actually generated the code and the date, like `@AIGenerated("Claude Fable 5, 2026-08")`. Apply it at the type level for new classes written wholesale, and at the member level for wholly new members added to existing classes. Do *not* mark small edits to existing code — git history covers that granularity, and sprinkled annotations are noise. When substantially rewriting an annotated element, remove or retain the annotation as part of the change so it never goes stale. The annotation documents origin, not quality: annotated code has been reviewed like any other.

## Test fixtures

Tests live under `src/test/java/nl/utwente/groove/test/` (JUnit 5; `TestSuite.java` auto-discovers the whole package tree). The top-level `junit/` directory holds on-disk fixtures — real grammars and graphs the tests load: `junit/rules/` (single-feature grammars, one per rule mechanism), `junit/control/` (control-language grammars), `junit/samples/` (larger examples), `junit/graphs/` (standalone graphs incl. isomorphism fixtures), plus `abstraction/`, `criticalpair/`, `types/`, `pattern/`. Tests point `SystemStore` at these `.gps` directories and assert on matches, GTS shape, or model-checking outcomes.
