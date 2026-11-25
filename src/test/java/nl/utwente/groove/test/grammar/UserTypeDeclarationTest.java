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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.UserSignature;
import nl.utwente.groove.algebra.UserSignature.TypeSet;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.aspect.AspectKind;
import nl.utwente.groove.grammar.aspect.AspectLabel;
import nl.utwente.groove.grammar.aspect.AspectParser;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.RuleModel;
import nl.utwente.groove.graph.Edge;
import nl.utwente.groove.graph.Element;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.Node;
import nl.utwente.groove.graph.plain.PlainGraph;
import nl.utwente.groove.graph.plain.PlainNode;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.test.algebra.user.UserContainer;
import nl.utwente.groove.test.algebra.user.UserTypeStack;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;

/**
 * Tests the declared user types of rule nodes (gh #944): the label
 * {@code user=Name:}, with the simple name of a user type or user interface.
 * A declaration on a node without expression is what the value of the node is
 * taken to be, and the operations on the node are checked against it;
 * what enters a declared node, through its expression or through an operation
 * that yields it, has to be known to be of the declared type.
 * <p>
 * Every rule has a node {@code a} whose fields {@code p} and {@code q} are
 * the user values {@code x} and {@code y}, declared as the test says;
 * the user classes are the stack, queue, counter and polynomial fixtures of
 * {@code nl.utwente.groove.test.algebra.user}.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-11")
public class UserTypeDeclarationTest {
    /** Loads the grammar in whose context the rules are built, and the user classes. */
    @BeforeEach
    public void setUp() throws IOException {
        var grammar = Groove.loadGrammar("junit/rules/userOps");
        // the implicit type graph is built from the grammar's own rules,
        // which need the grammar's own user classes
        grammar.getTypeGraph();
        this.grammar = grammar;
        UserSignature
            .setUserClass(Stream
                .of("UserTypeStack", "UserTypeQueue", "UserTypeCounter", "UserTypePoly")
                .map(PACKAGE_NAME::extend)
                .toList());
    }

    /** Unloads the user classes, so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserSignature.setUserClass(Collections.emptyList());
    }

    /** The label syntax: where a declared user type is allowed, and that it is printed
     * as it was written.
     */
    @Test
    public void testLabels() {
        var label = parse("user=UserTypeStack:", GraphRole.RULE);
        assertFalse(label.hasErrors(), () -> label.getErrors().toString());
        assertEquals("user=UserTypeStack:", label.toString());
        assertTrue(label.isNodeOnly());
        var aspect = label.getAspects().get(0);
        assertEquals(AspectKind.USER, aspect.getKind());
        assertEquals("UserTypeStack", aspect.getUserType());
        assertFalse(aspect.hasContent());
        // with an expression
        var exprLabel = parse("user=UserTypeStack:push(x,1)", GraphRole.RULE);
        assertFalse(exprLabel.hasErrors(), () -> exprLabel.getErrors().toString());
        assertEquals("user=UserTypeStack:push(x,1)", exprLabel.toString());
        assertEquals("UserTypeStack", exprLabel.getAspects().get(0).getUserType());
        // the name is not looked up when the label is parsed
        assertFalse(parse("user=Unknown:", GraphRole.RULE).hasErrors());
        // without declared type there is none
        assertNull(parse("user:", GraphRole.RULE).getAspects().get(0).getUserType());
        // only a name will do, and only after user
        assertError("Invalid user type name ''", "user=:", GraphRole.RULE);
        assertError("Invalid user type name 'a.B'", "user=a.B:", GraphRole.RULE);
        assertError("Prefix int should be followed by ':'", "int=UserTypeStack:", GraphRole.RULE);
        // not on an operator edge, nor after a role
        assertError("not allowed in rule", "user=UserTypeStack:push", GraphRole.RULE);
        assertError("not allowed in rule", "new:user=UserTypeStack:p", GraphRole.RULE);
        // not in a host graph, where a value has its type by itself
        assertError("not allowed in host graph", "user=UserTypeStack:UserTypeStack(\"s\")",
                    GraphRole.HOST);
        // nor in a type graph, as yet
        assertError("not allowed in type graph", "user=UserTypeStack:stack", GraphRole.TYPE);
    }

    /** A node has one declaration. */
    @Test
    public void testDuplicate() {
        assertErrors("user=UserTypeStack:", "user:", List
            .of("Duplicate aspects 'user=UserTypeStack:' and 'user=UserTypeQueue:'"),
                     edge("x", "user=UserTypeQueue:", "x"));
    }

    /** The names that can be declared, and the sets of user types they stand for. */
    @Test
    public void testDeclaredSets() {
        assertEquals(TypeSet.of(UserTypeStack.class), UserSignature.getDeclaredSet("UserTypeStack"));
        var container = UserSignature.getDeclaredSet("UserContainer");
        assertNotNull(container);
        assertEquals(TypeSet.of(UserContainer.class), container);
        assertEquals("UserContainer", container.getName());
        // a user interface that the listed classes implement, though it is not listed
        assertNotNull(UserSignature.getDeclaredSet("UserNamed"));
        assertNull(UserSignature.getDeclaredSet("Stack"));
        assertNull(UserSignature.getDeclaredSet("nl.utwente.groove.test.algebra.user.UserTypeStack"));
        // an unknown name is an error of the rule
        assertErrors("user=Stack:", "user:", List.of("Unknown user type 'Stack'"));
        assertErrors("user:", "user:", List.of("Unknown user type 'Stack'"),
                     edge("t", "user=Stack:push(x,1)", "t"));
    }

    /** Without user classes every declared type is unknown. */
    @Test
    public void testNoUserClasses() {
        UserSignature.setUserClass(Collections.emptyList());
        assertErrors("user=UserTypeStack:", "user:", List.of("Unknown user type 'UserTypeStack'"));
    }

    /** The operations on a declared node are checked against the declared type,
     * in expressions and where they are drawn by hand.
     */
    @Test
    public void testDeclaredVariable() {
        assertErrors("user=UserTypeStack:", "user:", List.of(), edge("n", "int:next(x)", "n"),
                     edge("t", "user:push(x,1)", "t"));
        assertErrors("user=UserTypeStack:", "user:", List.of(COUNT_ON_STACK),
                     edge("c", "int:count(x)", "c"));
        assertErrors("user=UserTypeStack:", "user:", List.of(COUNT_ON_STACK),
                     edge("a", "test:count(x) > 0", "a"));
        assertErrors("user=UserTypeStack:", "user:", List.of(COUNT_ON_STACK),
                     edge("p", "prod:", "p"), edge("p", "arg:0", "x"),
                     edge("p", "user:count", "c"), edge("c", "int:", "c"));
        // a user interface admits what all of its user types have, and nothing else
        assertErrors("user=UserContainer:", "user:", List.of(), edge("n", "int:next(x)", "n"),
                     edge("s", "string:name(x)", "s"));
        assertErrors("user=UserContainer:", "user:",
                     List
                         .of("User operation 'count' is not implemented for a value of type UserContainer, only for UserTypeCounter"),
                     edge("c", "int:count(x)", "c"));
        // the types of two declared arguments have to go together
        assertErrors("user=UserTypeStack:", "user=UserTypeStack:", List.of(),
                     edge("b", "bool:sameItems(x,y)", "b"));
        assertErrors("user=UserTypeStack:", "user=UserTypeQueue:",
                     List
                         .of("Parameter 1 of user operation 'sameItems' should have type UserTypeStack rather than UserTypeQueue, as implemented for UserTypeStack"),
                     edge("b", "bool:sameItems(x,y)", "b"));
    }

    /** The value of a declared expression node has to be known to be of the declared type. */
    @Test
    public void testDeclaredExpression() {
        // a call
        assertErrors("user=UserTypeStack:", "user:", List.of(),
                     edge("t", "user=UserTypeStack:push(x,1)", "t"));
        assertErrors("user=UserTypeStack:", "user:", List.of(),
                     edge("t", "user=UserContainer:push(x,1)", "t"));
        assertErrors("user:", "user:", List.of(NOT_KNOWN_STACK + "UserContainer"),
                     edge("t", "user=UserTypeStack:push(x,1)", "t"));
        assertErrors("user=UserContainer:", "user:", List.of(NOT_KNOWN_STACK + "UserContainer"),
                     edge("t", "user=UserTypeStack:push(x,1)", "t"));
        assertErrors("user=UserTypeQueue:", "user:",
                     List.of("The value has type UserTypeQueue, but is declared as UserTypeStack"),
                     edge("t", "user=UserTypeStack:push(x,1)", "t"));
        // a constant
        assertErrors("user:", "user:", List.of(),
                     edge("t", "user=UserTypeStack:UserTypeStack(\"s\")", "t"));
        assertErrors("user:", "user:", List.of(),
                     edge("t", "user=UserNamed:UserTypeCounter(\"c\",1)", "t"));
        assertErrors("user:", "user:",
                     List.of("The value has type UserTypeQueue, but is declared as UserTypeStack"),
                     edge("t", "user=UserTypeStack:UserTypeQueue(\"q\")", "t"));
        // a variable: the declaration is not one of the variable
        assertErrors("user=UserTypeStack:", "user:", List.of(),
                     edge("t", "user=UserTypeStack:x", "t"));
        assertErrors("user:", "user:", List.of(NOT_KNOWN_STACK + "any user type"),
                     edge("t", "user=UserTypeStack:x", "t"));
        assertErrors("user:", "user:", List.of(NOT_KNOWN_STACK + "any user type"),
                     edge("t", "user=UserTypeStack:x", "t"), edge("c", "int:count(x)", "c"));
        // a field
        assertErrors("user:", "user:", List.of(NOT_KNOWN_STACK + "any user type"),
                     edge("t", "user=UserTypeStack:a.p", "t"), edge("a", "id:a", "a"));
        assertErrors("user=UserTypeStack:", "user:", List.of(),
                     edge("t", "user=UserTypeStack:a.p", "t"), edge("a", "id:a", "a"));
        // the declared type of an expression node is what its identifier stands for
        assertErrors("user=UserTypeStack:", "user:", List.of(),
                     edge("t", "user=UserTypeStack:push(x,1)", "t"), edge("t", "id:t", "t"),
                     edge("n", "int:next(t)", "n"));
        assertErrors("user=UserTypeStack:", "user:", List.of(COUNT_ON_STACK),
                     edge("t", "user=UserTypeStack:push(x,1)", "t"), edge("t", "id:t", "t"),
                     edge("c", "int:count(t)", "c"));
    }

    /** What is known of a value does not include what its uses imply: those say
     * what the value is if no operation fails, and a declaration is to hold regardless.
     */
    @Test
    public void testUsesAreNotKnowledge() {
        // x has the same items as a stack, so it is inferred to be one,
        // which is why count fails
        assertErrors("user:", "user:",
                     List
                         .of("No user type fits all uses of this value: 'sameItems' takes "
                             + CONTAINER + ", 'count' takes UserTypeCounter"),
                     edge("b", "bool:sameItems(x,UserTypeStack(\"s\"))", "b"),
                     edge("c", "int:count(x)", "c"));
        // but it is not known to be one
        assertErrors("user:", "user:", List.of(NOT_KNOWN_STACK + "UserContainer"),
                     edge("b", "bool:sameItems(x,UserTypeStack(\"s\"))", "b"),
                     edge("t", "user=UserTypeStack:push(x,1)", "t"));
    }

    /** An operation drawn by hand that yields a declared node has to be known
     * to yield the declared type.
     */
    @Test
    public void testDeclaredTarget() {
        assertErrors("user=UserTypeStack:", "user:", List.of(), push("x", "t"),
                     edge("t", "user=UserTypeStack:", "t"));
        assertErrors("user:", "user:",
                     List
                         .of("User operation 'push' yields a value that is not known to be of type UserTypeStack, as declared for its target: it can be UserContainer"),
                     push("x", "t"), edge("t", "user=UserTypeStack:", "t"));
        assertErrors("user=UserTypeQueue:", "user:",
                     List
                         .of("User operation 'push' yields a value of type UserTypeQueue, but its target has type UserTypeStack"),
                     push("x", "t"), edge("t", "user=UserTypeStack:", "t"));
        // a chain of operations is known from its start
        assertErrors("user=UserTypeStack:", "user:", List.of(), push("x", "s"),
                     edge("s", "user:", "s"), push("s", "t", "r"),
                     edge("t", "user=UserTypeStack:", "t"));
        // an operation in an embargo only tests the declared value
        assertErrors("user=UserTypeStack:", "user:", List.of(),
                     edge("z", "user:", "z"), edge("z", "not:", "z"), edge("a", "not:p", "z"),
                     push("z", "x", "r", "not:"));
    }

    /** Returns the edges of a product node that pushes 1 on a given node, with a given target. */
    private String[][] push(String arg, String target) {
        return push(arg, target, "p");
    }

    /** Returns the edges of a product node of a given name that pushes 1 on a given node,
     * with a given target.
     */
    private String[][] push(String arg, String target, String product) {
        return push(arg, target, product, "");
    }

    /** Returns the edges of a product node of a given name and role that pushes 1
     * on a given node, with a given target.
     */
    private String[][] push(String arg, String target, String product, String role) {
        var one = product + "-1";
        return new String[][] {edge(product, "prod:", product)[0], edge(product, role, product)[0],
            edge(product, role + "arg:0", arg)[0], edge(product, role + "arg:1", one)[0],
            edge(one, "int:1", one)[0], edge(one, role, one)[0],
            edge(product, role + "user:push", target)[0]};
    }

    /** Asserts that a label has no errors but one that contains a given text. */
    private void assertError(String expected, String text, GraphRole role) {
        var errors = new ArrayList<String>();
        parse(text, role).getErrors().forEach(e -> errors.add(e.toString()));
        assertEquals(1, errors.size(), errors::toString);
        assertTrue(errors.get(0).contains(expected), errors::toString);
    }

    /** Parses a label for a given graph role. */
    private AspectLabel parse(String text, GraphRole role) {
        return AspectParser.getInstance().parse(text, role);
    }

    /**
     * Asserts that a rule has the given errors, in that order, each with context
     * elements in the source graph of the rule.
     * @param xLabel the sort label of {@code x}
     * @param yLabel the sort label of {@code y}
     * @param expected the expected error messages
     * @param edges the edges of the rule, on top of those of {@link #ruleGraph}
     */
    private void assertErrors(String xLabel, String yLabel, List<String> expected,
                              String[][]... edges) {
        var model = new RuleModel(getGrammar(), ruleGraph(xLabel, yLabel, edges));
        var source = model.getSource();
        var actual = new ArrayList<String>();
        for (var error : model.getErrors()) {
            actual.add(error.toString());
            var context = error
                .getContext(Element.class)
                .stream()
                .filter(e -> e instanceof Node n
                    ? source.containsNode(n)
                    : source.containsEdge((Edge) e))
                .toList();
            assertFalse(context.isEmpty(), () -> "Error '" + error
                + "' carries no source element, only " + error.getContext(Element.class));
        }
        assertEquals(expected, actual);
    }

    /** Returns an edge of a rule, as its source node name, label and target node name;
     * an empty label stands for no edge.
     */
    private String[][] edge(String source, String label, String target) {
        return new String[][] {{source, label, target}};
    }

    /**
     * Builds a rule graph with a node {@code a} whose fields {@code p} and
     * {@code q} are user values named {@code x} and {@code y}, and given further
     * edges, between nodes that are created as they are named.
     * @param xLabel the sort label of {@code x}
     * @param yLabel the sort label of {@code y}
     */
    private AspectGraph ruleGraph(String xLabel, String yLabel, String[][][] edges) {
        var plain = new PlainGraph("rule", GraphRole.RULE, true);
        Map<String,PlainNode> nodes = new LinkedHashMap<>();
        var a = plain.addNode();
        nodes.put("a", a);
        for (var name : List.of("x", "y")) {
            boolean isX = name.equals("x");
            var value = plain.addNode();
            nodes.put(name, value);
            plain.addEdge(value, isX
                ? xLabel
                : yLabel, value);
            plain.addEdge(value, "id:" + name, value);
            plain.addEdge(a, isX
                ? "p"
                : "q", value);
        }
        for (var group : edges) {
            for (var edge : group) {
                var source = nodes.computeIfAbsent(edge[0], k -> plain.addNode());
                var target = nodes.computeIfAbsent(edge[2], k -> plain.addNode());
                if (!edge[1].isEmpty()) {
                    plain.addEdge(source, edge[1], target);
                }
            }
        }
        plain.setFixed();
        return AspectGraph.newInstance(plain);
    }

    /** Returns the grammar in whose context the rules are built. */
    private GrammarModel getGrammar() {
        var result = this.grammar;
        assert result != null;
        return result;
    }

    /** The grammar in whose context the rules are built, once loaded. */
    private @Nullable GrammarModel grammar;

    /** Description of the user interface {@code UserContainer} in messages. */
    static private final String CONTAINER
        = "UserContainer (implemented by UserTypeStack, UserTypeQueue)";
    /** The error on count applied to a stack. */
    static private final String COUNT_ON_STACK
        = "User operation 'count' is not implemented for a value of type UserTypeStack, only for UserTypeCounter";
    /** The start of the error on a value that is declared as a stack but not known to be one. */
    static private final String NOT_KNOWN_STACK
        = "The value is not known to be of type UserTypeStack, as declared: it can be ";

    static private final QualName PACKAGE_NAME = QualName.name("nl.utwente.groove.test.algebra.user");
}
