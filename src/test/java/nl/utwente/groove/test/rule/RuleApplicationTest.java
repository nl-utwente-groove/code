/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2023 University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific
 * language governing permissions and limitations under the License.
 *
 * $Id$
 */
package nl.utwente.groove.test.rule;

import static nl.utwente.groove.grammar.model.ResourceKind.HOST;
import static nl.utwente.groove.grammar.model.ResourceKind.RULE;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import junit.framework.TestCase;
import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.grammar.Grammar;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.aspect.GraphConverter;
import nl.utwente.groove.grammar.host.HostGraph;
import nl.utwente.groove.grammar.host.HostNode;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.rule.MatchChecker;
import nl.utwente.groove.grammar.rule.RuleToHostMap;
import nl.utwente.groove.graph.iso.IsoChecker;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.match.Proof;
import nl.utwente.groove.test.algebra.user.UserOpsExample;
import nl.utwente.groove.transform.RuleApplication;
import nl.utwente.groove.transform.RuleEvent;
import nl.utwente.groove.transform.oracle.ValueOracle;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.FileType;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/** Set of tests for rule application. */
public class RuleApplicationTest extends TestCase {
    /** Location of the samples. */
    static public final String INPUT_DIR = "junit/rules";
    static final private boolean SAVE = false;

    /** Tests the rules in the creators grammar. */
    @Test
    public void testCreators() {
        test("creators");
    }

    /** Tests the rules in the erasers grammar. */
    @Test
    public void testErasers() {
        test("erasers");
    }

    /** Tests the rules in the adders grammar. */
    @Test
    public void testAdders() {
        test("adders");
    }

    /** Tests the rules in the mergers grammar. */
    @Test
    public void testMergers() {
        test("mergers");
    }

    /** Tests the rules in the attributes grammar. */
    @Test
    public void testAttributes() {
        test("attributes");
    }

    /** Tests the rules in the regexpr grammar. */
    @Test
    public void testRegexpr() {
        test("regexpr");
    }

    /** Tests the rules in the embargoes grammar. */
    @Test
    public void testEmbargoes() {
        test("embargoes");
    }

    /** Tests the rules in the parallelChoice grammar
     * (regular-expression choices under parallel-edge semantics). */
    @Test
    public void testParallelChoice() {
        test("parallelChoice");
    }

    /** Tests the rules in the mult grammar
     * (parallel-edge multiplicities on rule and host edges). */
    @Test
    public void testMult() {
        test("mult");
    }

    /** Tests the rules in the dpoErasers grammar
     * (the DPO identification condition, active in parallel-edge grammars). */
    @Test
    public void testDpoErasers() {
        test("dpoErasers");
    }

    /** Tests the rules in the regExprCensor grammar
     * (dynamic censoring of composite regular expressions against the
     * images of same- and ancestor-level erasers, gh #900). */
    @Test
    public void testRegExprCensor() {
        test("regExprCensor");
    }

    /** Tests the rules in the regExprCensorIgnored grammar
     * (the sloppy counterpart of regExprCensor: with regExpMatching set
     * to sloppy, regular expressions keep pure automaton semantics and a
     * witness may be erased by the same application). */
    @Test
    public void testRegExprCensorIgnored() {
        test("regExprCensorIgnored");
    }

    /** Tests the rules in the spoErasers grammar
     * (multigraph SPO: non-injective eraser matching with delete-wins,
     * also across quantifier instances and for regular expressions;
     * merging and assignment over parallel copies). */
    @Test
    public void testSpoErasers() {
        test("spoErasers");
    }

    /** Tests the rules in the forallCount grammar. */
    @Test
    public void testForallCount() {
        test("forallCount");
    }

    /** Tests the rules in the existsOptional grammar. */
    @Test
    public void testExistsOptional() {
        test("existsOptional");
    }

    /** Tests the rules in the pointMatching grammar. */
    @Test
    public void testPointMatching() {
        test("pointMatching");
    }

    /** Collection of regression tests. */
    @Test
    public void testMatchFilter() {
        test("matchFilter");
    }

    /** Collection of regression tests. */
    @Test
    public void testRegression() {
        test("regression");
    }

