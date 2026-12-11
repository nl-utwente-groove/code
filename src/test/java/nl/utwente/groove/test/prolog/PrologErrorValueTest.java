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
 */
package nl.utwente.groove.test.prolog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import gnu.prolog.vm.PrologException;
import nl.utwente.groove.algebra.ErrorValue;
import nl.utwente.groove.algebra.Sort;
import nl.utwente.groove.explore.Exploration;
import nl.utwente.groove.lts.GTS;
import nl.utwente.groove.prolog.GrooveEnvironment;
import nl.utwente.groove.prolog.GrooveState;
import nl.utwente.groove.prolog.PrologEngine;
import nl.utwente.groove.prolog.QueryReturnValue;
import nl.utwente.groove.util.AIGenerated;
import nl.utwente.groove.util.parse.FormatException;

/**
 * Tests that the Prolog predicate {@code convert_valuenode} treats error values
 * of all sorts alike (gh #962), over the start graph of
 * {@code junit/samples/prolog-error-values.gps}, whose only rule gives a node
 * an error-valued attribute of every sort.
 */
@AIGenerated("Claude Opus 5.5, 2026-12")
@NonNullByDefault
public class PrologErrorValueTest {
    /** Loads and explores the grammar, and selects the state after the rule application. */
    @BeforeAll
    public static void loadGTS() throws FormatException {
        var grammar = PrologTestUtil.loadGrammar("prolog-error-values.gps", "start").toGrammar();
        var gts = new GTS(grammar);
        Exploration.explore(gts);
        var trans = gts.startState().getRuleTransitions().iterator().next();
        state = new GrooveState(grammar, gts, trans.target(), trans.getEvent());
    }

    /** An error value of any sort converts to a Java object term holding the error value. */
    @Test
    public void testErrorValues() throws FormatException, PrologException {
        testErrorValue("b", Sort.BOOL);
        testErrorValue("i", Sort.INT);
        testErrorValue("r", Sort.REAL);
        testErrorValue("s", Sort.STRING);
        testErrorValue("u", Sort.USER);
    }

    private void testErrorValue(String attr, Sort sort) throws FormatException, PrologException {
        var state = PrologErrorValueTest.state;
        assert state != null;
        var engine = new PrologEngine(new GrooveEnvironment(null, null));
        engine.setGrooveState(state);
        var query = "active_state(S), state_graph(S,G), label('%s',L), node_with_attribute(G,_,L,V)".formatted(attr);
        var result = engine.newQuery(query);
        // the query may leave a choice point, so plain success is fine
        assertTrue(result.getReturnValue() == QueryReturnValue.SUCCESS
            || result.getReturnValue() == QueryReturnValue.SUCCESS_LAST, query);
        var value = assertInstanceOf(ErrorValue.class, result.getVariables().get("V"), query);
        assertEquals(sort, value.getSort(), query);
    }

    private static @Nullable GrooveState state;
}
