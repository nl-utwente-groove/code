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

import static nl.utwente.groove.test.grammar.UserTypeFixture.edge;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import nl.utwente.groove.algebra.syntax.ExprTree;
import nl.utwente.groove.explore.Exploration;
import nl.utwente.groove.grammar.aspect.AspectGraph;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.graph.GraphRole;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests the sort {@code userseq} of the sequences of user values (gh #942, slice C1)
 * in rule parameters and control programs, and in a host graph that is explored.
 * The type graph has a node type {@code A} with an attribute {@code xs} of sort
 * {@code userseq} and one {@code u} of sort {@code user}.
 * @author Arend Rensink
 * @version $Revision$
 */
@NonNullByDefault
@AIGenerated("Claude Opus 5.5, 2026-12")
public class UserSeqControlTest {
    /** Unloads the user classes, which every grammar of the fixture loads,
     * so that other tests start without them. */
    @AfterEach
    public void tearDown() {
        UserTypeFixture.unloadUserClasses();
    }

    /** A control variable and a procedure parameter can be of sort {@code userseq}. */
    @Test
    public void testVariablesAndParameters() throws IOException {
        assertErrors(List.of(), "userseq s := outSeq(); inSeq(s);");
        assertErrors(List.of(), "userseq s; s := outSeq(); setSeq(s);");
        assertErrors(List.of(), "function f(userseq s) { inSeq(s); } userseq t := outSeq(); f(t);");
        assertErrors(List.of(), """
            function f(out userseq s) { s := outSeq(); }
            userseq t := f(); setSeq(t);
            """);
        // a sequence is not a user value, nor the other way around
        assertErrors(List.of(notApplicable("inSeq", "userseq", "user")),
                     "user x := outU(); inSeq(x);");
        assertErrors(List.of(notApplicable("inU", "user", "userseq")),
                     "userseq s := outSeq(); inU(s);");
        // nor a sequence of a system sort
        assertErrors(List.of(notApplicable("inSeq", "userseq", "intseq")),
                     "function g(intseq s) { inSeq(s); } g([1]);");
    }

    /** Constants and expressions of sort {@code userseq} as input arguments. */
    @Test
    public void testExpressionArguments() throws IOException {
        assertErrors(List.of(), "inSeq([UserTypeStack(\"x\")]);");
        assertErrors(List.of(), "inSeq([UserTypeStack(\"x\"), UserTypeQueue(\"y\")]);");
        assertErrors(List.of(), "inSeq(userseq:[]);");
        assertErrors(List.of(), "userseq s := outSeq(); inSeq(append(s, UserTypeStack(\"z\")));");
        assertErrors(List.of(), "user x := outU(); inSeq([x, push(UserTypeStack(\"z\"), 1)]);");
        assertErrors(List.of(), "userseq s := outSeq(); inU(at(s, 0));");
        // the empty sequence on its own has no sort
        assertFalse(errors("inSeq([]);").isEmpty());
        assertFalse(errors("inSeq(UserTypeStack(\"x\"));").isEmpty());
        // the user point constant is not allowed, also not as an element
        var pointErrors = errors("inSeq(userseq:[AnyU]);");
        assertTrue(pointErrors
            .stream()
            .anyMatch(e -> e.contains(ExprTree.SEQ_USER_POINT_ERROR.formatted("AnyU"))),
                   pointErrors::toString);
    }

    /** A parameter that a user provides cannot be a sequence of user values,
     * as it cannot be a user value. */
    @Test
    public void testAskParameter() throws IOException {
        var grammar = newGrammar();
        var rule = rule(grammar, "askSeq", par("x", "userseq:", "ask:0"));
        assertEquals(List.of("User-provided parameter cannot be a sequence of user values"),
                     UserTypeFixture.ruleErrors(grammar, rule));
    }

    /** A grammar with sequences of user values in its host graph and control program
     * builds and runs. */
    @Test
    public void testExploration() throws IOException, FormatException {
        var grammar = newGrammar();
        var start = UserTypeFixture
            .graph(grammar, "start", GraphRole.HOST, edge("a", "xs", "v"),
                   edge("v", "userseq:[UserTypeStack(\"x\"), UserTypeQueue(\"y\")]", "v"));
        ((SystemStore) grammar.getStore()).putGraphs(ResourceKind.HOST, List.of(start), false);
        UserTypeFixture
            .putControl(grammar, "userseq s := outSeq(); setSeq(append(s, push(at(s, 0), 1)));");
        var gts = new GTS(grammar.toGrammar());
        var exploration = Exploration.explore(gts);
        assertFalse(exploration.isInterrupted());
        var finals = gts.getFinalStates();
        assertEquals(1, finals.size());
        var finalGraph = finals.iterator().next().getGraph().toString();
        assertTrue(finalGraph
            .contains("[UserTypeStack(\"x\"), UserTypeQueue(\"y\"), UserTypeStack(\"x\",1)]"),
                   finalGraph);
    }

    /**
     * Creates the grammar of the fixture with the rules used in the tests:
     * {@code inSeq} and {@code inU} with an input parameter of sort {@code userseq} and
     * {@code user}; {@code outSeq} and {@code outU} with an output parameter read from
     * {@code xs} and {@code u}; and {@code setSeq}, which sets {@code xs} to its input
     * parameter.
     */
    private GrammarModel newGrammar() throws IOException {
        var grammar = UserTypeFixture
            .newGrammar(UserTypeFixture.typeGraph("type", "userseq:xs", "user:u"));
        UserTypeFixture
            .putRules(grammar, rule(grammar, "inSeq", par("x", "userseq:", "parin:0")),
                      rule(grammar, "inU", par("x", "user:", "parin:0")),
                      rule(grammar, "outSeq", par("x", "userseq:", "parout:0"),
                           edge("a", "xs", "x")),
                      rule(grammar, "outU", par("x", "user:", "parout:0"), edge("a", "u", "x")),
                      rule(grammar, "setSeq", par("x", "userseq:", "parin:0"),
                           edge("a", "del:xs", "v"), edge("v", "userseq:", "v"),
                           edge("a", "new:xs", "x")));
        return grammar;
    }

    /** Returns a node of a given name with two given self-edge labels. */
    private String[][] par(String name, String sortLabel, String parLabel) {
        return new String[][] {edge(name, sortLabel, name)[0], edge(name, parLabel, name)[0]};
    }

    /** Returns a rule of a given name over the fixture grammar. */
    private AspectGraph rule(GrammarModel grammar, String name, String[][]... edges) {
        return UserTypeFixture.graph(grammar, name, GraphRole.RULE, edges);
    }

    /** Returns the errors of a control program over the grammar of {@link #newGrammar()}. */
    private List<String> errors(String program) throws IOException {
        return UserTypeFixture.controlErrors(newGrammar(), program);
    }

    /** Asserts that a control program over the grammar of {@link #newGrammar()} has
     * given errors, in order.
     */
    private void assertErrors(List<String> expected, String program) throws IOException {
        assertEquals(expected, errors(program), program);
    }

    /** Returns the error on a call of a rule with a single parameter of a given
     * type with an argument of given type.
     */
    private String notApplicable(String rule, String parType, String argType) {
        return String
            .format("Rule %s(%s) not applicable for arguments (%s)", rule, parType, argType);
    }
}