    /** Regression test for gh #859: order-dependent normalisation of attribute
     * expressions wrongly quantified the target node of a cross-level field expression.
     * The edge order in the rule file is chosen to trigger the original bug;
     * beware that normalisation order is sensitive to that order. */
    @Test
    public void testRegressionGh859() {
        test("regression-gh859");
    }

    /** Tests the working of some oracles. */
    @Test
    public void testOracle() {
        test("oracle-default");
        test("oracle-random");
        test("oracle-reader");
    }

    /** Test the working of collection operators. */
    @Test
    public void testSums() {
        test("sums");
    }

    /** Tests the operators on sequence values (gh #942), in the two algebra families
     * that compute with them. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testSequences() {
        test("sequences");
        test("sequences", AlgebraFamily.BIG);
    }

    /** Tests the enumerator of the elements of a sequence (gh #942), in the two algebra
     * families that compute with sequences: as existential choice, under a universal
     * quantifier with a creator and with a sum, as membership test and its negation,
     * and as an operator edge drawn by hand. The sequences have an element that occurs
     * twice, which is ranged over once per position. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testElems() {
        test("elems");
        test("elems", AlgebraFamily.BIG);
    }

    /** Tests that the point algebra accepts the enumerator of the elements of a sequence:
     * every rule can be matched and applied. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testElemsPoint() {
        Assert.assertEquals(0, countRejected("elems", AlgebraFamily.POINT));
    }

    /** Tests bracket expressions (gh #942), sequences given by elements that are not
     * all constants, in the two algebra families that compute with sequences: assigned,
     * as a part of a larger expression, in a test and in an embargo, on a value node of
     * its own, of each of the sequence sorts, and on a creator node under a universal
     * quantifier. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testSeqBrackets() {
        test("seqBrackets");
        test("seqBrackets", AlgebraFamily.BIG);
    }

    /** Tests that the point and term algebras accept bracket expressions:
     * every rule can be matched and applied. */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testSeqBracketsPointAndTerm() {
        Assert.assertEquals(0, countRejected("seqBrackets", AlgebraFamily.POINT));
        Assert.assertEquals(0, countRejected("seqBrackets", AlgebraFamily.TERM));
    }

    /** Tests the working of enumerators:
     * as existential choice, under a universal quantifier, and as membership test. */
    @Test
    public void testEnumerators() {
        test("enumerators");
    }

    /** Tests that the point algebra collapses an enumerator to a single value. */
    @Test
    public void testEnumeratorsPoint() {
        try {
            var grammar = Groove.loadGrammar(INPUT_DIR + "/enumerators");
            grammar.setLocalActiveNames(HOST, QualName.parse("pick-0"));
            var pointGrammar = toGrammar(grammar, AlgebraFamily.POINT);
            var rule = pointGrammar.getRule(QualName.parse("pick"));
            Assert.assertNotNull(rule);
            var start = pointGrammar.getStartGraph().clone(AlgebraFamily.POINT);
            Assert.assertEquals(1, rule.getProver().getAllMatches(start).size());
        } catch (FormatException | IOException e) {
            Assert.fail(e.getMessage());
        }
    }

    /** Tests that enumerators are rejected in the term algebra. */
    @Test
    public void testEnumeratorsTerm() {
        try {
            var grammar = Groove.loadGrammar(INPUT_DIR + "/enumerators");
            grammar.setLocalActiveNames(HOST, QualName.parse("pick-0"));
            try {
                toGrammar(grammar, AlgebraFamily.TERM);
                Assert.fail("Enumerators should be rejected in the term algebra");
            } catch (FormatException e) {
                var message = String.valueOf(e.getMessage());
                Assert.assertTrue(message, message.contains("Enumerator"));
            }
        } catch (IOException e) {
            Assert.fail(e.getMessage());
        }
    }

    /** Compiles a grammar model under a given algebra family. */
    private Grammar toGrammar(GrammarModel model, AlgebraFamily family) throws FormatException {
        var properties = model.getProperties().clone();
        properties.setAlgebraFamily(family);
        model.setProperties(properties);
        return model.toGrammar();
    }

