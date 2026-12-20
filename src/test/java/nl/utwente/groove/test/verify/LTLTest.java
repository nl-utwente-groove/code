/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2023
 * University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 *
 * $Id$
 */

package nl.utwente.groove.test.verify;

import static org.junit.Assert.assertEquals;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.Test;

import org.junit.Assert;
import nl.utwente.groove.cli.Generator;
import nl.utwente.groove.explore.Exploration;
import nl.utwente.groove.explore.ExploreType;
import nl.utwente.groove.explore.LTLExploreType;
import nl.utwente.groove.explore.verify.BoundedLTLStrategy;
import nl.utwente.groove.explore.verify.BoundedPocketLTLStrategy;
import nl.utwente.groove.explore.verify.CycleAcceptor;
import nl.utwente.groove.explore.verify.LTLStrategy;
import nl.utwente.groove.grammar.Grammar;
import nl.utwente.groove.lts.ExploreResult;
import nl.utwente.groove.lts.ExploreResult.Lasso;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.lts.GraphState;
import nl.utwente.groove.lts.GraphTransition;
import nl.utwente.groove.lts.UserStateProperty;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.Exceptions;
import nl.utwente.groove.util.Randomness;
import nl.utwente.groove.util.parse.FormatException;
import nl.utwente.groove.verify.Boundary;
import nl.utwente.groove.verify.GraphNodeSizeBoundary;
import nl.utwente.groove.verify.ProductState;
import nl.utwente.groove.verify.ProductStateSet;

/**
 * Tests the CTLStarFormula class.
 * @author Harmen Kastenberg
 * @version $Revision$
 */
public class LTLTest {
    private LTLExploreType.Kind kind;
    /** Flag indicating that formulas are tested under the checks of {@link #tracedType}. */
    private boolean traced;
    /** Transition system used by this test. */
    private GTS gts;

    /**
     * Tests whether the circular buffer fulfils certain properties and whether
     * the number of counter examples is correct for other properties.
     */
    @Test
    public void testCircularBuffer() {
        prepare("circular-buffer");
    }

    /** Test on a specially designed transition system. */
    @Test
    public void testNormal() {
        prepare(LTLExploreType.Kind.PLAIN);
        testMC();
    }

    /** Test on a specially designed transition system. */
    @Test
    public void testBounded() {
        prepare(LTLExploreType.Kind.BOUNDED);
        testMC();
    }

    /** Test on a specially designed transition system. */
    @Test
    public void testPocket() {
        prepare(LTLExploreType.Kind.POCKET);
        testMC();
    }

    /** Test the proper handling of attributes. */
    @Test
    public void testAttributes() {
        prepare(LTLExploreType.Kind.PLAIN);
        prepare("attributes");
        testFormula("F set_finished", true);
        testFormula("F set_finished(true)", true);
        testFormula("F set_finished( false )", false);
        testFormula("F 'set_finished(true)'", true);
        testFormula("F 'set_finished( true)'", false);
        testError("F set_finished()", "arity");
        testFormula("F set_finished(_)", true);

        testFormula("F set_score", true);
        testFormula("F set_score(n0, 1000)", true);
        testFormula("F set_score(n0, 100)", false);
        testFormula("F set_score(n0, _)", true);
        testFormula("F set_score(_, 100)", false);
    }

    /** Test the treatment of special transition labels (gh #855). */
    @Test
    public void testTransitionLabels() {
        prepare(LTLExploreType.Kind.PLAIN);
        prepare("mc-label");
        // rule p has special transition label 'go'
        testFormula("go U r", false);
        testFormula("go W r", true);
        testFormula("G(go|q)", true);
        testFormula("G go", false);
        // the special label replaces the rule name
        testError("G(p|q)", "special label 'go'");
        prepare("attributes-label");
        // rule set_gravity has special label 'grav %s', which does not
        // format to a parseable call and so is matched as a literal
        testFormula("F 'grav 9.81'", true);
        testError("F set_gravity(_)", "special label 'grav %s'");
        // rule add_score has special label 'sc(%s,%s)', which formats
        // to a parseable call and so supports argument matching
        testFormula("F sc(n0, 100)", true);
        testFormula("F sc(n0, _)", true);
        testFormula("F sc(n3, _)", false);
        testError("F add_score", "special label 'sc(%s,%s)'");
    }

