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
package nl.utwente.groove.test.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

import nl.utwente.groove.explore.Exploration;
import nl.utwente.groove.grammar.host.ValueNode;
import nl.utwente.groove.grammar.model.GrammarModel;
import nl.utwente.groove.grammar.model.ResourceKind;
import nl.utwente.groove.io.store.SystemStore;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.lts.RecipeTransition;
import nl.utwente.groove.lts.RuleTransition;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.QualName;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests expression arguments of calls in procedure bodies that refer to
 * parameters of the procedure, in steps that enter the procedure (gh #960).
 * The variables of such an expression are bound to the start location of the
 * procedure, and must be rebound to the variables of the caller when the
 * assignments of the nested calls are composed; formerly they were evaluated
 * against the caller's stack with their index in the callee, which failed
 * with an index out of bounds or silently read another variable.
 * The rule {@code outInt} yields 1; {@code inIntOutInt(x, y)} yields {@code y = x + 1}.
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
public class ExprArgCallTest {
    /** Location of the fixture grammar. */
    static public final String GRAMMAR = "junit/control/inArgs.gps";

    /** A function called with a constant. */
    @Test
    public void testFunctionConstant() {
        test("exprFunConst", "5,6");
    }

    /** A recipe called with a constant. */
    @Test
    public void testRecipeConstant() {
        test("exprRecipeConst", "5,6");
    }

    /** A function called with a constant and a variable. */
    @Test
    public void testFunctionConstantVariable() {
        test("exprFunConstVar", "5,6");
    }

    /** A function called with a variable whose index in the caller differs from
     * that of the parameter in the callee; formerly this read the wrong variable. */
    @Test
    public void testFunctionVariableIndex() {
        test("exprFunVarIndex", "11,12", "112,113", "1,2");
    }

    /** A function calling a function with an expression argument; the second call
     * in the inner function reads the parameter value pushed on entering it. */
    @Test
    public void testNestedFunction() {
        test("exprFunNested", "5,6", "105,106");
    }

    /** An expression argument over a parameter that itself received an expression. */
    @Test
    public void testNestedExpression() {
        test("exprFunNestedExpr", "50,51");
    }

    /** An expression argument in a step that starts inside the running function. */
    @Test
    public void testRunningFunction() {
        test("exprFunRunning", "4,5", "105,106");
    }

    /** A function calling a recipe with an expression argument, in a step that enters both:
     * the arguments of the recipe transition itself are composed across the function call,
     * apart from those of the rule call inside the recipe. */
    @AIGenerated("Claude Fable 5.2, 2026-12")
    @Test
    public void testFunctionRecipe() {
        test("exprFunRecipe", "11,12", "130,131", "1,2");
        Set<String> actual = explore("exprFunRecipe")
            .edgeSet()
            .stream()
            .filter(RecipeTransition.class::isInstance)
            .map(t -> Arrays
                .stream(t.getArguments())
                .map(n -> ((ValueNode) n).getValue().toString())
                .collect(Collectors.joining(",")))
            .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of("13"), actual);
    }

    /** Explores the fixture grammar under a given control program and compares
     * the argument pairs of all {@code inIntOutInt} applications with the expected ones. */
    private void test(String control, String... expected) {
        GTS gts = explore(control);
        Set<String> actual = gts
            .edgeSet()
            .stream()
            .flatMap(t -> t instanceof RecipeTransition r
                ? r.getPath().stream()
                : Stream.of(t))
            .filter(RuleTransition.class::isInstance)
            .map(RuleTransition.class::cast)
            .filter(t -> t.getAction().getQualName().toString().equals("inIntOutInt"))
            .map(t -> Arrays
                .stream(t.getArguments())
                .map(n -> ((ValueNode) n).getValue().toString())
                .collect(Collectors.joining(",")))
            .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(new TreeSet<>(Arrays.asList(expected)), actual);
    }

    /** Explores the fixture grammar under a given control program
     * and returns the resulting GTS. */
    private GTS explore(String control) {
        try {
            GrammarModel ggModel = SystemStore.newGrammar(new File(GRAMMAR));
            ggModel.setLocalActiveNames(ResourceKind.CONTROL, QualName.name(control));
            GTS gts = new GTS(ggModel.toGrammar());
            Exploration exploration = Exploration.explore(gts);
            assertFalse(exploration.isInterrupted());
            return gts;
        } catch (IOException | FormatException exc) {
            fail(exc.toString());
            throw new IllegalStateException(); // unreachable
        }
    }
}