    /** Tests the integration of user-defined operations. */
    @Test
    public void testUserOps() {
        // the expected results of the random and allRandom rules encode draw
        // positions of the (JVM-global) generator behind randomInt; reset it
        // so the test is repeatable even if it runs more than once per JVM
        UserOpsExample.resetRandomness();
        test("userOps");
    }

    /** Tests the user-defined operations in the big algebra family, which invokes them on
     * the Java values of their arguments: the rules have the effects that they have in
     * the default family. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testUserOpsBig() {
        UserOpsExample.resetRandomness();
        test("userOps", AlgebraFamily.BIG);
    }

    /** Tests the user-defined operations in the point algebra family, which was rejected
     * for want of a user algebra (gh #937): the grammar compiles, and every rule
     * can be matched and applied. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testUserOpsPoint() {
        Assert.assertEquals(0, countRejected("userOps", AlgebraFamily.POINT));
    }

    /** Tests the user-defined operations in the term algebra family: every rule can be
     * matched and applied, except for the three that are rejected for their enumerator. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testUserOpsTerm() {
        Assert.assertEquals(3, countRejected("userOps", AlgebraFamily.TERM));
    }

    /** Tests user operations with sequence types in any position (gh #942) at the level
     * of rules, in the two algebra families that compute with them: a variable argument
     * tail given as one sequence and as listed elements, a sequence-valued field accessor,
     * a sequence as result and as first argument, constructors with sequence arguments,
     * and combinations of these. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testUserSeqOps() {
        test("userSeqOps");
        test("userSeqOps", AlgebraFamily.BIG);
    }

    /** Tests the user operations with sequence types in the point algebra family:
     * every rule can be matched and applied. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testUserSeqOpsPoint() {
        Assert.assertEquals(0, countRejected("userSeqOps", AlgebraFamily.POINT));
    }

    /** Tests the user operations with sequence types in the term algebra family:
     * every rule can be matched and applied. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testUserSeqOpsTerm() {
        Assert.assertEquals(0, countRejected("userSeqOps", AlgebraFamily.TERM));
    }

    /** Tests the sort of the sequences of user values (gh #942) at the level of rules,
     * in the two algebra families that compute with them: its operators, bracket
     * expressions, sequence constants in rules and host graphs, equality and the
     * enumerator {@code elems}. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testUserSeqs() {
        test("userSeqs");
        test("userSeqs", AlgebraFamily.BIG);
    }

    /** Tests the sequences of user values in the point and term algebra families:
     * every rule can be matched and applied, except that the term family rejects
     * the rule with the enumerator {@code elems}. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testUserSeqsPointAndTerm() {
        Assert.assertEquals(0, countRejected("userSeqs", AlgebraFamily.POINT));
        Assert.assertEquals(1, countRejected("userSeqs", AlgebraFamily.TERM));
    }

    /** Tests user operations with sequences of user values (gh #942) at the level of rules,
     * in the two algebra families that invoke them: a sequence as a parameter that is not
     * the last and as a result, a tail given as a whole and listed, and a call in a test. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testUserSeqUserOps() {
        test("userSeqUserOps");
        test("userSeqUserOps", AlgebraFamily.BIG);
    }

    /** Tests the user operations with sequences of user values in the point and term
     * algebra families: every rule can be matched and applied. */
    @AIGenerated("Claude Opus 5.5, 2026-12")
    @Test
    public void testUserSeqUserOpsPointAndTerm() {
        Assert.assertEquals(0, countRejected("userSeqUserOps", AlgebraFamily.POINT));
        Assert.assertEquals(0, countRejected("userSeqUserOps", AlgebraFamily.TERM));
    }

