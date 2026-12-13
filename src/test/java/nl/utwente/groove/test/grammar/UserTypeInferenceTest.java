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
package nl.utwente.groove.test.grammar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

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
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.RuleModel;
import nl.utwente.groove.graph.Edge;
import nl.utwente.groove.graph.Element;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.graph.Node;
import nl.utwente.groove.graph.plain.PlainGraph;
import nl.utwente.groove.graph.plain.PlainNode;
import nl.utwente.groove.io.Groove;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;

/**
 * Tests the inference of the user types of the user-sorted values of a rule
 * at rule compilation (gh #944): a value used by several operations must have
 * a user type that all of them take, also where the operations are drawn by hand
 * as product nodes, which the check of a single expression does not see.
 * An operation on a universal sub-level or in an embargo only reads what
 * is known of a value further out, and does not narrow it.
 * <p>
 * Every rule has a node {@code a} whose fields {@code p} and {@code q} are
 * the user values {@code x} and {@code y}; the user classes are the stack, queue,
 * counter and polynomial fixtures of {@code nl.utwente.groove.test.algebra.user}.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-11")
public class UserTypeInferenceTest {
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

    /** A product node drawn by hand whose argument is the outcome of a push,
     * drawn by hand as well.
     */
    @Test
    public void testHandDrawnProduct() {
        assertErrors(List.of(PUSH_COUNT), edge("p", "prod:", "p"), edge("p", "arg:0", "x"),
                     edge("p", "arg:1", "i"), edge("i", "int:1", "i"),
                     edge("p", "user:push", "t"), edge("t", "user:", "t"),
                     edge("q", "prod:", "q"), edge("q", "arg:0", "t"),
                     edge("q", "user:count", "c"), edge("c", "int:", "c"));
    }

    /** Two operations on one level that take no user type in common. */
    @Test
    public void testConflictingUses() {
        assertErrors(List.of(NEXT_COUNT), edge("n", "int:next(x)", "n"),
                     edge("c", "int:count(x)", "c"));
        // the uses of y in sameItems and count
        assertErrors(List.of("No user type fits all uses of this value: 'sameItems' takes "
            + CONTAINER + ", 'count' takes UserTypeCounter"), edge("b", "bool:sameItems(x,y)", "b"),
                     edge("c", "int:count(y)", "c"));
    }

    /** An operation on a universal sub-level does not narrow a value further out,
     * so other sub-levels can use it differently, but it does read
     * what is known of the value further out.
     */
    @Test
    public void testSubLevels() {
        assertErrors(List.of(), edge("u", "forall:", "u"), edge("n", "int:next(x)", "n"),
                     edge("n", "at", "u"), edge("v", "forall:", "v"),
                     edge("c", "int:count(x)", "c"), edge("c", "at", "v"));
        assertErrors(List.of(NEXT_ON_COUNTER), edge("c", "int:count(x)", "c"),
                     edge("u", "forall:", "u"), edge("n", "int:next(x)", "n"),
                     edge("n", "at", "u"));
    }

    /** Likewise, an operation in an embargo reads what is known of a value further out,
     * and does not narrow it; a value bound by the embargo itself is narrowed there.
     */
    @Test
    public void testEmbargoes() {
        assertErrors(List.of(NEXT_ON_COUNTER), edge("c", "int:count(x)", "c"),
                     edge("n", "int:next(x)", "n"), edge("n", "not:", "n"));
        // two embargoes using a value differently
        assertErrors(List.of(), edge("n", "int:next(x)", "n"), edge("n", "not:", "n"),
                     edge("c", "int:count(x)", "c"), edge("c", "not:", "c"));
        // an embargo with a value of its own, used consistently
        assertErrors(List.of(), edge("c", "int:count(x)", "c"), edge("a", "not:p", "z"),
                     edge("z", "user:", "z"), edge("z", "not:", "z"), edge("z", "id:z", "z"),
                     edge("n", "int:next(push(z,1))", "n"), edge("n", "not:", "n"),
                     edge("m", "int:next(z)", "m"), edge("m", "not:", "m"));
        // and inconsistently
        assertErrors(List.of("No user type fits all uses of this value: 'push' takes "
            + CONTAINER + ", 'count' takes UserTypeCounter"),
                     edge("a", "not:p", "z"), edge("z", "user:", "z"),
                     edge("z", "not:", "z"), edge("z", "id:z", "z"),
                     edge("n", "int:next(push(z,1))", "n"), edge("n", "not:", "n"),
                     edge("c", "int:count(z)", "c"), edge("c", "not:", "c"));
    }

    /** Correct uses of user values. */
    @Test
    public void testCorrect() {
        assertErrors(List.of(), edge("n", "int:next(push(x,1))", "n"));
        assertErrors(List.of(), edge("b", "bool:sameItems(push(x,1),y)", "b"));
        assertErrors(List.of(), edge("b", "bool:sameItems(x,y)", "b"),
                     edge("n", "int:next(x)", "n"), edge("s", "string:name(y)", "s"));
        assertErrors(List.of(), edge("s", "string:name(x)", "s"),
                     edge("c", "int:count(x)", "c"));
    }

    /** A user constant drawn by hand as the argument of an operation
     * that does not take its type.
     */
    @Test
    public void testConstantArgument() {
        assertErrors(List.of(NEXT_ON_COUNTER), edge("k", "user:UserTypeCounter(\"c\",1)", "k"),
                     edge("p", "prod:", "p"), edge("p", "arg:0", "k"),
                     edge("p", "user:next", "n"), edge("n", "int:", "n"));
    }

    /** The target of an operation narrows the outcome, and through it the arguments. */
    @Test
    public void testTargetNarrowing() {
        // the outcome of push is the argument of count
        assertErrors(List.of(PUSH_COUNT), edge("t", "user:push(x,1)", "t"),
                     edge("t", "id:t", "t"), edge("c", "int:count(t)", "c"));
        // the outcome of push is a stack, so x is one, which is no counter
        assertErrors(List.of("No user type fits all uses of this value: 'push' takes "
            + CONTAINER + ", 'count' takes UserTypeCounter"), edge("p", "prod:", "p"),
                     edge("p", "arg:0", "x"), edge("p", "arg:1", "i"), edge("i", "int:1", "i"),
                     edge("p", "user:push", "s"), edge("s", "user:UserTypeStack(\"s\")", "s"),
                     edge("c", "int:count(x)", "c"));
        // but it can be a stack with a name
        assertErrors(List.of(), edge("p", "prod:", "p"), edge("p", "arg:0", "x"),
                     edge("p", "arg:1", "i"), edge("i", "int:1", "i"),
                     edge("p", "user:push", "s"), edge("s", "user:UserTypeStack(\"s\")", "s"),
                     edge("m", "string:name(x)", "m"), edge("n", "int:next(x)", "n"));
        // and the target cannot be a counter
        assertErrors(List.of("User operation 'push' yields a value of type " + CONTAINER
            + ", but its target has type UserTypeCounter"), edge("p", "prod:", "p"),
                     edge("p", "arg:0", "x"), edge("p", "arg:1", "i"), edge("i", "int:1", "i"),
                     edge("p", "user:push", "s"),
                     edge("s", "user:UserTypeCounter(\"s\",1)", "s"));
    }

    /**
     * Asserts that a rule has the given errors, in that order, each with context
     * elements in the source graph of the rule.
     * @param expected the expected error messages
     * @param edges the edges of the rule, on top of those of {@link #ruleGraph}
     */
    private void assertErrors(List<String> expected, String[]... edges) {
        var model = new RuleModel(getGrammar(), ruleGraph(edges));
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

    /** Returns an edge of a rule, as its source node name, label and target node name. */
    private String[] edge(String source, String label, String target) {
        return new String[] {source, label, target};
    }

    /**
     * Builds a rule graph with a node {@code a} whose fields {@code p} and
     * {@code q} are user values named {@code x} and {@code y}, and given further
     * edges, between nodes that are created as they are named.
     */
    private AspectGraph ruleGraph(String[][] edges) {
        var plain = new PlainGraph("rule", GraphRole.RULE, true);
        Map<String,PlainNode> nodes = new LinkedHashMap<>();
        var a = plain.addNode();
        nodes.put("a", a);
        for (var name : List.of("x", "y")) {
            var value = plain.addNode();
            nodes.put(name, value);
            plain.addEdge(value, "user:", value);
            plain.addEdge(value, "id:" + name, value);
            plain.addEdge(a, name.equals("x")
                ? "p"
                : "q", value);
        }
        for (var edge : edges) {
            var source = nodes.computeIfAbsent(edge[0], k -> plain.addNode());
            var target = nodes.computeIfAbsent(edge[2], k -> plain.addNode());
            plain.addEdge(source, edge[1], target);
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
    /** The error on a value that is both a container and a counter. */
    static private final String NEXT_COUNT = "No user type fits all uses of this value: 'next' takes "
        + CONTAINER + ", 'count' takes UserTypeCounter";
    /** The error on a value that is the outcome of a push and a counter. */
    static private final String PUSH_COUNT = "No user type fits all uses of this value: 'push' yields "
        + CONTAINER + ", 'count' takes UserTypeCounter";
    /** The error on next applied to a counter. */
    static private final String NEXT_ON_COUNTER
        = "User operation 'next' is not implemented for a value of type UserTypeCounter, only for "
            + CONTAINER;

    static private final QualName PACKAGE_NAME = QualName.name("nl.utwente.groove.test.algebra.user");
}