    /** Tests the search over a final state (gh #953), for the plain strategy. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testFinalStateNormal() {
        prepare(LTLExploreType.Kind.PLAIN);
        testFinalState();
    }

    /** Tests the search over a final state (gh #953), for the bounded strategy. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testFinalStateBounded() {
        prepare(LTLExploreType.Kind.BOUNDED);
        testFinalState();
    }

    /** Tests the search over a final state (gh #953), for the pocket strategy. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testFinalStatePocket() {
        prepare(LTLExploreType.Kind.POCKET);
        testFinalState();
    }

    /** Tests the search over a final state (gh #953), on a transition system
     * that consists of a single {@code r}-transition from the start state to a
     * final state. The run of the system is completed by stuttering in the
     * final state, where no proposition holds. The formulas are such that the
     * property automaton has a move in the final state that it did not have
     * in the start state, so that the search enters the final state at one
     * location, visits it at another, and has to backtrack to the first.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void testFinalState() {
        prepareAt("junit/control/recipes");
        assertEquals(2, this.gts.nodeCount());
        // the search ends in the final state without a counterexample
        testFormula("G(r | X !r)", true);
        testFormula("G(!r | X !r)", true);
        testFormula("F G !r", true);
        testFormula("r U !r", true);
        // the stuttering in the final state is the counterexample
        testFormula("F G r", false);
        testFormula("X X r", false);
        ExploreResult result = testFormula("G F r", false);
        Lasso lasso = result.getLasso();
        Assert.assertNotNull(lasso);
        assertEquals(1, lasso.prefix().size());
        GraphTransition step = lasso.prefix().get(0);
        assertEquals(this.gts.startState(), step.source());
        Assert.assertTrue(step.target().isFinal());
        Assert.assertTrue(lasso.cycle().isEmpty());
        assertEquals(new HashSet<>(lasso.prefix()), new HashSet<>(result.getTransitions()));
        assertEquals(new HashSet<>(this.gts.nodeSet()), new HashSet<>(result.getStates()));
    }

    /** Tests state properties as propositions (gh #821), for the plain strategy. */
    @Test
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void testStatePropertiesNormal() {
        prepare(LTLExploreType.Kind.PLAIN);
        testStateProperties();
    }

    /** Tests state properties as propositions (gh #821), for the bounded strategy. */
    @Test
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void testStatePropertiesBounded() {
        prepare(LTLExploreType.Kind.BOUNDED);
        testStateProperties();
    }

    /** Tests state properties as propositions (gh #821), for the pocket strategy. */
    @Test
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void testStatePropertiesPocket() {
        prepare(LTLExploreType.Kind.POCKET);
        testStateProperties();
    }

    /** Tests state properties as propositions (gh #821), on the transition system
     * of {@link #testFinalState}, with a single transition to a final state.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private void testStateProperties() {
        prepareAt("junit/control/recipes");
        testFormula("$start & !$final", true);
        testFormula("X($final & !$start)", true);
        testFormula("F G $final", true);
        testFormula("r U $final", true);
        testFormula("G !$final", false);
        testFormula("G $start", false);
        // user-defined properties are known to the GTS only
        testError("F $end", "'$end'");
        this.gts.addStateProperty(new UserStateProperty("end", "Test", GraphState::isFinal));
        testFormula("F $end", true);
        testFormula("$end", false);
    }

    /** Tests that a formula that does not fit the grammar is rejected before
     * the exploration starts (gh #821). */
    @Test
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void testErrors() {
        for (var kind : LTLExploreType.Kind.values()) {
            prepare(kind);
            prepare("mc");
            testError("G(p | no_such_rule)", "'no_such_rule'");
            testError("F $result", "'$result'");
            testError("G(p", "");
        }
    }