    /**
     * Matches and applies every rule of a named grammar under a given algebra family,
     * in place of the one in the grammar properties, on each of the start graphs of the rule
     * (see {@link #test(QualName)}), without comparing the outcome to anything.
     * Each enabled rule is compiled on its own; a rule that is rejected for an enumerator,
     * which the term family does not support, is counted and left out.
     * @return the number of rules that were rejected
     */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private int countRejected(String grammarName, AlgebraFamily family) {
        int result = 0;
        try {
            var model = Groove.loadGrammar(INPUT_DIR + "/" + grammarName);
            var properties = model.getProperties().clone();
            properties.setAlgebraFamily(family);
            model.setProperties(properties);
            int applied = 0;
            for (QualName ruleName : List.copyOf(model.getActiveNames(RULE))) {
                model.setLocalActiveNames(RULE, ruleName);
                String namePrefix = ruleName.last() + "-";
                for (QualName startName : model.getNames(HOST)) {
                    if (!startName.parent().equals(ruleName.parent())
                        || !startName.last().startsWith(namePrefix)
                        || startName.last().substring(namePrefix.length()).contains("-")) {
                        continue;
                    }
                    model.setLocalActiveNames(HOST, startName);
                    Grammar grammar;
                    try {
                        grammar = model.toGrammar();
                    } catch (FormatException e) {
                        var message = String.valueOf(e.getMessage());
                        Assert.assertTrue(message, message.contains("Enumerator"));
                        result++;
                        break;
                    }
                    var rule = grammar.getRule(ruleName);
                    Assert.assertNotNull(rule);
                    var start = grammar.getStartGraph().clone(family);
                    for (Proof proof : rule.getProver().getAllMatches(start)) {
                        var event = RuleEvent.createEvent(proof, null);
                        var target = new RuleApplication(event, start,
                            properties.getValueOracle()).getTarget();
                        Assert.assertNotNull(target);
                        applied++;
                    }
                }
            }
            Assert.assertTrue("No rule was applied", applied > 0);
        } catch (FormatException | IOException e) {
            Assert.fail(e.getMessage());
        }
        return result;
    }

    /** Tests attribute expressions referring to parameter nodes
     * co-labelled with an identifier aspect (the workaround for gh #684). */
    @Test
    public void testParamExpr() {
        test("paramExpr");
    }

    /** Tests all rules in a named grammar (to be loaded from {@link #INPUT_DIR}). */
    private void test(String grammarName) {
        try {
            this.grammar = Groove.loadGrammar(INPUT_DIR + "/" + grammarName);
            this.oracle = this.grammar.getProperties().getValueOracle();
            for (QualName ruleName : this.grammar.getNames(RULE)) {
                test(ruleName);
            }
        } catch (FormatException | IOException e) {
            Assert.fail(e.getMessage());
        }
    }

    /** Tests all rules of a named grammar under a given algebra family,
     * in place of the one in the grammar properties. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    private void test(String grammarName, AlgebraFamily family) {
        try {
            this.grammar = Groove.loadGrammar(INPUT_DIR + "/" + grammarName);
            var properties = this.grammar.getProperties().clone();
            properties.setAlgebraFamily(family);
            this.grammar.setProperties(properties);
            this.oracle = this.grammar.getProperties().getValueOracle();
            for (QualName ruleName : this.grammar.getNames(RULE)) {
                test(ruleName);
            }
        } catch (FormatException | IOException e) {
            Assert.fail(e.getMessage());
        }
    }

    /** Grammar set for the next rule test. */
    private GrammarModel grammar;
    /** Value oracle set for the next rule test. */
    private ValueOracle oracle;

    /**
     * Tests a named rule from a given grammar view.
     * The test applies the rule to all start graphs named
     * {@code ruleName-<i>i</i>} (for <i>i</i> ranging from zero),
     * and compares the resulting
     * graphs with all graphs named {@code ruleName-<i>i</i>-<i>j</i>}
     * (for <i>j</i> ranging from zero).
     */
    private void test(QualName ruleName) {
        boolean found = false;
        for (QualName startName : this.grammar.getNames(HOST)) {
            String namePrefix = ruleName.last() + "-";
            if (startName.parent().equals(ruleName.parent())
                && startName.last().startsWith(namePrefix)
                && !startName.last().substring(namePrefix.length()).contains("-")) {
                test(ruleName, startName);
                found = true;
            }
        }
        if (!found) {
            Assert.fail(String.format("No appropriate start graph for rule %s", ruleName));
        }
    }

