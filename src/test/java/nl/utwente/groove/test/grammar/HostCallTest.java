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
import java.util.Collections;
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
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.util.AIGenerated;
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

    /** Asserts that the host graph with a given value has an error that contains a given text. */
    private void assertError(GrammarModel grammar, String value, String expected) {
        var graph = hostGraph(value);
        var errors = graph.hasErrors()
            ? graph.getErrors()
            : new HostModel(grammar, graph).getErrors();
        assertTrue(errors.stream().anyMatch(e -> e.toString().contains(expected)),
                   () -> value + " under " + grammar.getProperties().getAlgebraFamily().getName()
                       + ": " + errors);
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
        var plain = new PlainGraph("host", GraphRole.HOST, true);
        var node = plain.addNode();
        plain.addEdge(node, "type:A", node);
        plain.addEdge(node, "let:x = " + value, node);
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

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