    /** Tests the course of the search (gh #953), for the plain strategy. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testSearchNormal() {
        prepare(LTLExploreType.Kind.PLAIN);
        testSearch();
    }

    /** Tests the course of the search (gh #953), for the bounded strategy. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testSearchBounded() {
        prepare(LTLExploreType.Kind.BOUNDED);
        testSearch();
    }

    /** Tests the course of the search (gh #953), for the pocket strategy. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testSearchPocket() {
        prepare(LTLExploreType.Kind.POCKET);
        testSearch();
    }

    /** Repeats the formula tests under the checks of {@link #tracedType},
     * for a range of random seeds, since the seed determines the order in
     * which the search visits the successors of a state.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void testSearch() {
        this.traced = true;
        Long oldSeed = Randomness.peekMasterSeed();
        try {
            for (long seed = 1; seed <= SEED_COUNT; seed++) {
                Randomness.setMasterSeed(seed);
                testFinalState();
                testMC();
                prepare("circular-buffer");
                testFormula("G(!get U put)", false);
            }
        } finally {
            Randomness.restoreMasterSeed(oldSeed);
        }
    }

    /** Number of random seeds for which {@link #testSearch} repeats the formula tests. */
    static private final int SEED_COUNT = 10;

    /** Returns an exploration type that checks a formula in the way of
     * {@link LTLExploreType}, and that fails the test if the search
     * closes a product state after it has found a counterexample or,
     * for the plain strategy, explores a product state more than once.
     * The bounded strategies explore a state anew in every iteration.
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private ExploreType tracedType(String formula, Boundary boundary) {
        var kind = this.kind;
        return new ExploreType(1) {
            @Override
            public String getIdentifier() {
                return "traced:" + formula;
            }

            @Override
            public Realisation realise(Grammar grammar) {
                LTLStrategy strategy = switch (kind) {
                case PLAIN -> new LTLStrategy() {
                    @Override
                    protected void pushState(ProductState state) {
                        Assert
                            .assertTrue("%s is explored twice".formatted(state),
                                        this.pushed.add(state));
                        super.pushState(state);
                    }

                    private final Set<ProductState> pushed = new HashSet<>();
                };
                case BOUNDED -> new BoundedLTLStrategy();
                case POCKET -> new BoundedPocketLTLStrategy();
                };
                strategy.setProperty(formula);
                if (strategy instanceof BoundedLTLStrategy bounded) {
                    bounded.setBoundary(boundary);
                }
                var acceptor = new CycleAcceptor() {
                    @Override
                    public void closeUpdate(ProductStateSet gts, ProductState state) {
                        Assert
                            .assertTrue("%s is closed after a counterexample was found"
                                .formatted(state), getResult().isEmpty());
                        super.closeUpdate(gts, state);
                    }
                };
                strategy.setAcceptor(acceptor);
                return new Realisation(strategy, acceptor);
            }

            @Override
            public ExploreType withResultCount(int count) {
                return this;
            }
        };
    }

    /** Test on a specially designed transition system. */
    private void testMC() {
        prepare("mc");
        testFormula("p U r", false);
        testFormula("p W r", true);
        testFormula("GF q", true);
        testFormula("FG p", false);
        testFormula("!FG p", false);
        testFormula("q M (p|r)", true);
        testFormula("p R r", false);
        testFormula("r R (p|q)", true);
        testFormula("G p", false);
        testFormula("G(p|q)", true);
        testFormula("G(p|X(q|X q))", true);
        testFormula("X q", true);
    }

    /** Sets the LTL model-checking flavour. */
    private void prepare(LTLExploreType.Kind kind) {
        this.kind = kind;
    }

