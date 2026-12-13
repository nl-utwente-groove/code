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

import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.HostModel;
import nl.utwente.groove.grammar.type.TypeEdge;
import nl.utwente.groove.grammar.type.TypeLabel;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;

/**
 * Tests the declared element types of sequences of user values (gh #942):
 * {@code userseq=Name:} on a rule node and on an attribute of a type graph, and
 * {@code userseq<Name>} in a control program, with the simple name of a user type
 * or user interface. A declaration is possible wherever sort {@code user} has one,
 * and none is needed; what is checked of a sequence is the set of user types that
 * its elements can have, which the built-in operators on sequences pass on.
 * <p>
 * The type graph has a node type {@code A} with the attributes of {@link UserTypeFixture}
 * and, for sequences, {@code us} (without declared element type), {@code ss} (stacks),
 * {@code qs} (queues) and {@code cs} (containers). The user operations on sequences
 * are those of {@code UserOpsStackSeq}.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Fable 5.2, 2026-12")
public class UserSeqElementTypeTest {
    /** Unloads the user classes, which every grammar of the fixture loads,
     * so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserTypeFixture.unloadUserClasses();
    }

    /** The declared element types end up on the attributes of the type graph and
     * in the typing of its fields, and are shown with the sort.
     */
    @Test
    public void testTypeGraph() throws IOException {
        var grammar = newGrammar();
        assertEquals(List.of(), messages(grammar.getTypeModel().getErrors()));
        assertNull(getAttribute(grammar, "us").getUserType());
        assertEquals("UserTypeStack", getAttribute(grammar, "ss").getUserType());
        assertEquals("UserContainer", getAttribute(grammar, "cs").getUserType());
        var fields = grammar.getTypeGraph().getTypeSortMap().get(TypeLabel.createLabel("type:A"));
        assertNotNull(fields);
        assertEquals(Optional.empty(), fields.getUserType("us"));
        assertEquals(Optional.of("UserTypeStack"), fields.getUserType("ss"));
        assertEquals(Optional.of("UserContainer"), fields.getUserType("cs"));
        assertEquals("userseq<UserTypeStack>",
                     Sort.USERSEQ.toLine("UserTypeStack").toFlatString());
    }

    /** A declared element type has to be a loaded user type or user interface,
     * and an attribute has one declaration.
     */
    @Test
    public void testTypeGraphErrors() throws IOException {
        assertTypeError("Unknown user type 'Stak'", typeGraph("type", "userseq=Stak:ss"));
        assertTypeError("Attribute 'ss' is declared twice",
                        typeGraph("type", "userseq:ss", "userseq=UserTypeStack:ss"));
        assertTypeError("Attribute 'ss' of 'A' is declared with and without user type or with distinct user types",
                        typeGraph("one", "userseq=UserTypeStack:ss"),
                        typeGraph("two", "userseq=UserContainer:ss"));
    }

    /** Every element of a sequence in a host graph has to be of the declared
     * element type of its attribute; the empty sequence fits every declaration.
     */
    @Test
    public void testHostGraph() throws IOException {
        assertHostErrors(List.of(), seq("ss", STACK_X), seq("qs", ""), seq("us", STACK_X, QUEUE_Y),
                         seq("cs", STACK_X, QUEUE_Y));
        assertHostErrors(List
            .of("Value [" + QUEUE_Y + "] of 'ss' should have elements of type UserTypeStack"),
                         seq("ss", QUEUE_Y));
        assertHostErrors(List
            .of("Value [" + STACK_X + ", " + QUEUE_Y
                + "] of 'ss' should have elements of type UserTypeStack"),
                         seq("ss", STACK_X, QUEUE_Y));
        assertHostErrors(List
            .of("Value [" + STACK_X + ", " + COUNTER_Z
                + "] of 'cs' should have elements of type UserContainer"),
                         seq("cs", STACK_X, COUNTER_Z));
    }

    /** A sequence that a rule reads from a declared attribute has elements of
     * the declared type, and so has an element taken from it.
     */
    @Test
    public void testRead() throws IOException {
        // a sequence as argument of a user operation, as a whole
        assertRuleErrors(List.of(), value("x", "userseq:", "ss"), edge("n", "int:depth(x)", "n"));
        assertRuleErrors(List.of(), value("x", "userseq:", "us"), edge("n", "int:depth(x)", "n"));
        assertRuleErrors(List.of(), value("x", "userseq:", "cs"), edge("n", "int:depth(x)", "n"));
        assertRuleErrors(List.of(DEPTH_ELEMS + "UserTypeQueue"), value("x", "userseq:", "qs"),
                         edge("n", "int:depth(x)", "n"));
        // a field in an expression
        assertRuleErrors(List.of(), edge("a", "test:depth(ss) >= 0", "a"));
        assertRuleErrors(List.of(DEPTH_ELEMS + "UserTypeQueue"),
                         edge("a", "test:depth(qs) >= 0", "a"));
        assertRuleErrors(List.of(), edge("a", "test:longNames(qs, 2) >= 0", "a"));
        assertRuleErrors(List.of(), edge("a", "test:next(stackAt(ss, 0)) == 0", "a"));
        assertRuleErrors(List
            .of("Parameter 0 of user operation 'stackAt' should have elements of type UserTypeStack rather than UserTypeQueue"),
                         edge("a", "test:next(stackAt(qs, 0)) == 0", "a"));
        // an element of a sequence
        assertRuleErrors(List.of(), edge("a", "test:next(at(ss, 0)) == 0", "a"));
        assertRuleErrors(List.of(), edge("a", "test:count(at(us, 0)) == 0", "a"));
        assertRuleErrors(List.of(COUNT_ON_STACK), edge("a", "test:count(at(ss, 0)) == 0", "a"));
        assertRuleErrors(List.of(COUNT_ON_STACK),
                         edge("a", "test:count(at(append(ss, s), 0)) == 0", "a"));
        // as a listed element of a variable argument tail
        assertRuleErrors(List.of(), edge("a", "test:depth(s, at(ss, 0)) >= 0", "a"));
        assertRuleErrors(List
            .of("Parameter 1 of user operation 'depth' should have type UserTypeStack rather than UserTypeQueue"),
                         edge("a", "test:depth(s, at(qs, 0)) >= 0", "a"));
    }

    /** An element that is certain to be in a sequence has to be one that the
     * operation takes, whatever the other elements are.
     */
    @Test
    public void testSureElements() throws IOException {
        assertRuleErrors(List.of(), edge("a", "test:depth([s, at(ss, 0)]) >= 0", "a"));
        assertRuleErrors(List.of(DEPTH_ELEMS + "UserTypeQueue"),
                         edge("a", "test:depth([q]) >= 0", "a"));
        assertRuleErrors(List.of(sure("q")),
                         edge("a", "test:depth([s, q]) >= 0", "a"));
        assertRuleErrors(List.of(sure("q")),
                         edge("a", "test:depth(append(ss, q)) >= 0", "a"));
        assertRuleErrors(List.of(sure("q")),
                         edge("a", "test:depth(concat([q], ss)) >= 0", "a"));
        assertRuleErrors(List.of(sure("q")),
                         edge("a", "test:depth(replace(ss, 0, q)) >= 0", "a"));
        assertRuleErrors(List
            .of(sure(QUEUE_Y)),
                         edge("a", "test:depth([" + STACK_X + ", " + QUEUE_Y + "]) >= 0", "a"));
        // also for a constant that is a node of its own
        assertRuleErrors(List
            .of(DEPTH_ELEMS + "UserTypeStack or UserTypeQueue"),
                         edge("x", "userseq:[" + STACK_X + ", " + QUEUE_Y + "]", "x"),
                         edge("x", "id:x", "x"), edge("n", "int:depth(x)", "n"));
        // a sequence that may have other elements is not in error by itself
        assertRuleErrors(List.of(), edge("a", "test:depth(concat(ss, cs)) >= 0", "a"));
        assertRuleErrors(List.of(), edge("a", "test:depth(replace(qs, 0, s)) >= 0", "a"));
        // the elements are narrowed through the bracket operator
        assertRuleErrors(List.of(), value("x", "user:", "u"),
                         edge("n", "int:depth([x])", "n"), edge("m", "int:next(x)", "m"));
        var errors = ruleErrors(value("x", "user:", "u"), edge("n", "int:depth([x])", "n"),
                                edge("m", "int:count(x)", "m"));
        assertEquals(1, errors.size(), errors::toString);
    }

    /** A node with a declared element type takes the value of an attribute only if
     * the attribute is declared to hold nothing else.
     */
    @Test
    public void testReadIntoDeclared() throws IOException {
        assertRuleErrors(List.of(), value("x", "userseq=UserTypeStack:", "ss"));
        assertRuleErrors(List.of(), value("x", "userseq=UserContainer:", "ss"));
        assertRuleErrors(List
            .of("The value of 'us' has no declared user type, but is read into a node declared as UserTypeStack"),
                         value("x", "userseq=UserTypeStack:", "us"));
        assertRuleErrors(List
            .of("The value of 'cs' is declared as UserContainer, but is read into a node declared as UserTypeStack"),
                         value("x", "userseq=UserTypeStack:", "cs"));
        assertRuleErrors(List.of("Unknown user type 'Stak'"), value("x", "userseq=Stak:", "ss"));
    }

    /**
     * An expression on a node is typed with the sorts that the type graph gives to
     * its fields, and with the sort of the node: the call needs no sort prefix of its
     * own, also where a user operation has the name of the built-in operator
     * (the fixture has a user operation {@code append}, on another user type).
     */
    @Test
    public void testNodeExpressionSorts() throws IOException {
        var id = edge("a", "id:a", "a");
        assertRuleErrors(List.of(), edge("x", "userseq:append(a.ss, a.s)", "x"), id);
        assertRuleErrors(List.of(), edge("x", "int:size(append(a.ss, a.s))", "x"), id);
        // an operator that every sequence sort has, with the same result sort
        assertRuleErrors(List.of(), edge("x", "int:size(a.ss)", "x"), id);
        assertRuleErrors(List.of(), edge("x", "bool:a.ss == a.cs", "x"), id);
        // without a type graph the sort of the node is what there is to go by
        assertEquals(List.of(), untypedErrors(edge("x", "userseq:append(a.ss, a.s)", "x"), id));
        assertEquals(List.of("Typing of 'size(a.ss)' is ambiguous: add type prefixes"),
                     untypedErrors(edge("x", "int:size(a.ss)", "x"), id));
        assertEquals(List.of(), untypedErrors(edge("x", "int:userseq:size(a.ss)", "x"), id));
        // inside another call the user operation still hides the built-in one
        // when the sorts of the arguments are not known
        assertEquals(List
            .of("Operator 'size' not applicable to arguments in 'size(append(a.ss, a.s))'"),
                     untypedErrors(edge("x", "int:size(append(a.ss, a.s))", "x"), id));
        assertEquals(List.of(),
                     untypedErrors(edge("x", "int:size(userseq:append(a.ss, a.s))", "x"), id));
    }

    /** Returns the errors of a rule of a grammar without type graph, in order.
     * The rule is put into the grammar, since the labels that such a grammar knows
     * are those of its own graphs.
     */
    private List<String> untypedErrors(String[][]... edges) throws IOException {
        var grammar = UserTypeFixture.newGrammar(new AspectGraph[0]);
        var rule = UserTypeFixture.graph(grammar, GraphRole.RULE, edges);
        UserTypeFixture.putRules(grammar, rule);
        var model = grammar.getRuleModel(rule.getQualName());
        assertNotNull(model);
        return UserTypeFixture.toStrings(model.getErrors(), model.getSource());
    }

    /** The value of a declared expression node has to be known to have elements
     * of the declared type.
     */
    @Test
    public void testDeclaredExpression() throws IOException {
        assertRuleErrors(List.of(), edge("x", "userseq=UserTypeStack:append(a.ss, a.s)", "x"),
                         edge("a", "id:a", "a"));
        assertRuleErrors(List.of(), edge("x", "userseq=UserTypeStack:stacks(2)", "x"));
        assertRuleErrors(List.of(), edge("x", "userseq=UserContainer:[a.s, a.q]", "x"),
                         edge("a", "id:a", "a"));
        assertRuleErrors(List.of(), edge("x", "user=UserTypeStack:at(a.ss, 0)", "x"),
                         edge("a", "id:a", "a"));
        assertRuleErrors(List
            .of("The elements are not known to be of type UserTypeStack, as declared: they can be UserContainer"),
                         edge("x", "userseq=UserTypeStack:concat(a.ss, a.cs)", "x"),
                         edge("a", "id:a", "a"));
        assertRuleErrors(List
            .of("The elements have type UserTypeStack, but are declared as UserTypeQueue"),
                         edge("x", "userseq=UserTypeQueue:stacks(2)", "x"));
        assertRuleErrors(List
            .of("The value is not known to be of type UserTypeStack, as declared: it can be any user type"),
                         edge("x", "user=UserTypeStack:at(a.us, 0)", "x"),
                         edge("a", "id:a", "a"));
        assertRuleErrors(List.of("The value has type UserTypeQueue, but is declared as UserTypeStack"),
                         edge("x", "user=UserTypeStack:at(a.qs, 0)", "x"),
                         edge("a", "id:a", "a"));
    }

    /** A rule assigns a sequence to a declared attribute only if its elements are
     * known to be of the declared type, and an element of a sequence to a declared
     * attribute only if the elements of the sequence are.
     */
    @Test
    public void testWrite() throws IOException {
        assertRuleErrors(List.of(), edge("a", "let:ss = append(ss, s)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:ss = [s, push(s, 1)]", "a"));
        assertRuleErrors(List.of(), edge("a", "let:ss = []", "a"));
        assertRuleErrors(List.of(), edge("a", "let:ss = replace(ss, 0, s)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:ss = stacks(2)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:cs = concat(ss, qs)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:cs = append(cs, q)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:us = append(cs, k)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:s = at(ss, 0)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:c = at(qs, 0)", "a"));
        assertRuleErrors(List.of(), edge("a", "let:s = stackAt(us, 0)", "a"));
        // elements of another type
        assertRuleErrors(List
            .of("Sequence with elements of type UserTypeQueue assigned to 'ss', which is declared as UserTypeStack"),
                         edge("a", "let:ss = qs", "a"));
        assertRuleErrors(List
            .of("Sequence with elements of type UserTypeStack assigned to 'qs', which is declared as UserTypeQueue"),
                         edge("a", "let:qs = stacks(2)", "a"));
        assertRuleErrors(List
            .of("Value of type UserTypeQueue assigned to 's', which is declared as UserTypeStack"),
                         edge("a", "let:s = at(qs, 0)", "a"));
        // elements that are not known to be of the type
        assertRuleErrors(List.of(NOT_KNOWN_SS + "any user type"), edge("a", "let:ss = us", "a"));
        assertRuleErrors(List.of(NOT_KNOWN_SS + "UserContainer"), edge("a", "let:ss = cs", "a"));
        assertRuleErrors(List.of(NOT_KNOWN_SS + "UserTypeStack or UserTypeQueue"),
                         edge("a", "let:ss = append(ss, q)", "a"));
        assertRuleErrors(List.of(NOT_KNOWN_SS + "UserTypeStack or UserTypeQueue"),
                         edge("a", "let:ss = [s, q]", "a"));
        assertRuleErrors(List.of(NOT_KNOWN_SS + "UserContainer"),
                         edge("a", "let:ss = replace(cs, 0, s)", "a"));
        assertRuleErrors(List.of(NOT_KNOWN_SS + "UserContainer"),
                         edge("a", "let:ss = concat(ss, cs)", "a"));
        assertRuleErrors(List
            .of("The value assigned to 's' is not known to be of type UserTypeStack, as declared: it can be UserContainer"),
                         edge("a", "let:s = at(cs, 0)", "a"));
        assertRuleErrors(List
            .of("The value assigned to 's' is not known to be of type UserTypeStack, as declared: it can be any user type"),
                         edge("a", "let:s = at(us, 0)", "a"));
    }

    /** An element that the enumerator of a sequence yields is one of the sequence. */
    @Test
    public void testElems() throws IOException {
        assertRuleErrors(List.of(), edge("x", "user=UserTypeStack:elems(a.ss)", "x"),
                         edge("a", "id:a", "a"));
        assertRuleErrors(List
            .of("The value is not known to be of type UserTypeStack, as declared: it can be UserContainer"),
                         edge("x", "user=UserTypeStack:elems(a.cs)", "x"),
                         edge("a", "id:a", "a"));
    }

    /** Declared element types parse for variables and procedure parameters of
     * a control program, show in the signatures, and are checked in the direction
     * of the flow.
     */
    @Test
    public void testControl() throws IOException {
        assertControlErrors(List.of(), "userseq<UserTypeStack> xs; userseq ys;");
        var grammar = newControlGrammar();
        assertEquals(List.of(), UserTypeFixture
            .controlErrors(grammar, """
                function f(userseq<UserTypeStack> xs, out userseq<UserContainer> cs) { cs := outSS(); }
                userseq<UserContainer> cs; f(userseq:[], out cs);
                """));
        var proc = grammar.getControlModel().getProgram().getProc(QualName.name("f"));
        assertNotNull(proc);
        assertEquals("(userseq<UserTypeStack>,out userseq<UserContainer>)",
                     proc.getSignature().toString());
        assertControlErrors(List.of("Unknown user type 'Stak'"), "userseq<Stak> xs;");
        // input: what is known of the argument lies within the type of the parameter
        assertControlErrors(List.of(), "userseq<UserTypeStack> xs := outSS(); inSS(xs); inCS(xs);");
        assertControlErrors(List.of(), "inSS([" + STACK_X + "]); inSS(userseq:[]); inSS(stacks(2));");
        assertControlErrors(List.of(), """
            userseq<UserTypeStack> xs := outSS(); user<UserTypeStack> x := outS();
            inSS(append(xs, x)); inSS([x, at(xs, 0)]); inS(at(xs, 0));
            """);
        assertControlErrors(List
            .of(notApplicable("inSS", "userseq<UserTypeStack>", "userseq<UserContainer>")),
                            "userseq<UserContainer> xs := outSS(); inSS(xs);");
        assertControlErrors(List.of(notApplicable("inSS", "userseq<UserTypeStack>", "userseq")),
                            "userseq xs := outSS(); inSS(xs);");
        assertControlErrors(List
            .of(notApplicable("inSS", "userseq<UserTypeStack>", "userseq<UserTypeQueue>")),
                            "inSS([" + QUEUE_Y + "]);");
        assertControlErrors(List
            .of(notApplicable("inS", "user<UserTypeStack>", "user<UserContainer>")),
                            "userseq<UserContainer> xs := outSS(); inS(at(xs, 0));");
        // output: the type of the parameter lies within that of the variable
        assertControlErrors(List.of(), "userseq<UserContainer> xs; userseq ys; outSS(out xs); outSS(out ys);");
        assertControlErrors(List
            .of("Rule outSS(out userseq<UserTypeStack>) not applicable for arguments (out userseq<UserTypeQueue>)"),
                            "userseq<UserTypeQueue> xs; outSS(out xs);");
        // user operations in arguments
        assertControlErrors(List.of(), "userseq<UserTypeStack> xs := outSS(); inInt(depth(xs));");
        var errors = UserTypeFixture
            .controlErrors(newControlGrammar(),
                           "userseq<UserTypeQueue> xs; inInt(depth(xs));");
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains(DEPTH_ELEMS + "UserTypeQueue")),
                   errors::toString);
    }

    /** Returns the error on a queue, written in a given way, that is certain to be
     * an element of a sequence passed to {@code depth}.
     */
    private String sure(String elem) {
        return "Parameter 0 of user operation 'depth' should have elements of type UserTypeStack, but "
            + elem + " has type UserTypeQueue";
    }

    /** Returns the error on a call of a rule with a single parameter of a given
     * type with an argument of given type.
     */
    private String notApplicable(String rule, String parType, String argType) {
        return String
            .format("Rule %s(%s) not applicable for arguments (%s)", rule, parType, argType);
    }

    /** Returns the grammar of the fixture with the type graph of this test,
     * and with the user operations on sequences loaded.
     */
    private GrammarModel newGrammar(AspectGraph... types) throws IOException {
        var result = UserTypeFixture
            .newGrammar(types.length == 0
                ? new AspectGraph[] {typeGraph("type", "user:u", "user=UserTypeStack:s",
                                               "user=UserTypeQueue:q", "user=UserContainer:c",
                                               "user=UserTypeCounter:k", "userseq:us",
                                               "userseq=UserTypeStack:ss",
                                               "userseq=UserTypeQueue:qs",
                                               "userseq=UserContainer:cs")}
                : types);
        UserTypeFixture.loadUserClasses("UserOpsStackSeq");
        return result;
    }

    /**
     * Returns the grammar of {@link #newGrammar} with rules that have one parameter:
     * {@code inSS} and {@code inCS} with an input parameter declared as a sequence of
     * stacks and of containers, {@code inS} with one declared as stack, {@code inInt}
     * with an integer, and {@code outSS} and {@code outS} with an output parameter
     * declared as a sequence of stacks and as a stack, read from {@code ss} and {@code s}.
     */
    private GrammarModel newControlGrammar() throws IOException {
        var grammar = newGrammar();
        UserTypeFixture
            .putRules(grammar,
                      rule(grammar, "inSS", par("x", "userseq=UserTypeStack:", "parin:0")),
                      rule(grammar, "inCS", par("x", "userseq=UserContainer:", "parin:0")),
                      rule(grammar, "inS", par("x", "user=UserTypeStack:", "parin:0")),
                      rule(grammar, "inInt", par("x", "int:", "parin:0")),
                      rule(grammar, "outSS", par("x", "userseq=UserTypeStack:", "parout:0"),
                           edge("a", "ss", "x")),
                      rule(grammar, "outS", par("x", "user=UserTypeStack:", "parout:0"),
                           edge("a", "s", "x")));
        return grammar;
    }

    /** Returns a node of a given name with two given self-edge labels. */
    private String[][] par(String name, String sortLabel, String parLabel) {
        return new String[][] {edge(name, sortLabel, name)[0], edge(name, parLabel, name)[0]};
    }

    /** Returns a rule of a given name over a grammar. */
    private AspectGraph rule(GrammarModel grammar, String name, String[][]... edges) {
        return UserTypeFixture.graph(grammar, name, GraphRole.RULE, edges);
    }

    /** Asserts that a control program over the grammar of {@link #newControlGrammar()} has
     * given errors, in order.
     */
    private void assertControlErrors(List<String> expected, String program) throws IOException {
        assertEquals(expected, UserTypeFixture.controlErrors(newControlGrammar(), program),
                     program);
    }

    /** Returns the edges that give {@code a} an attribute of a given name whose value is
     * the sequence of given user constants.
     */
    private String[][] seq(String attribute, String... elems) {
        var node = "v" + attribute;
        return new String[][] {edge("a", attribute, node)[0],
            edge(node, "userseq:[" + String.join(", ", elems) + "]", node)[0]};
    }

    /** Returns the edges that make a node of a given name a value of {@code a},
     * with a given sort label, read from a given attribute.
     */
    private String[][] value(String name, String sortLabel, String attribute) {
        return new String[][] {edge(name, sortLabel, name)[0], edge(name, "id:" + name, name)[0],
            edge("a", attribute, name)[0]};
    }

    /** Returns the errors of a rule over the type graph of this test, in order. */
    private List<String> ruleErrors(String[][]... edges) throws IOException {
        var grammar = newGrammar();
        var rule = UserTypeFixture.graph(grammar, GraphRole.RULE, edges);
        return UserTypeFixture.ruleErrors(grammar, rule);
    }

    /** Asserts that a rule over the type graph of this test has the given errors,
     * in that order.
     */
    private void assertRuleErrors(List<String> expected, String[][]... edges) throws IOException {
        assertEquals(expected, ruleErrors(edges));
    }

    /** Asserts that a host graph over the type graph of this test has the given errors,
     * in that order.
     */
    private void assertHostErrors(List<String> expected, String[][]... edges) throws IOException {
        var grammar = newGrammar();
        var host = UserTypeFixture.graph(grammar, GraphRole.HOST, edges);
        var model = new HostModel(grammar, host);
        assertEquals(expected, UserTypeFixture.toStrings(model.getErrors(), model.getSource()));
    }

    /** Asserts that the type graphs of a grammar have an error that contains a given text. */
    private void assertTypeError(String expected, AspectGraph... types) throws IOException {
        var errors = messages(newGrammar(types).getTypeModel().getErrors());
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

    /** A stack constant. */
    static private final String STACK_X = "UserTypeStack(\"x\")";
    /** A queue constant. */
    static private final String QUEUE_Y = "UserTypeQueue(\"y\")";
    /** A counter constant. */
    static private final String COUNTER_Z = "UserTypeCounter(\"z\", 1)";
    /** The start of the error on a sequence passed to {@code depth} whose elements are no stacks. */
    static private final String DEPTH_ELEMS
        = "Parameter 0 of user operation 'depth' should have elements of type UserTypeStack rather than ";
    /** The start of the error on a sequence assigned to {@code ss} whose elements are
     * not known to be stacks. */
    static private final String NOT_KNOWN_SS
        = "The elements of the value assigned to 'ss' are not known to be of type UserTypeStack, as declared: they can be ";
}
