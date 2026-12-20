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

import static nl.utwente.groove.test.grammar.UserTypeFixture.COUNT_ON_STACK;
import static nl.utwente.groove.test.grammar.UserTypeFixture.edge;
import static nl.utwente.groove.test.grammar.UserTypeFixture.typeGraph;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.AlgebraFamily;
import nl.utwente.groove.algebra.Constant;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.aspect.GraphConverter;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.HostModel;
import nl.utwente.groove.grammar.type.TypeEdge;
import nl.utwente.groove.grammar.type.TypeLabel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the declared user types of attributes (gh #944): a type graph label
 * {@code user=Name:field}, with the simple name of a user type or user interface.
 * The declared type holds in every state: a host graph is checked against it
 * when it is loaded, and a rule can assign a value to the attribute only if
 * the value is known to be of the declared type. In return, a value that a rule reads
 * from the attribute is known to be of that type.
 * <p>
 * The type graph is that of {@link UserTypeFixture}: a node type {@code A} with
 * the attributes {@code u} (without declared user type), {@code s} (a stack),
 * {@code q} (a queue), {@code c} (a container) and {@code k} (a counter).
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-11")
public class UserTypeAttributeTest {
    /** Unloads the user classes, which every grammar of the fixture loads,
     * so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserTypeFixture.unloadUserClasses();
    }

    /** The conversion of a type graph back to an aspect graph, which is what the type
     * graph preview shows, declares the attributes as they were declared in the first place.
     */
    @Test
    @AIGenerated("Claude Opus 5.5, 2026-12")
    public void testConversion() throws IOException {
        var typeGraph = UserTypeFixture
            .newGrammar(typeGraph("type", "user:u", "user=UserTypeStack:s", "userseq:l",
                                  "userseq=UserTypeStack:m"))
            .getTypeGraph();
        var aspectGraph = GraphConverter.toAspect(typeGraph);
        assertEquals(List.of(), messages(aspectGraph.getErrors()));
        var labels = aspectGraph
            .edgeSet()
            .stream()
            .map(e -> e.label().toString())
            .filter(l -> l.startsWith("user"))
            .sorted()
            .toList();
        assertEquals(List.of("user:u", "user=UserTypeStack:s", "userseq:l",
                             "userseq=UserTypeStack:m"), labels);
    }

    /** The declared types end up on the attributes of the type graph and in the
     * typing of its fields.
     */
    @Test
    public void testTypeGraph() throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        assertEquals(List.of(), messages(grammar.getTypeModel().getErrors()));
        var typeGraph = grammar.getTypeGraph();
        assertNull(getAttribute(grammar, "u").getUserType());
        assertEquals("UserTypeStack", getAttribute(grammar, "s").getUserType());
        assertEquals("UserContainer", getAttribute(grammar, "c").getUserType());
        var fields = typeGraph.getTypeSortMap().get(TypeLabel.createLabel("type:A"));
        assertNotNull(fields);
        assertEquals(Optional.empty(), fields.getUserType("u"));
        assertEquals(Optional.of("UserTypeStack"), fields.getUserType("s"));
        assertEquals(Optional.of("UserContainer"), fields.getUserType("c"));
    }

    /** A declared type has to be a loaded user type or user interface,
     * and an attribute has one declaration.
     */
    @Test
    public void testTypeGraphErrors() throws IOException {
        assertTypeError("Unknown user type 'Stak'", typeGraph("type", "user=Stak:s"));
        assertTypeError("Attribute 's' is declared twice",
                        typeGraph("type", "user:s", "user=UserTypeStack:s"));
        assertTypeError("Attribute 's' is declared twice",
                        typeGraph("type", "user=UserTypeQueue:s", "user=UserTypeStack:s"));
        // also over the type graphs of a grammar
        assertTypeError("Attribute 's' of 'A' is declared with and without user type or with distinct user types",
                        typeGraph("one", "user=UserTypeStack:s"), typeGraph("two", "user:s"));
        assertTypeError("Attribute 's' of 'A' is declared with and without user type or with distinct user types",
                        typeGraph("one", "user=UserTypeStack:s"),
                        typeGraph("two", "user=UserContainer:s"));
        var same = UserTypeFixture
            .newGrammar(typeGraph("one", "user=UserTypeStack:s"),
                        typeGraph("two", "user=UserTypeStack:s", "user:u"));
        assertEquals(List.of(), messages(same.getTypeModel().getErrors()));
        // without user classes every declared type is unknown
        var grammar = UserTypeFixture.newGrammar(typeGraph("type", "user=UserTypeStack:s"));
        UserTypeFixture.unloadUserClasses();
        assertEquals(List.of("Error in type 'type': Unknown user type 'UserTypeStack'"),
                     messages(grammar.getTypeModel().getErrors()));
    }

    /** A value in a host graph has to be of the declared type of its attribute. */
    @Test
    public void testHostGraph() throws IOException {
        assertHostErrors(List.of(), edge("a", "s", "v"),
                         edge("v", "user:UserTypeStack(\"x\")", "v"));
        assertHostErrors(List.of(), edge("a", "let:s = UserTypeStack(\"x\",1,2)", "a"),
                         edge("a", "let:c = UserTypeQueue(\"y\")", "a"),
                         edge("a", "let:u = UserTypeCounter(\"z\",1)", "a"));
        assertHostErrors(List.of("Value UserTypeQueue(\"y\") of 's' should have type UserTypeStack"),
                         edge("a", "s", "v"), edge("v", "user:UserTypeQueue(\"y\")", "v"));
        assertHostErrors(List.of("Value UserTypeQueue(\"y\") of 's' should have type UserTypeStack"),
                         edge("a", "let:s = UserTypeQueue(\"y\")", "a"));
        assertHostErrors(List
            .of("Value UserTypeCounter(\"z\",1) of 'c' should have type UserContainer"),
                         edge("a", "let:c = UserTypeCounter(\"z\",1)", "a"));
        // the outcome of a call is checked like a written value (gh #950)
        assertHostErrors(List.of(), edge("a", "let:s = push(UserTypeStack(\"x\"),1)", "a"),
                         edge("a", "let:c = push(UserTypeQueue(\"y\"),1)", "a"));
        assertHostErrors(List
            .of("Value UserTypeQueue(\"y\",1) of 's' should have type UserTypeStack"),
                         edge("a", "let:s = push(UserTypeQueue(\"y\"),1)", "a"));
    }

    /** A value that a rule reads from a declared attribute is of the declared type. */
    @Test
    public void testRead() throws IOException {
        // a node without declared type
        assertRuleErrors(List.of(), value("x", "user:", "s"), edge("n", "int:next(x)", "n"));
        assertRuleErrors(List.of(COUNT_ON_STACK), value("x", "user:", "s"),
                         edge("c", "int:count(x)", "c"));
        assertRuleErrors(List.of(), value("x", "user:", "u"), edge("c", "int:count(x)", "c"));
        // a field in an expression
        assertRuleErrors(List.of(), edge("a", "id:a", "a"), edge("n", "int:next(a.s)", "n"));
        assertRuleErrors(List.of(COUNT_ON_STACK), edge("a", "id:a", "a"),
                         edge("c", "int:count(a.s)", "c"));
        assertRuleErrors(List.of(COUNT_ON_STACK), edge("a", "test:count(s) > 0", "a"));
        assertRuleErrors(List.of(), edge("a", "test:count(k) > 0", "a"));
        // a node read from two attributes is what both say
        assertRuleErrors(List.of(), value("x", "user:", "s"), edge("a", "c", "x"),
                         edge("t", "user=UserTypeStack:push(x,1)", "t"));
        assertRuleErrors(List
            .of("No user type fits all uses of this value: the value of 'c' is declared as UserContainer, the value of 'k' is declared as UserTypeCounter"),
                         value("x", "user:", "c"), edge("a", "k", "x"),
                         edge("n", "int:next(x)", "n"));
    }

    /** A node with a declared type takes the value of an attribute only if
     * the attribute is declared to hold nothing else.
     */
    @Test
    public void testReadIntoDeclared() throws IOException {
        assertRuleErrors(List.of(), value("x", "user=UserTypeStack:", "s"));
        assertRuleErrors(List.of(), value("x", "user=UserContainer:", "s"));
        assertRuleErrors(List.of(), value("x", "user=UserNamed:", "k"));
        assertRuleErrors(List
            .of("The value of 'u' has no declared user type, but is read into a node declared as UserTypeStack"),
                         value("x", "user=UserTypeStack:", "u"));
        assertRuleErrors(List
            .of("The value of 'c' is declared as UserContainer, but is read into a node declared as UserTypeStack"),
                         value("x", "user=UserTypeStack:", "c"));
        assertRuleErrors(List
            .of("The value of 'q' is declared as UserTypeQueue, but is read into a node declared as UserTypeStack"),
                         value("x", "user=UserTypeStack:", "q"));
        // also in an embargo
        assertRuleErrors(List
            .of("The value of 'u' has no declared user type, but is read into a node declared as UserTypeStack"),
                         edge("z", "user=UserTypeStack:", "z"), edge("z", "not:", "z"),
                         edge("a", "not:u", "z"));
    }

    /** A rule assigns a value to a declared attribute only if the value is known to be
     * of the declared type.
     */
    @Test
    public void testWrite() throws IOException {
        // from an attribute of the same type, or built from one
        assertRuleErrors(List.of(), value("x", "user:", "s"), edge("b", "type:A", "b"),
                         edge("b", "new:", "b"), edge("b", "new:s", "x"));
        assertRuleErrors(List.of(), edge("a", "let:s = push(s,1)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:c = push(s,1)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:c = q", "a"));
        assertRuleErrors(List.of(), edge("a", "let:s = UserTypeStack(\"x\")", "a"));
        // anything goes into an attribute without declared type
        assertRuleErrors(List.of(), edge("a", "let:u = q", "a"));
        assertRuleErrors(List.of(), edge("a", "let:u = push(u,1)", "a"));
        // a value of another type
        assertRuleErrors(List
            .of("Value of type UserTypeQueue assigned to 's', which is declared as UserTypeStack"),
                         edge("a", "let:s = q", "a"));
        assertRuleErrors(List
            .of("Value of type UserTypeQueue assigned to 's', which is declared as UserTypeStack"),
                         edge("a", "let:s = UserTypeQueue(\"y\")", "a"));
        assertRuleErrors(List
            .of("Value of type UserTypeQueue assigned to 's', which is declared as UserTypeStack"),
                         value("x", "user:", "q"), edge("b", "type:A", "b"),
                         edge("b", "new:", "b"), edge("b", "new:s", "x"));
        // a value that is not known to be of the type
        assertRuleErrors(List.of(NOT_KNOWN_S + "any user type"), edge("a", "let:s = u", "a"));
        assertRuleErrors(List.of(NOT_KNOWN_S + "UserContainer"), edge("a", "let:s = c", "a"));
        assertRuleErrors(List.of(NOT_KNOWN_S + "UserContainer"),
                         edge("a", "let:s = push(u,1)", "a"));
        // also if a use on the level implies it
        assertRuleErrors(List.of(NOT_KNOWN_S + "any user type"), value("x", "user:", "u"),
                         edge("b", "bool:sameItems(x,UserTypeStack(\"y\"))", "b"),
                         edge("a", "let:s = x", "a"));
        // on a sub-level
        assertRuleErrors(List.of(NOT_KNOWN_S + "UserContainer"), edge("f", "forall:", "f"),
                         edge("b", "type:A", "b"), edge("b", "at", "f"),
                         edge("b", "let:s = c", "b"));
    }

    /**
     * The user point constant is the user value of the point algebra family (gh #942):
     * it is allowed in a host graph of a grammar with that family, where no declared
     * type is checked against it, and not in a host graph under another family
     * or in a rule.
     */
    @Test
    @AIGenerated("Claude Fable 5.2, 2026-12")
    public void testUserPoint() throws IOException, FormatException {
        var error = Constant.USER_POINT_ERROR.formatted("AnyU");
        assertHostErrors(List.of(error), edge("a", "u", "v"), edge("v", "user:AnyU", "v"));
        assertHostErrors(List.of(error), edge("a", "let:u = AnyU", "a"));
        for (var family : AlgebraFamily.values()) {
            var grammar = UserTypeFixture.newGrammar();
            var properties = grammar.getProperties().clone();
            properties.setAlgebraFamily(family);
            grammar.setProperties(properties);
            UserTypeFixture.loadUserClasses();
            var host = UserTypeFixture
                .graph(grammar, GraphRole.HOST, edge("a", "let:u = AnyU", "a"),
                       edge("a", "let:s = AnyU", "a"));
            var model = new HostModel(grammar, host);
            var expected = family == AlgebraFamily.POINT
                ? List.of()
                : List.of(error, error);
            assertEquals(expected, UserTypeFixture.toStrings(model.getErrors(), model.getSource()),
                         family.getName());
        }
        assertRuleErrors(List.of(error), edge("a", "let:u = AnyU", "a"));
        assertRuleErrors(List.of(error), edge("a", "let:u = push(AnyU,1)", "a"));
    }

    /** Returns the edges that make a node of a given name a value of {@code a},
     * with a given sort label, read from a given attribute.
     */
    private String[][] value(String name, String sortLabel, String attribute) {
        return new String[][] {edge(name, sortLabel, name)[0], edge(name, "id:" + name, name)[0],
            edge("a", attribute, name)[0]};
    }

    /** Asserts that a rule over the type graph of the fixture has the given errors,
     * in that order.
     */
    private void assertRuleErrors(List<String> expected, String[][]... edges) throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var rule = UserTypeFixture.graph(grammar, GraphRole.RULE, edges);
        assertEquals(expected, UserTypeFixture.ruleErrors(grammar, rule));
    }

    /** Asserts that a host graph over the type graph of the fixture has the given errors,
     * in that order.
     */
    private void assertHostErrors(List<String> expected, String[][]... edges) throws IOException {
        var grammar = UserTypeFixture.newGrammar();
        var host = UserTypeFixture.graph(grammar, GraphRole.HOST, edges);
        var model = new HostModel(grammar, host);
        assertEquals(expected, UserTypeFixture.toStrings(model.getErrors(), model.getSource()));
    }

    /** Asserts that the type graphs of a grammar have an error that contains a given text. */
    private void assertTypeError(String expected, AspectGraph... types) throws IOException {
        var errors = messages(UserTypeFixture.newGrammar(types).getTypeModel().getErrors());
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains(expected)), errors::toString);
    }

    /** Returns the messages of given errors. */
    private List<String> messages(Iterable<?> errors) {
        var result = new ArrayList<String>();
        errors.forEach(e -> result.add(e.toString()));
        return result;
    }

    /** Returns the attribute of a given name of the node type {@code A} of a grammar. */
    private TypeEdge getAttribute(GrammarModel grammar, String name) {
        for (var edge : grammar.getTypeGraph().edgeSet()) {
            if (edge.text().equals(name)) {
                return edge;
            }
        }
        throw new AssertionError("No attribute " + name);
    }

    /** The start of the error on a value assigned to {@code s} that is not known to be a stack. */
    static private final String NOT_KNOWN_S
        = "The value assigned to 's' is not known to be of type UserTypeStack, as declared: it can be ";
}