    /** Sets the GTS to a given grammar in the JUnit samples. */
    private void prepare(String grammarName) {
        prepareAt("junit/samples/" + grammarName);
    }

    /** Sets the GTS to the grammar at a given path. */
    private void prepareAt(String grammarPath) {
        try {
            Generator generator = new Generator("-v", "0", grammarPath);
            ExploreResult result = generator.start();
            if (result != null) {
                this.gts = result.getGTS();
            }
        } catch (Exception e) {
            Assert.fail(e.toString());
        }
    }

    /** Tests the number of counterexamples in the current;y
     * set GTS for a given formula.
     * @return the exploration result, for further inspection
     */
    private ExploreResult testFormula(String formula, boolean succeed) {
        Boundary boundary = this.kind == LTLExploreType.Kind.PLAIN
            ? null
            : new GraphNodeSizeBoundary(0, 1);
        ExploreType exploreType = this.traced
            ? tracedType(formula, boundary)
            : new LTLExploreType(this.kind, formula, boundary);
        try {
            Exploration exploration = exploreType.newExploration(this.gts, this.gts.startState());
            exploration.play();
            assertEquals(succeed, exploration.getResult()
                .isEmpty());
            return exploration.getResult();
        } catch (FormatException e) {
            throw Exceptions.illegalState("%s", e);
        }
    }

    /** Tests that a given formula is rejected for the currently set GTS,
     * with an error message that contains a given text.
     */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    private void testError(String formula, String message) {
        Boundary boundary = this.kind == LTLExploreType.Kind.PLAIN
            ? null
            : new GraphNodeSizeBoundary(0, 1);
        var exploreType = new LTLExploreType(this.kind, formula, boundary);
        var exc = Assert
            .assertThrows(FormatException.class,
                          () -> exploreType.newExploration(this.gts, this.gts.startState()));
        String error = exc.getErrors().toString();
        Assert.assertTrue(error, error.contains(message));
    }

    /** Tests the shape of the counterexample produced by LTL model
     * checking (see gh #484): it must be a connected lasso starting in the
     * start state, whose recorded states and transitions coincide with the
     * result content, and which passes through a state violating the inner
     * until-property.
     */
    @Test
    @AIGenerated("Claude Fable 5, 2026-08")
    public void testCounterExample() {
        prepare(LTLExploreType.Kind.PLAIN);
        prepare("circular-buffer");
        ExploreResult result = testFormula("G(!get U put)", false);
        Lasso lasso = result.getLasso();
        Assert.assertNotNull(lasso);
        // the prefix runs from the start state to the start of the cycle
        GraphState current = this.gts.startState();
        for (GraphTransition trans : lasso.prefix()) {
            assertEquals(current, trans.source());
            current = trans.target();
        }
        // the cycle is non-empty, connected, and returns to its first state
        Assert.assertFalse(lasso.cycle().isEmpty());
        GraphState cycleStart = current;
        for (GraphTransition trans : lasso.cycle()) {
            assertEquals(current, trans.source());
            current = trans.target();
        }
        assertEquals(cycleStart, current);
        // the result contains exactly the transitions of the lasso,
        // and exactly the lasso transitions' source states
        var lassoTransitions = new HashSet<>(lasso.prefix());
        lassoTransitions.addAll(lasso.cycle());
        assertEquals(lassoTransitions, new HashSet<>(result.getTransitions()));
        var lassoStates = lassoTransitions
            .stream()
            .map(GraphTransition::source)
            .collect(Collectors.toSet());
        assertEquals(lassoStates, new HashSet<>(result.getStates()));
        // the lasso passes through a state violating (!get U put), i.e.,
        // one where put is not enabled (the full buffer)
        Assert
            .assertTrue(lassoStates
                .stream()
                .anyMatch(s -> s
                    .getTransitions()
                    .stream()
                    .noneMatch(t -> t.label().text().equals("put"))));
    }
}
