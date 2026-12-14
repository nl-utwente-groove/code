/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2026 University of Twente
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
package nl.utwente.groove.test.grammar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.syntax.CallExpr;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.host.HostGraph;
import nl.utwente.groove.grammar.host.ValueNode;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.HostModel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.plain.PlainGraph;
import nl.utwente.groove.graph.plain.PlainNode;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.test.algebra.user.UserOpsCounting;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests call expressions as the values of attributes in a host graph (gh #950):
 * a closed call of determinate operators is evaluated when the host graph is
 * compiled, under the algebra family of the grammar.
 * The grammar is that of the user operations fixture, for its user classes; it has
 * no type graph.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class HostCallTest {
    /** Unloads the user classes, which the grammar of the fixture loads,
     * so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /**
     * Under the default and the big family, the compiled host graph has the constant
     * for the outcome of the call, which is the value in the start state.
     */
    @Test
    public void testEvaluated() throws Exception {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            var grammar = getGrammar(family);
            for (var c : VALUES) {
                var model = new HostModel(grammar, hostGraph(c[0]));
                assertFalse(model.hasErrors(), () -> c[0] + ": " + model.getErrors());
                var node = getValue(model.toResource());
                assertInstanceOf(Constant.class, node.toTerm(), c[0]);
                assertEquals(c[1], node.getSymbol(), c[0]);
                assertEquals(c[1], getStartValue(grammar, c[0]).getSymbol(), c[0]);
            }
        }
    }

    /**
     * Under the term family the call is the value, and under the point family the
     * value is that of the family; in both cases the compiled host graph has the call,
     * from which the start state gets its value (see {@link GTS}).
     * The fixture does not compile under the term family, so the conversion to the
     * family is done here.
     */
    @Test
    public void testNotEvaluated() throws Exception {
        for (var family : List.of(AlgebraFamily.TERM, AlgebraFamily.POINT)) {
            var grammar = getGrammar(family);
            for (var c : VALUES) {
                var model = new HostModel(grammar, hostGraph(c[0]));
                assertFalse(model.hasErrors(), () -> c[0] + ": " + model.getErrors());
                assertInstanceOf(CallExpr.class, getValue(model.toResource()).toTerm(), c[0]);
            }
        }
        assertEquals("one() + 1", getFamilyValue(AlgebraFamily.TERM, "one() + 1").getSymbol());
        assertEquals("0", getFamilyValue(AlgebraFamily.POINT, "one() + 1").getSymbol());
        assertEquals("AnyU", getFamilyValue(AlgebraFamily.POINT, "UserTypeIntBool(one(), true)")
            .getSymbol());
    }

    /**
     * A call whose outcome is an error value is an error of the host graph, as a written
     * error constant is; not under the term family, which does not compute.
     */
    @Test
    public void testErrorValue() throws Exception {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            var grammar = getGrammar(family);
            assertError(grammar, "1 / 0", "Expression '1 / 0' has an error value");
            assertError(grammar, "charAt(\"abc\", 7)",
                        "Expression 'charAt(\"abc\", 7)' has an error value");
            // the cause is that of the innermost call
            assertError(grammar, "1 + getInt(UserTypeIntBool(1 / 0, true))",
                        "has an error value (" + (family == AlgebraFamily.BIG
                            ? "BigInteger divide by zero"
                            : "/ by zero") + ")");
        }
        var term = getGrammar(AlgebraFamily.TERM);
        assertFalse(new HostModel(term, hostGraph("1 / 0")).hasErrors());
    }

    /**
     * A call in a host graph has to be a closed term without enumerators, set operators
     * and operators that are declared to be indeterminate, at any depth.
     */
    @Test
    public void testRefused() throws Exception {
        for (var family : AlgebraFamily.values()) {
            var grammar = getGrammar(family);
            assertError(grammar, "randomInt(3)",
                        "Indeterminate operator 'randomInt' not allowed in host graphs");
            assertError(grammar, "1 + max(randomInt(3), 2)",
                        "Indeterminate operator 'randomInt' not allowed in host graphs");
            assertError(grammar, "range(3) + 1", "Enumerator 'range' only allowed in rules");
            assertError(grammar, "y + 1", "only allowed in rules");
            assertError(grammar, "one() + self.y", "only allowed in rules");
        }
    }

    /** The user point constant is refused inside a call as it is by itself. */
    @Test
    public void testUserPoint() throws Exception {
        var error = Constant.USER_POINT_ERROR.formatted("isNeg(AnyU)");
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG, AlgebraFamily.TERM)) {
            assertError(getGrammar(family), "isNeg(AnyU)", error);
        }
        var point = getGrammar(AlgebraFamily.POINT);
        assertFalse(new HostModel(point, hostGraph("isNeg(AnyU)")).hasErrors());
    }

    /**
     * A value node can have an identifier, by which the expressions of the graph refer to
     * its value; the label of such a node can be an expression as well.
     */
    @Test
    public void testIdentifiers() throws Exception {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            var grammar = getGrammar(family);
            // a constant, referred to in a call and by itself
            assertValue("6", grammar, X_IS + "v + 1", "v", "id:v", "v", "int:5");
            assertValue("5", grammar, X_IS + "v", "v", "id:v", "v", "int:5");
            assertValue("\"abc\"", grammar, X_IS + "s + \"c\"", "s", "id:s", "s",
                        "string:\"ab\"");
            // an expression as the label of the value node
            assertValue("4", grammar, X_IS + "v * 2", "v", "id:v", "v", "int:one() + 1");
            assertValue("1", grammar, X_IS + "getInt(p)", "p", "id:p", "p",
                        "user:UserTypeIntBool(one(), true)");
            // a value node that refers to another one, declared after it
            assertValue("5", grammar, X_IS + "w + v", "w", "id:w", "w", "int:v + 1", "v", "id:v",
                        "v", "int:2");
            // the value node as the target of an edge
            assertValue("2", grammar, "a", "x", "v", "v", "id:v", "v", "int:one() + 1");
            assertValue("3", grammar, "a", "x", "v", "v", "int:one() + 2");
        }
        // under the term family the references are replaced, and nothing is computed
        var term = getGrammar(AlgebraFamily.TERM);
        var model = new HostModel(term, graph(X_IS + "v * 2", "v", "id:v", "v", "int:one() + 1"));
        assertFalse(model.hasErrors(), () -> model.getErrors().toString());
        assertEquals("(one() + 1)*2", getValue(model.toResource()).getSymbol());
    }

    /**
     * A call in method form and a field of a user value are evaluated as the call
     * form is (gh #951), on a constant and on the identifier of a value node. The
     * attributes of the nodes of a host graph stay out of reach.
     */
    @Test
    public void testMethodForm() throws Exception {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            var grammar = getGrammar(family);
            assertValue("4", grammar, X_IS + "UserTypeIntBool(4, true).intField");
            assertValue("3", grammar, X_IS + "UserTypeString(\"abc\").size()");
            assertValue("[1, 2, 3]", grammar, X_IS + "UserTypePoly(\"p\", 1, 2).append(3).coeffs");
            assertValue("2", grammar, X_IS + "p.intField + 1", "p", "id:p", "p",
                        "user:UserTypeIntBool(one(), true)");
            assertValue("6", grammar, X_IS + "s.size() + length(s.stringField)", "s", "id:s",
                        "s", "user:UserTypeString(\"ab\" + \"c\")");
        }
        var grammar = getGrammar(AlgebraFamily.DEFAULT);
        assertError(grammar, "self.y.intField", "only allowed in rules");
        assertGraphError(grammar, "only allowed in rules", X_IS + "a.y.intField", "a", "id:a");
    }

    /**
     * The expression of a value node is evaluated once, however often its identifier is
     * referred to: the identifier stands for one value. This is tested with an operation
     * that counts its invocations.
     */
    @Test
    public void testEvaluatedOnce() throws Exception {
        for (var family : List.of(AlgebraFamily.DEFAULT, AlgebraFamily.BIG)) {
            var grammar = getGrammar(family);
            var classes = new ArrayList<>(grammar.getProperties().getUserOperations());
            classes.add(QualName.parse(UserOpsCounting.class.getName()));
            UserSignature.setUserClass(classes);
            UserOpsCounting.reset();
            // v is 1, w is 2, x is 1 + 2 + 1
            assertValue("4", grammar, X_IS + "v + w + v", "v", "id:v", "v", "int:count()", "w",
                        "id:w", "w", "int:v + 1");
            assertEquals(2, UserOpsCounting.count());
        }
    }

    /** The errors of value nodes with an identifier and of the references to them. */
    @Test
    public void testIdentifierErrors() throws Exception {
        var grammar = getGrammar(AlgebraFamily.DEFAULT);
        // no such value node
        assertGraphError(grammar, "only allowed in rules", X_IS + "u + 1", "v", "id:v", "v", "int:5");
        // an identifier of a node that is not a value node
        assertGraphError(grammar, "only allowed in rules", X_IS + "a + 1", "a", "id:a");
        // circular
        assertGraphError(grammar, "Variable dependency cycle", "v", "id:v", "v", "int:v + 1");
        assertGraphError(grammar, "Variable dependency cycle", X_IS + "v", "v", "id:v", "v",
                         "int:w + 1", "w", "id:w", "w", "int:v + 1");
        // one value per identifier
        assertGraphError(grammar, "Duplicate node ID 'v'", X_IS + "v", "v", "id:v", "v", "int:5", "w",
                    "id:v", "w", "int:6");
        assertGraphError(grammar, "Duplicate node ID 'a'", "v", "id:a", "v", "int:5", "a", "id:a");
        // the restrictions hold of the expression of a value node
        assertGraphError(grammar, "Indeterminate operator 'randomInt' not allowed in host graphs",
                    X_IS + "v + 1", "v", "id:v", "v", "int:randomInt(3)");
        assertGraphError(grammar, "has an error value", X_IS + "v + 1", "v", "id:v", "v", "int:1 / 0");
        // neither a constant nor an expression of the sort
        assertGraphError(grammar, "", "v", "int:1.5");
        assertGraphError(grammar, "", "v", "int:\"a\" + \"b\"");
        assertGraphError(grammar, "", "v", "int:1 +");
    }

    /**
     * Start graphs that are merged share the value nodes with the same identifier, which
     * therefore have to have the same value.
     */
    @Test
    public void testMergedIdentifiers() throws Exception {
        var one = graph(X_IS + "v + 1", "v", "id:v", "v", "int:5");
        var same = graph("a", "let:y = v", "v", "id:v", "v", "int:5");
        var other = graph("a", "let:y = v", "v", "id:v", "v", "int:6");
        assertFalse(AspectGraph.mergeGraphs(List.of(one, same)).hasErrors());
        var merged = AspectGraph.mergeGraphs(List.of(one, other));
        assertTrue(merged.getErrors().toString().contains("Node ID 'v' stands for another value"),
                   () -> merged.getErrors().toString());
    }

    /** Asserts that the attribute {@code x} of a host graph has a value with a given symbol.
     * @param labels the source, label and target of each edge of the graph, in turn; without
     * a target for the last one if that is a loop
     */
    private void assertValue(String expected, GrammarModel grammar,
                             String... labels) throws FormatException {
        var model = new HostModel(grammar, graph(labels));
        assertFalse(model.hasErrors(), () -> List.of(labels) + ": " + model.getErrors());
        assertEquals(expected, getValue(model.toResource()).getSymbol(), List.of(labels)::toString);
    }

    /** Asserts that a host graph has an error that contains a given text.
     * @param labels the edges of the graph, as in {@link #graph(String...)}
     */
    private void assertGraphError(GrammarModel grammar, String expected, String... labels) {
        assertError(grammar, graph(labels), expected);
    }

    /** Asserts that the host graph with a given value has an error that contains a given text. */
    private void assertError(GrammarModel grammar, String value, String expected) {
        assertError(grammar, hostGraph(value), expected);
    }

    /** Asserts that a host graph has an error that contains a given text, and that it
     * is compiled without failure all the same.
     */
    private void assertError(GrammarModel grammar, AspectGraph graph, String expected) {
        var modelErrors = new HostModel(grammar, graph).getErrors();
        assertFalse(modelErrors.isEmpty());
        var errors = graph.hasErrors()
            ? graph.getErrors()
            : modelErrors;
        assertTrue(errors.stream().anyMatch(e -> e.toString().contains(expected)),
                   () -> graph.edgeSet() + " under "
                       + grammar.getProperties().getAlgebraFamily().getName() + ": " + errors);
    }

    /** Returns the value of the attribute {@code x} in the start state of the exploration
     * of a grammar from the host graph with a given value.
     */
    private ValueNode getStartValue(GrammarModel grammar, String value) throws FormatException {
        grammar.setStartGraph(hostGraph(value));
        return getValue(new GTS(grammar.toGrammar()).startState().getGraph());
    }

    /** Returns the value of the attribute {@code x} of the host graph with a given value,
     * compiled under a given algebra family and converted to that family.
     */
    private ValueNode getFamilyValue(AlgebraFamily family, String value) throws IOException,
                                                                         FormatException {
        var model = new HostModel(getGrammar(family), hostGraph(value));
        return getValue(model.toResource().clone(family));
    }

    /** Returns the value of the attribute {@code x} in a compiled host graph. */
    private ValueNode getValue(HostGraph host) {
        for (var edge : host.edgeSet()) {
            if (edge.label().text().equals("x")) {
                return (ValueNode) edge.target();
            }
        }
        throw new AssertionError("No attribute x in " + host);
    }

    /**
     * Builds a host graph with one node, of type {@code A}, that has an attribute {@code x}.
     * @param value the expression for the value of {@code x}
     */
    private AspectGraph hostGraph(String value) {
        return graph(X_IS + value);
    }

    /**
     * Builds a host graph with a node {@code a} of type {@code A} and given further
     * edges.
     * @param labels the source, label and target of each edge, in turn, where the
     * source and target are names of nodes; without a target for a loop. A label
     * without source is a loop on {@code a}, if it is the first one.
     */
    private AspectGraph graph(String... labels) {
        var plain = new PlainGraph("host", GraphRole.HOST, true);
        var nodes = new LinkedHashMap<String,PlainNode>();
        var a = plain.addNode();
        nodes.put("a", a);
        plain.addEdge(a, "type:A", a);
        int i = 0;
        if (labels[0].startsWith("let:")) {
            plain.addEdge(a, labels[0], a);
            i = 1;
        }
        while (i < labels.length) {
            var source = nodes.computeIfAbsent(labels[i], n -> plain.addNode());
            var label = labels[i + 1];
            // a loop, unless the label is that of a binary edge
            boolean loop = label.contains(":");
            var target = loop
                ? source
                : nodes.computeIfAbsent(labels[i + 2], n -> plain.addNode());
            plain.addEdge(source, label, target);
            i += loop
                ? 2
                : 3;
        }
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

    /** The label that gives the node {@code a} its attribute {@code x}, up to the value. */
    private static final String X_IS = "let:x = ";

    /** Loads the grammar of the user operations fixture, with a given algebra family. */
    private GrammarModel getGrammar(AlgebraFamily family) throws IOException,
                                                          FormatException {
        var result = Groove.loadGrammar("junit/rules/userOps");
        var properties = result.getProperties().clone();
        properties.setAlgebraFamily(family);
        result.setProperties(properties);
        return result;
    }

    /** Call expressions, with the symbol of their value under the default and the big family. */
    private static final String[][] VALUES = {{"1 + 1", "2"}, {"one() + 1", "2"},
        {"max(2, 3) * one()", "3"}, {"sqrt(4.0)", "2.0"}, {"\"a\" + charAt(\"abc\", 1)", "\"ab\""},
        {"UserTypeIntBool(one(), true)", "UserTypeIntBool(1,true)"},
        {"getInt(UserTypeIntBool(one() + 4, true))", "5"},
        {"isNeg(UserTypeIntBool(0 - 1, true))", "true"}, {"[1 + 1, 3]", "[2, 3]"},
        {"append([one()], 2)", "[1, 2]"}};
}