    /**
     * Tests a named rule from a given grammar view by applying
     * it to a named host graph.
     * The test applies the rule to the start graph,
     * and compares the resulting
     * graphs with all graphs named {@code startName-<i>j</i>}
     * (for <i>j</i> ranging from zero).
     */
    private void test(QualName ruleName, QualName startName) {
        this.grammar.setLocalActiveNames(HOST, startName);
        List<HostGraph> results = new ArrayList<>();
        int errorCount = 0;
        AlgebraFamily family = this.grammar.getProperties().getAlgebraFamily();
        for (QualName resultName : this.grammar.getNames(HOST)) {
            String namePrefix = startName.last() + "-";
            if (resultName.parent().equals(startName.parent())
                && resultName.last().startsWith(namePrefix)) {
                try {
                    var hostGraph = this.grammar.getHostModel(resultName).toResource();
                    results.add(hostGraph.clone(family));
                } catch (FormatException e) {
                    errorCount++;
                }
            }
        }
        try {
            Rule rule = this.grammar.toGrammar().getRule(ruleName);
            if (rule == null) {
                System.err.printf(String.format("Rule '%s' is currently disabled%n", ruleName));
            } else {
                test(this.grammar.getStartGraphModel().toResource().clone(family), rule, results,
                     errorCount);
            }
        } catch (FormatException e) {
            Assert.fail(e.getMessage());
        }
    }

    /**
     * Tests if the application of a given rule to a given start graph
     * results in a given set of result graphs.
     */
    private void test(HostGraph start, Rule rule, List<HostGraph> results,
                      int expectedErrorCount) throws IllegalArgumentException {
        IsoChecker checker = IsoChecker.getInstance(true);
        BitSet found = new BitSet();
        Set<RuleEvent> eventSet = new LinkedHashSet<>();
        Optional<MatchChecker> matchFilter = rule.getMatchFilter();
        for (Proof proof : rule.getProver().getAllMatches(start)) {
            RuleEvent event = RuleEvent.createEvent(proof, null);
            boolean errorExpected = start.getName().endsWith("E");
            try {
                boolean ok = !matchFilter.isPresent()
                    || matchFilter.get().invoke(start, event.getAnchorMap());
                if (errorExpected) {
                    Assert.fail("Expected exception for " + start.getName() + " did not occur");
                }
                if (!ok) {
                    continue;
                }
            } catch (InvocationTargetException exc) {
                if (errorExpected) {
                    continue;
                } else {
                    throw new IllegalArgumentException(exc.getTargetException());
                }
            }
            eventSet.add(event);
        }
        int errorCount = 0;
        for (RuleEvent event : eventSet) {
            HostGraph target = new RuleApplication(event, start, this.oracle).getTarget();
            if (target.hasErrors()) {
                errorCount++;
            } else {
                // look up this graph in the intended results
                for (int i = 0; target != null && i < results.size(); i++) {
                    if (!found.get(i) && checker.areIsomorphic(target, results.get(i))) {
                        found.set(i);
                        target = null;
                    }
                }
                if (target != null) {
                    if (SAVE) {
                        try {
                            File tmpFile = File
                                .createTempFile("error", FileType.STATE.getExtension(),
                                                new File(INPUT_DIR));
                            Groove.saveGraph(GraphConverter.toAspect(target), tmpFile);
                            System.out.printf("Graph saved in %s", tmpFile);
                        } catch (IOException e) {
                            Assert.fail(e.toString());
                        }
                    }
                    Assert
                        .fail(String
                            .format("Rule %s, start graph %s: Found: %s; unexpected target graph %s",
                                    rule.getQualName(), start.getName(), found, target));
                }
            }
        }
        int leftOver = found.nextClearBit(0);
        if (leftOver < results.size()) {
            Assert
                .fail(String
                    .format("Rule %s, start graph %s: Expected target missing: %s",
                            rule.getQualName(), start.getName(), results.get(leftOver).getName()));
        }
        assertEquals(expectedErrorCount, errorCount);
    }

    /** Filter method for {@link #testMatchFilter()}. Returns <code>true</code> only if the
     * match image has a {@code flag} flag. */
    public static boolean filterFlag(HostGraph host, RuleToHostMap anchorMap) {
        HostNode image = anchorMap.nodeMap().values().iterator().next();
        return !host.outEdgeSet(image).stream().anyMatch(e -> e.label().text().equals("flag"));
    }

    /** Filter method that intentionally throws an exception. */
    public static boolean errorFilter(HostGraph host, RuleToHostMap anchorMap) {
        throw new NullPointerException();
    }
}
