/*
 * GROOVE: GRaphs for Object Oriented VErification Copyright 2003--2026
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
package nl.utwente.groove.test.algebra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.algebra.syntax.Expression;
import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.aspect.AspectEdge;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.host.HostGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.HostModel;
import nl.utwente.groove.grammar.model.RuleModel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.plain.PlainGraph;
import nl.utwente.groove.graph.plain.PlainNode;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.transform.RuleEvent;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the enumerator {@code elems} of the sequence sorts (gh #942), which ranges
 * over the elements of a sequence per position: its typing, the indexed form by which
 * a rule replaces it when it is normalised, the matches that this gives, and what the
 * four algebra families make of it.
 * <p>
 * Every rule has a node {@code a} of type {@code Buf} with a field {@code xs} and a node
 * {@code b} of type {@code Cell} with a field {@code v}, and is matched against the hosts of {@link #HOSTS};
 * the enumeration is {@code elems(a.xs)} throughout.
 * The effects of rules with the enumerator are tested on the fixture
 * {@code junit/rules/elems}.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public class SequenceElemsTest {
    /**
     * The values of {@code a.xs} and {@code b.v} in the hosts: {@code v} an element
     * that occurs twice, one that occurs once, no element, and an empty sequence.
     */
    private static final String[][] HOSTS
        = {{"intseq:[4, 4, 7]", "int:4"}, {"intseq:[4, 4, 7]", "int:7"},
            {"intseq:[4, 4, 7]", "int:5"}, {"intseq:[]", "int:4"}};

    /** Every sequence sort has the enumerator, with the sort of its elements as result. */
    @Test
    public void testOperator() {
        for (var sort : Sort.values()) {
            var elems = sort.getOperator("elems");
            if (sort.isSequence()) {
                assertNotNull(elems, sort::getName);
                assert elems != null;
                assertTrue(elems.isEnumerator());
                assertSame(sort.getElementSort(), elems.getResultSort());
                assertEquals(List.of(sort), elems.getParamSorts());
            } else {
                assertTrue(elems == null, sort::getName);
            }
        }
    }

    /** A call is typed by the sort of its sequence, and counts as an enumeration. */
    @Test
    public void testTyping() throws FormatException {
        assertSame(Sort.INT, parse("elems([1, 2, 3])").getSort());
        assertSame(Sort.REAL, parse("elems([1.5])").getSort());
        assertSame(Sort.STRING, parse("elems([\"a\"])").getSort());
        assertSame(Sort.BOOL, parse("elems([true])").getSort());
        assertSame(Sort.INT, parse("elems(append([1], 2)) + 1").getSort());
        // the prefix is the sort of the sequence, as for the other operators on sequences
        assertSame(Sort.INT, parse("intseq:elems(xs)").getSort());
        assertSame(Sort.STRING, parse("stringseq:elems(xs)").getSort());
        assertTrue(parse("elems([1, 2, 3])").isEnumeration());
        assertTrue(parse("1 + elems([1, 2, 3])").isEnumeration());
        assertFalse(parse("at([1, 2, 3], 0)").isEnumeration());
        // a sequence of unknown sort leaves the call ambiguous, as does the empty one
        assertThrows(FormatException.class, () -> parse("elems(xs)"));
        assertThrows(FormatException.class, () -> parse("elems([])"));
        assertSame(Sort.INT, parse("intseq:elems([])").getSort());
        assertThrows(FormatException.class, () -> parse("elems(1)"));
        assertThrows(FormatException.class, () -> parse("elems([1], 0)"));
        // a printed call parses back
        var call = parse("elems([1, 2, 3])");
        assertEquals("elems([1, 2, 3])", call.toDisplayString());
        assertEquals(call, Expression.parse(call.toParseString()).toExpression(Sort.INT));
    }

    /**
     * The enumerator cannot be evaluated outside a match, in any algebra family:
     * the outcome is the error value of the element sort.
     */
    @Test
    public void testEvaluation() throws FormatException {
        var call = parse("elems([1, 2, 3])");
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG, AlgebraFamily.TERM)) {
            var value = family.toValue(call);
            assertTrue(family.getAlgebra(Sort.INT).isErrorValue(value), family::getName);
        }
    }

    /**
     * A normalised rule has the indexed form in place of the call: the element at a
     * position that ranges over the size of the sequence. The rule itself keeps the call.
     */
    @Test
    public void testNormalForm() {
        var graph = ruleGraph(edge("b", "let:v = intseq:elems(a.xs)", "b"));
        var normal = graph.normalise();
        assertFalse(normal.hasErrors(), () -> normal.getErrors().toString());
        assertEquals(Set.of("intseq:size", "int:range", "intseq:at"), operators(normal));
        // the product node of the element has the sequence and the position as arguments
        var at = normal
            .edgeSet()
            .stream()
            .filter(e -> e.isOperator() && e.label().toString().equals("intseq:at"))
            .findAny()
            .orElseThrow();
        var args = at.source().getArgNodes();
        assertEquals(2, args.size());
        assertSame(Sort.INTSEQ, args.get(0).getSort());
        assertSame(Sort.INT, args.get(1).getSort());
        // every element that was added stems from the edge with the call
        var call = graph.edgeSet().stream().filter(AspectEdge::isAssign).findAny().orElseThrow();
        assertSame(call, at.denormalise());
        assertSame(call, args.get(1).denormalise());
        // the rule as drawn is not affected
        assertTrue(operators(graph).isEmpty());
        assertTrue(call.label().toString().contains("elems(a.xs)"));
    }

    /** The other sequence sorts have the same normal form, with their own operators. */
    @Test
    public void testNormalFormOtherSorts() {
        for (var sort : Sort.values()) {
            if (!sort.isSequence()) {
                continue;
            }
            var elementSort = sort.getElementSort();
            assert elementSort != null;
            var label = "let:v = %s:elems(a.xs)".formatted(sort.getName());
            var normal = ruleGraph(edge("b", label, "b")).normalise();
            assertFalse(normal.hasErrors(), () -> normal.getErrors().toString());
            assertEquals(Set.of(sort.getName() + ":size", "int:range", sort.getName() + ":at"),
                         operators(normal));
        }
    }

    /**
     * An assignment is found once for every position, also where the element is one
     * that occurs before; the matches for positions with the same element are one event.
     */
    @Test
    public void testAssignment() throws Exception {
        var edges = new String[][] {edge("b", "let:v = intseq:elems(a.xs)", "b")};
        assertMatches(counts(3, 3, 3, 0), edges);
        assertEvents(counts(2, 2, 2, 0), edges);
        // also in a larger expression
        assertMatches(counts(3, 3, 3, 0), edge("b", "let:v = 1 + intseq:elems(a.xs)", "b"));
        assertMatches(counts(4, 4, 4, 1),
                      edge("b", "let:v = intseq:elems(intseq:append(a.xs, 1)) + 1", "b"));
    }

    /**
     * A reader edge to an enumeration node tests membership. At top level it is found
     * once, however often the value occurs: the position is no part of the anchor,
     * so the search does not return to it.
     */
    @Test
    public void testReaderEdge() throws Exception {
        var edges
            = new String[][] {edge("e", "int:elems(a.xs)", "e"), edge("b", "v", "e")};
        assertMatches(counts(1, 1, 0, 0), edges);
        assertEvents(counts(1, 1, 0, 0), append(edges, edge("b", "new:flag:found", "b")));
    }

    /** An enumeration node that is an embargo tests that no element is the value. */
    @Test
    public void testEmbargoNode() throws Exception {
        assertMatches(counts(0, 0, 1, 1), edge("e", "int:elems(a.xs)", "e"),
                      edge("e", "not:", "e"), edge("b", "v", "e"));
    }

    /**
     * A test that equates a field of its node to the enumeration tests membership;
     * as an embargo, it tests that the value is no element.
     */
    @Test
    public void testFieldTest() throws Exception {
        assertMatches(counts(1, 1, 0, 0), edge("b", "test:v == intseq:elems(a.xs)", "b"));
        assertMatches(counts(0, 0, 1, 1), edge("b", "not:test:v == intseq:elems(a.xs)", "b"));
    }

    /**
     * A test of a named node that has the enumeration as its value holds if it
     * holds for the element at some position.
     */
    @Test
    public void testElementNode() throws Exception {
        var element = edge("e", "int:elems(a.xs)", "e");
        var name = edge("e", "id:i", "e");
        assertMatches(counts(1, 0, 1, 0), element, name, edge("b", "test:i > v", "b"));
        assertMatches(counts(1, 1, 1, 0), element, name, edge("b", "test:i != v", "b"));
    }

    /**
     * Under a universal quantifier there is a sub-match for every position: the
     * count of the quantifier is the size of the sequence, not the number of values.
     * A value that is known joins the sequence as a bag: there is a sub-match for
     * every position at which it occurs.
     */
    @Test
    public void testUnderQuantifier() throws Exception {
        var quantifier = edge("q", "forall:", "q");
        var element = edge("e", "int:elems(a.xs)", "e");
        var level = edge("e", "at", "q");
        var count = edge("q", "count", "c");
        assertMatches(counts(1, 1, 1, 0), quantifier, element, level, count,
                      edge("c", "int:3", "c"));
        assertMatches(counts(0, 0, 0, 1), quantifier, element, level, count,
                      edge("c", "int:0", "c"));
        assertMatches(counts(0, 0, 0, 0), quantifier, element, level, count,
                      edge("c", "int:2", "c"));
        // the positions at which the value of v occurs
        var member = edge("b", "v", "e");
        assertMatches(counts(1, 0, 0, 0), quantifier, element, level, member, count,
                      edge("c", "int:2", "c"));
        assertMatches(counts(0, 1, 0, 0), quantifier, element, level, member, count,
                      edge("c", "int:1", "c"));
        assertMatches(counts(0, 0, 1, 1), quantifier, element, level, member, count,
                      edge("c", "int:0", "c"));
    }

    /**
     * An operator edge drawn by hand is an enumeration like a call in an expression,
     * also where its product node serves another operator as well.
     */
    @Test
    public void testOperatorEdge() throws Exception {
        var drawn = new String[][] {edge("a", "xs", "s"), edge("s", "intseq:", "s"),
            edge("p", "prod:", "p"), edge("p", "arg:0", "s"), edge("p", "intseq:elems", "e"),
            edge("e", "int:", "e")};
        var normal = ruleGraph(drawn).normalise();
        assertFalse(normal.hasErrors(), () -> normal.getErrors().toString());
        assertEquals(Set.of("intseq:size", "int:range", "intseq:at"), operators(normal));
        // as an assignment it is found once for every position
        assertMatches(counts(3, 3, 3, 0), append(drawn, edge("b", "new:v", "e")));
        // with the target as the value of v, it is a membership test
        assertMatches(counts(1, 1, 0, 0), append(drawn, edge("b", "v", "e")));
        // a second operator of the same product node
        var shared = append(drawn, edge("p", "intseq:size", "n"), edge("n", "int:3", "n"));
        assertMatches(counts(3, 3, 3, 0), append(shared, edge("b", "new:v", "e")));
        // an embargo: no element is the value of v
        assertMatches(counts(0, 0, 1, 1), edge("a", "xs", "s"), edge("s", "intseq:", "s"),
                      edge("p", "prod:", "p"), edge("p", "not:", "p"), edge("p", "arg:0", "s"),
                      edge("p", "intseq:elems", "e"), edge("e", "int:", "e"), edge("b", "v", "e"));
    }

    /** A product node that does not suit the enumerator is reported as drawn. */
    @Test
    public void testOperatorEdgeErrors() {
        // no argument
        assertRejected("does not equal 'intseq:elems(intseq)' signature", edge("p", "prod:", "p"),
                       edge("p", "intseq:elems", "e"), edge("e", "int:", "e"));
        // an argument of another sort
        assertRejected("does not equal 'intseq:elems(intseq)' signature", edge("a", "xs", "s"), edge("s", "int:", "s"),
                       edge("p", "prod:", "p"), edge("p", "arg:0", "s"),
                       edge("p", "intseq:elems", "e"), edge("e", "int:", "e"));
        // a second argument
        assertRejected("does not equal 'intseq:elems(intseq)' signature", edge("a", "xs", "s"),
                       edge("s", "intseq:", "s"), edge("p", "prod:", "p"),
                       edge("p", "arg:0", "s"), edge("p", "arg:1", "i"), edge("i", "int:0", "i"),
                       edge("p", "intseq:elems", "e"), edge("e", "int:", "e"));
    }

    /** The restrictions on enumerators hold for this one. */
    @Test
    public void testRestrictions() {
        // one enumerator per expression
        assertRejected("more than one enumerator",
                       edge("b", "let:v = intseq:elems(a.xs) + intseq:elems(a.xs)", "b"));
        assertRejected("more than one enumerator",
                       edge("b", "let:v = int:range(intseq:elems(a.xs))", "b"));
        // no test other than the equality with a field
        assertRejected("Enumerator not allowed in test",
                       edge("b", "test:intseq:elems(a.xs) > v", "b"));
        // no embargo edge to an enumeration node that is read
        assertRejected("Embargo edge to enumeration", edge("e", "int:elems(a.xs)", "e"),
                       edge("b", "not:v", "e"));
        // not in a host graph
        var plain = new PlainGraph("host", GraphRole.HOST, true);
        var node = plain.addNode();
        plain.addEdge(node, "let:x = elems([1, 2])", node);
        plain.setFixed();
        var host = AspectGraph.newInstance(plain).normalise();
        assertTrue(host.hasErrors());
        assertTrue(host.getErrors().toString().contains("only allowed in rules"),
                   () -> host.getErrors().toString());
    }

    /** The sequences of the other sorts are ranged over in the same way. */
    @Test
    public void testOtherSorts() throws Exception {
        var grammar = getGrammar();
        // per sort: the fields of the sequence and of the value, and their values in the host
        String[][] cases = {{"rs", "realseq:[1.5, 1.5, 2.0]", "r", "real:1.5"},
            {"ss", "stringseq:[\"a\", \"a\", \"b\"]", "s", "string:\"a\""},
            {"bs", "boolseq:[true, true, false]", "t", "bool:true"}};
        for (var c : cases) {
            var seqSort = c[1].substring(0, c[1].indexOf(':'));
            var sort = c[3].substring(0, c[3].indexOf(':'));
            var host = toHost(grammar, hostGraph(c[0], c[1], c[2], c[3]), AlgebraFamily.DEFAULT);
            var assign = toRule(grammar, edge("b", "let:%s = %s:elems(a.%s)"
                .formatted(c[2], seqSort, c[0]), "b"));
            assertEquals(3, assign.getProver().getAllMatches(host).size(), c[1]);
            var member = toRule(grammar, edge("e", "%s:elems(a.%s)".formatted(sort, c[0]), "e"),
                                edge("b", c[2], "e"));
            assertEquals(1, member.getProver().getAllMatches(host).size(), c[1]);
        }
    }

    /** The big algebra family ranges over the positions as the default family does. */
    @Test
    public void testBigFamily() throws Exception {
        assertMatches(AlgebraFamily.BIG, counts(3, 3, 3, 0),
                      edge("b", "let:v = intseq:elems(a.xs)", "b"));
        assertMatches(AlgebraFamily.BIG, counts(1, 1, 0, 0), edge("e", "int:elems(a.xs)", "e"),
                      edge("b", "v", "e"));
    }

    /**
     * The point algebra family cannot count, so it has one position and one element,
     * which every value equals: the enumerator collapses to a single match, also for
     * a sequence that has no elements.
     */
    @Test
    public void testPointFamily() throws Exception {
        assertMatches(AlgebraFamily.POINT, counts(1, 1, 1, 1),
                      edge("b", "let:v = intseq:elems(a.xs)", "b"));
        assertMatches(AlgebraFamily.POINT, counts(1, 1, 1, 1), edge("e", "int:elems(a.xs)", "e"),
                      edge("b", "v", "e"));
        assertMatches(AlgebraFamily.POINT, counts(0, 0, 0, 0), edge("e", "int:elems(a.xs)", "e"),
                      edge("e", "not:", "e"), edge("b", "v", "e"));
    }

    /**
     * The term algebra family rejects the enumerator, as it does {@code range}: the
     * size of a symbolic sequence is a term, which has no positions to range over.
     * The error names the enumerator of the rule, not the range that stands for it.
     */
    @Test
    public void testTermFamily() throws Exception {
        var model = Groove.loadGrammar("junit/rules/elems");
        var properties = model.getProperties().clone();
        properties.setAlgebraFamily(AlgebraFamily.TERM);
        model.setProperties(properties);
        var calls = new String[][][] {{edge("b", "let:v = intseq:elems(a.xs)", "b")},
            {edge("a", "xs", "s"), edge("s", "intseq:", "s"), edge("p", "prod:", "p"),
                edge("p", "arg:0", "s"), edge("p", "intseq:elems", "e"), edge("e", "int:", "e")}};
        for (var edges : calls) {
            var exc = assertThrows(FormatException.class,
                                   () -> new RuleModel(model, ruleGraph(edges)).toResource());
            var message = String.valueOf(exc.getMessage());
            assertTrue(message.contains("Enumerator 'elems' not supported in the term algebra"),
                       message);
        }
        var exc = assertThrows(FormatException.class, () -> new RuleModel(model,
            ruleGraph(edge("b", "let:v = int:range(3)", "b"))).toResource());
        assertTrue(String.valueOf(exc.getMessage()).contains("Enumerator 'range'"));
    }

    /**
     * The rule is displayed with the call as it was written, and with the
     * element-of sign that marks an enumeration.
     */
    @Test
    public void testDisplay() {
        assertDisplay("v ∈ elems(a.xs)", AspectEdge::isAssign,
                      edge("b", "let:v = intseq:elems(a.xs)", "b"));
        assertDisplay("v ∈ elems(a.xs)", e -> e.getInnerText().equals("v"),
                      edge("e", "int:elems(a.xs)", "e"), edge("b", "v", "e"));
        assertDisplay("! v ∈ elems(a.xs)", AspectEdge::isTest,
                      edge("b", "not:test:v == intseq:elems(a.xs)", "b"));
    }

    /** Parses an expression of which the sort is not given. */
    private Expression parse(String text) throws FormatException {
        return Expression.parse(text).toExpression();
    }

    /** Returns the labels of the operator edges of a graph. */
    private Set<String> operators(AspectGraph graph) {
        Set<String> result = new HashSet<>();
        for (var edge : graph.edgeSet()) {
            if (edge.isOperator()) {
                result.add(edge.label().toString());
            }
        }
        return result;
    }

    /**
     * Asserts the number of matches of a rule in each of the hosts, in the default family.
     * @param expected the expected number of matches, per element of {@link #HOSTS}
     * @param edges the edges of the rule, on top of the nodes {@code a} and {@code b}
     */
    private void assertMatches(int[] expected, String[]... edges) throws Exception {
        assertMatches(AlgebraFamily.DEFAULT, expected, edges);
    }

    /**
     * Asserts the number of matches of a rule in each of the hosts.
     * @param family the algebra family of the rule and the hosts
     * @param expected the expected number of matches, per element of {@link #HOSTS}
     * @param edges the edges of the rule, on top of the nodes {@code a} and {@code b}
     */
    private void assertMatches(AlgebraFamily family, int[] expected,
                               String[]... edges) throws Exception {
        var grammar = getGrammar(family);
        var rule = toRule(grammar, edges);
        for (int i = 0; i < HOSTS.length; i++) {
            var host = toHost(grammar, hostGraph("xs", HOSTS[i][0], "v", HOSTS[i][1]), family);
            int index = i;
            assertEquals(expected[i], rule.getProver().getAllMatches(host).size(),
                         () -> String
                             .format("Matches of %s for xs = %s and v = %s under %s",
                                     describe(edges), HOSTS[index][0], HOSTS[index][1], family));
        }
    }

    /**
     * Asserts the number of distinct events of a rule in each of the hosts, in the
     * default family.
     * @param expected the expected number of events, per element of {@link #HOSTS}
     * @param edges the edges of the rule, on top of the nodes {@code a} and {@code b}
     */
    private void assertEvents(int[] expected, String[]... edges) throws Exception {
        var grammar = getGrammar();
        var rule = toRule(grammar, edges);
        for (int i = 0; i < HOSTS.length; i++) {
            var host = toHost(grammar, hostGraph("xs", HOSTS[i][0], "v", HOSTS[i][1]), AlgebraFamily.DEFAULT);
            Set<RuleEvent> events = new HashSet<>();
            for (var proof : rule.getProver().getAllMatches(host)) {
                events.add(RuleEvent.createEvent(proof, null));
            }
            int index = i;
            assertEquals(expected[i], events.size(),
                         () -> String
                             .format("Events of %s for xs = %s and v = %s", describe(edges),
                                     HOSTS[index][0], HOSTS[index][1]));
        }
    }

    /**
     * Asserts that a rule is rejected when it is normalised, with a given error and
     * no other.
     * @param error a part of the expected error message
     * @param edges the edges of the rule, on top of the nodes {@code a} and {@code b}
     */
    private void assertRejected(String error, String[]... edges) {
        var graph = ruleGraph(edges).normalise();
        assertTrue(graph.hasErrors(), () -> "No error for " + describe(edges));
        for (var found : graph.getErrors()) {
            assertTrue(found.toString().contains(error), found::toString);
        }
    }

    /**
     * Asserts the display text of an edge of a rule on its source node.
     * @param expected the expected end of the text, with a single space wherever the
     * display puts white space
     * @param filter the property that singles out the edge to be displayed
     * @param edges the edges of the rule, on top of the nodes {@code a} and {@code b}
     */
    private void assertDisplay(String expected, java.util.function.Predicate<AspectEdge> filter,
                               String[]... edges) {
        var edge = ruleGraph(edges).edgeSet().stream().filter(filter).findAny().orElseThrow();
        var text = edge
            .toLine(true, edge.source().getAspects())
            .toFlatString()
            .replaceAll("[\\s  ]+", " ");
        assertTrue(text.endsWith(expected), () -> "Display of " + describe(edges) + " is " + text);
    }

    /** Returns the expected numbers of matches, in the order of {@link #HOSTS}. */
    private int[] counts(int... counts) {
        assert counts.length == HOSTS.length;
        return counts;
    }

    /** Returns an edge of a rule, as its source node name, label and target node name. */
    private String[] edge(String source, String label, String target) {
        return new String[] {source, label, target};
    }

    /** Returns given edges followed by further ones. */
    private String[][] append(String[][] edges, String[]... more) {
        var result = new String[edges.length + more.length][];
        System.arraycopy(edges, 0, result, 0, edges.length);
        System.arraycopy(more, 0, result, edges.length, more.length);
        return result;
    }

    /** Returns the labels of a given set of edges, to name the rule in a message. */
    private String describe(String[][] edges) {
        var result = new StringBuilder();
        for (var edge : edges) {
            result.append('[').append(edge[1]).append(']');
        }
        return result.toString();
    }

    /** Compiles the rule with given edges in the context of a grammar. */
    private Rule toRule(GrammarModel grammar, String[]... edges) throws FormatException {
        return new RuleModel(grammar, ruleGraph(edges)).toResource();
    }

    /** Builds the host graph of a grammar from an aspect graph, in a given algebra family. */
    private HostGraph toHost(GrammarModel grammar, AspectGraph graph,
                             AlgebraFamily family) throws FormatException {
        return new HostModel(grammar, graph).toResource().clone(family);
    }

    /**
     * Builds a rule graph with a node {@code a} of type {@code Buf}, a node
     * {@code b} of type {@code Cell}, and given further edges, between nodes that
     * are created as they are named.
     */
    private AspectGraph ruleGraph(String[]... edges) {
        var plain = new PlainGraph("rule", GraphRole.RULE, true);
        Map<String,PlainNode> nodes = new LinkedHashMap<>();
        var a = plain.addNode();
        nodes.put("a", a);
        plain.addEdge(a, "type:Buf", a);
        plain.addEdge(a, "id:a", a);
        var b = plain.addNode();
        nodes.put("b", b);
        plain.addEdge(b, "type:Cell", b);
        for (var edge : edges) {
            var source = nodes.computeIfAbsent(edge[0], k -> plain.addNode());
            var target = nodes.computeIfAbsent(edge[2], k -> plain.addNode());
            plain.addEdge(source, edge[1], target);
        }
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

    /**
     * Builds a host graph with a node of type {@code Buf} that has a sequence as
     * the value of a field, and a node of type {@code Cell} that has a value of a field.
     * @param seqField the name of the field of the sequence
     * @param seq the label of the value node of the sequence
     * @param field the name of the field of the value
     * @param value the label of the value node of the value
     */
    private AspectGraph hostGraph(String seqField, String seq, String field, String value) {
        var plain = new PlainGraph("host", GraphRole.HOST, true);
        addObject(plain, "Buf", seqField, seq);
        addObject(plain, "Cell", field, value);
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

    /** Adds a node of a given type to a host graph, with one field. */
    private void addObject(PlainGraph plain, String type, String field, String value) {
        var object = plain.addNode();
        plain.addEdge(object, "type:" + type, object);
        var valueNode = plain.addNode();
        plain.addEdge(valueNode, value, valueNode);
        plain.addEdge(object, field, valueNode);
    }

    /** Returns the grammar in whose context the rules and hosts are built. */
    private static GrammarModel getGrammar() throws IOException, FormatException {
        return getGrammar(AlgebraFamily.DEFAULT);
    }

    /**
     * Returns the grammar in whose context the rules and hosts are built, with a given
     * algebra family: that of the fixture, whose type graph has a field for a sequence
     * and for a value of every sort.
     */
    private static GrammarModel getGrammar(AlgebraFamily family) throws IOException, FormatException {
        var result = grammars.get(family);
        if (result == null) {
            result = Groove.loadGrammar("junit/rules/elems");
            var properties = result.getProperties().clone();
            properties.setAlgebraFamily(family);
            result.setProperties(properties);
            grammars.put(family, result);
        }
        return result;
    }

    /** The grammars in whose context the rules and hosts are built, once loaded. */
    private static final Map<AlgebraFamily,@Nullable GrammarModel> grammars = new LinkedHashMap<>();
}
